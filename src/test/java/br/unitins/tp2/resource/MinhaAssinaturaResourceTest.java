package br.unitins.tp2.resource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.unitins.tp2.model.Cupom;
import br.unitins.tp2.model.EventoAuditoria;
import br.unitins.tp2.model.OrigemMudancaAssinatura;
import br.unitins.tp2.model.Papel;
import br.unitins.tp2.repository.CupomRepository;
import br.unitins.tp2.testes.Mensageria;
import br.unitins.tp2.testes.Usuarios;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.quarkus.test.security.oidc.Claim;
import io.quarkus.test.security.oidc.OidcSecurity;
import io.restassured.http.ContentType;
import io.smallrye.reactive.messaging.memory.InMemoryConnector;
import jakarta.enterprise.inject.Any;
import jakarta.inject.Inject;

// Checkout do cliente: a Patricia (Gratuito no seed) assina, cancela e desfaz pela area dela.
// Os ids dos planos sao os do seed: 1 Essencial, 2 Empreendedor, 3 Gratuito.
@QuarkusTest
class MinhaAssinaturaResourceTest {

    @Inject
    @Any
    InMemoryConnector connector;

    @Inject
    CupomRepository cupomRepository;

    @BeforeEach
    void limpar() {
        Mensageria.limpar(connector);
    }

