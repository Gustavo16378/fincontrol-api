package br.unitins.tp2.resource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import br.unitins.tp2.model.Categoria;
import br.unitins.tp2.model.EscopoTransacao;
import br.unitins.tp2.model.TipoTransacao;
import br.unitins.tp2.model.Transacao;
import br.unitins.tp2.model.Usuario;
import br.unitins.tp2.repository.CategoriaRepository;
import br.unitins.tp2.testes.Usuarios;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.quarkus.test.security.oidc.Claim;
import io.quarkus.test.security.oidc.OidcSecurity;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;

// RN17: limites do plano vigente (Joao no Empreendedor, Diego no Gratuito)
@QuarkusTest
class MeuPlanoResourceTest {

    @Inject
    CategoriaRepository categoriaRepository;

    @Test
    @TestSecurity(user = Usuarios.JOAO, roles = "USER")
    @OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.JOAO_SUB))
    void recursosDoPlanoPago() {
        given().when().get("/meu-plano/recursos").then().statusCode(200)
                .body("plano", equalTo("Empreendedor"))
                .body("limiteTransacoes", equalTo(10000))
                .body("liberaRecorrencias", equalTo(true))
                .body("liberaFiscal", equalTo(true));
    }

    @Test
    @TestSecurity(user = Usuarios.DIEGO, roles = "USER")
    @OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.DIEGO_SUB))
    void recursosDoGratuito() {
        given().when().get("/meu-plano/recursos").then().statusCode(200)
                .body("plano", equalTo("Gratuito"))
                .body("limiteTransacoes", equalTo(50))
                .body("limiteMetas", equalTo(1))
                .body("liberaRecorrencias", equalTo(false))
                .body("liberaFiscal", equalTo(false))
                .body("liberaExportacao", equalTo(false));
    }

    @Test
    @TestSecurity(user = Usuarios.DIEGO, roles = "USER")
    @OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.DIEGO_SUB))
    void gratuitoPermiteUmaMetaPorMes() {
        long a = criarCategoria();
        long b = criarCategoria();
        given().contentType(ContentType.JSON).body(meta(a, "2031-02")).when().post("/metas")
                .then().statusCode(200);
        given().contentType(ContentType.JSON).body(meta(b, "2031-02")).when().post("/metas")
                .then().statusCode(400)
                .body("errors[0].field", equalTo("plano"))
                .body("errors[0].message",
                        equalTo("Seu plano permite até 1 meta por mês. Troque de plano para criar mais."))
                .body("detail", equalTo("Seu plano permite até 1 meta por mês. Troque de plano para criar mais."));
        // outro mes tem o proprio limite
        given().contentType(ContentType.JSON).body(meta(b, "2031-03")).when().post("/metas")
                .then().statusCode(200);
        // a copia tambem respeita o limite
        given().queryParam("de", "2031-03").queryParam("para", "2031-02").when().post("/metas/copia")
                .then().statusCode(400).body("errors[0].field", equalTo("plano"));
    }

    @Test
    @TestSecurity(user = Usuarios.DIEGO, roles = "USER")
    @OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.DIEGO_SUB))
    void gratuitoPermiteCinquentaTransacoesPorMes() {
        long categoria = criarCategoria();
        QuarkusTransaction.requiringNew().run(() -> {
            for (int i = 0; i < 50; i++) {
                Transacao t = new Transacao();
                t.setUsuario(categoriaRepository.getEntityManager().find(Usuario.class, Usuarios.DIEGO_ID));
                t.setCategoria(categoriaRepository.findById(categoria));
                t.setDescricao("Lote " + i);
                t.setValor(BigDecimal.ONE);
                t.setData(LocalDate.of(2031, 4, 1 + i % 28));
                t.setTipo(TipoTransacao.DESPESA);
                t.setEscopo(EscopoTransacao.PESSOAL);
                categoriaRepository.getEntityManager().persist(t);
            }
        });
        given().contentType(ContentType.JSON).body(transacao(categoria, "2031-04-15")).when().post("/transacoes")
                .then().statusCode(400)
                .body("errors[0].field", equalTo("plano"))
                .body("errors[0].message",
                        equalTo("Seu plano permite até 50 transações por mês. Troque de plano para lançar mais."));
        given().contentType(ContentType.JSON).body(transacao(categoria, "2031-05-15")).when().post("/transacoes")
                .then().statusCode(200);
    }

    private static String meta(long idCategoria, String mes) {
        return "{\"idCategoria\":" + idCategoria + ",\"mes\":\"" + mes + "\",\"valorLimite\":100}";
    }

    private static String transacao(long idCategoria, String data) {
        return "{\"descricao\":\"Mais uma\",\"valor\":1,\"data\":\"" + data
                + "\",\"idTipo\":2,\"idEscopo\":1,\"idCategoria\":" + idCategoria + "}";
    }

    private long criarCategoria() {
        return QuarkusTransaction.requiringNew().call(() -> {
            Categoria c = new Categoria();
            c.setUsuario(categoriaRepository.getEntityManager().find(Usuario.class, Usuarios.DIEGO_ID));
            c.setNome("Teste " + System.nanoTime());
            c.setTipo(TipoTransacao.DESPESA);
            c.setCor("#123456");
            c.setAtiva(true);
            categoriaRepository.persist(c);
            return c.getId();
        });
    }
}