    @Test
    @TestSecurity(user = Usuarios.JOAO, roles = "USER")
    @OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.JOAO_SUB))
    void mostraAPropriaAssinaturaSemOsDadosInternosDoAdmin() {
        given().when().get("/minha-assinatura").then().statusCode(200)
                .body("idUsuario", equalTo((int) Usuarios.JOAO_ID))
                .body("nomePlano", equalTo("Empreendedor"))
                .body("periodicidade.nome", equalTo("Anual"))
                .body("$", not(hasKey("observacao")))
                .body("$", not(hasKey("simularRecusa")));
        given().when().get("/minha-assinatura/pagamentos").then().statusCode(200)
                .body("items.idUsuario", everyItem(equalTo((int) Usuarios.JOAO_ID)))
                .body("totalItems", equalTo(7));
    }

    @Test
    @TestSecurity(user = Usuarios.PATRICIA, roles = "USER")
    @OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.PATRICIA_SUB))
    void validaCupom() {
        String codigo = criarCupom();
        given().queryParam("idPlano", 1).when().get("/minha-assinatura/cupons/" + codigo.toLowerCase())
                .then().statusCode(200)
                .body("codigo", equalTo(codigo))
                .body("percentualDesconto", equalTo(15.0f));
        given().when().get("/minha-assinatura/cupons/NAOEXISTE").then().statusCode(400)
                .body("errors[0].field", equalTo("codigoCupom"))
                .body("errors[0].message", equalTo("Cupom inválido, expirado ou esgotado."));
        // LANCAMENTO esta inativo no seed; PARCEIRO so vale para o Empreendedor
        given().when().get("/minha-assinatura/cupons/LANCAMENTO").then().statusCode(400)
                .body("errors[0].field", equalTo("codigoCupom"));
        given().queryParam("idPlano", 1).when().get("/minha-assinatura/cupons/PARCEIRO").then().statusCode(400)
                .body("errors[0].message", equalTo("Este cupom não vale para o plano escolhido."));
    }

    @Test
    @TestSecurity(user = Usuarios.PATRICIA, roles = "USER")
    @OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.PATRICIA_SUB))
    void assinaCancelaEDesfaz() {
        String essencialPix = "{\"idPlano\":1,\"idPeriodicidade\":1,\"idFormaPagamento\":1}";

        // simulacao nao muda nada
        given().contentType(ContentType.JSON).body(essencialPix).when().post("/minha-assinatura/troca/simulacao")
                .then().statusCode(200)
                .body("efeito.nome", equalTo("Imediata"))
                .body("valorCobradoAgora", equalTo(19.9f))
                .body("assinatura.nomePlano", equalTo("Gratuito"));
        given().when().get("/minha-assinatura").then().body("nomePlano", equalTo("Gratuito"));

        // saindo do Gratuito: vale na hora e cobra o primeiro ciclo
        given().contentType(ContentType.JSON).body(essencialPix).when().post("/minha-assinatura/troca")
                .then().statusCode(200)
                .body("efeito.id", equalTo(1))
                .body("assinatura.nomePlano", equalTo("Essencial"))
                .body("assinatura", not(hasKey("observacao")));
        assertEquals(1, Mensageria.publicados(connector, "assinatura.alterada").size());
        assertEquals(1, Mensageria.publicados(connector, "pagamento.aprovado").size());
        given().when().get("/minha-assinatura/pagamentos").then().statusCode(200)
                .body("totalItems", equalTo(1))
                .body("items[0].valor", equalTo(19.9f))
                .body("items[0].status.nome", equalTo("Aprovado"));

        // cancelar = volta ao Gratuito agendada para a proxima cobranca
        Mensageria.limpar(connector);
        given().when().post("/minha-assinatura/cancelamento").then().statusCode(200)
                .body("efeito.nome", equalTo("Agendada"))
                .body("assinatura.trocaAgendada.nomePlano", equalTo("Gratuito"));
        assertEquals(1, Mensageria.publicados(connector, "assinatura.alterada").size());

        given().when().delete("/minha-assinatura/troca").then().statusCode(200)
                .body("trocaAgendada", nullValue())
                .body("nomePlano", equalTo("Essencial"));
        given().when().delete("/minha-assinatura/troca").then().statusCode(400)
                .body("errors[0].field", equalTo("idPlano"));

        // historico com origem "Usuario" e auditoria com o proprio cliente como autor
        QuarkusTransaction.requiringNew().run(() -> {
            long doUsuario = cupomRepository.getEntityManager()
                    .createQuery("select count(m) from MudancaAssinatura m where m.assinatura.usuario.id = :u "
                            + "and m.origem = :origem", Long.class)
                    .setParameter("u", Usuarios.PATRICIA_ID).setParameter("origem", OrigemMudancaAssinatura.USUARIO)
                    .getSingleResult();
            assertEquals(3, doUsuario);
            EventoAuditoria ultimo = cupomRepository.getEntityManager()
                    .createQuery("from EventoAuditoria e where e.idAlvo = :u order by e.id desc", EventoAuditoria.class)
                    .setParameter("u", Usuarios.PATRICIA_ID).setMaxResults(1).getSingleResult();
            assertEquals(Papel.USER, ultimo.getPapelAutor());
            assertTrue(ultimo.getAdminNome().startsWith("Patr"), ultimo.getAdminNome());
        });
    }

    @Test
    @TestSecurity(user = Usuarios.DIEGO, roles = "USER")
    @OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.DIEGO_SUB))
    void trocaInvalidaRespondeNoCampo() {
        given().contentType(ContentType.JSON).body("{\"idPeriodicidade\":1}").when().post("/minha-assinatura/troca")
                .then().statusCode(400).body("errors[0].field", equalTo("idPlano"));
        given().contentType(ContentType.JSON).body("{\"idPlano\":1,\"idPeriodicidade\":1}")
                .when().post("/minha-assinatura/troca").then().statusCode(400)
                .body("errors[0].field", equalTo("idFormaPagamento"));
        given().when().post("/minha-assinatura/cancelamento").then().statusCode(400);
    }

    @Test
    @TestSecurity(user = Usuarios.ADMIN, roles = "ADMIN")
    @OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.ADMIN_SUB))
    void adminNaoUsaAAreaDoCliente() {
        given().when().get("/minha-assinatura").then().statusCode(403);
    }

    private String criarCupom() {
        String codigo = "TESTE" + (System.nanoTime() % 100000);
        QuarkusTransaction.requiringNew().run(() -> {
            Cupom cupom = new Cupom();
            cupom.setCodigo(codigo);
            cupom.setPercentualDesconto(new BigDecimal("15.00"));
            cupom.setValidade(LocalDate.now().plusYears(1));
            cupom.setAtivo(true);
            cupomRepository.persist(cupom);
        });
        return codigo;
    }
}
