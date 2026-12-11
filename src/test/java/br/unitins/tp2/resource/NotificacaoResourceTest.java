package br.unitins.tp2.resource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.unitins.tp2.mensageria.Eventos;
import br.unitins.tp2.model.Notificacao;
import br.unitins.tp2.model.TipoNotificacao;
import br.unitins.tp2.model.TipoTransacao;
import br.unitins.tp2.model.Usuario;
import br.unitins.tp2.repository.NotificacaoRepository;
import br.unitins.tp2.testes.Mensageria;
import br.unitins.tp2.testes.Usuarios;
import io.quarkus.mailer.Mail;
import io.quarkus.mailer.MockMailbox;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.quarkus.test.security.oidc.Claim;
import io.quarkus.test.security.oidc.OidcSecurity;
import io.restassured.http.ContentType;
import io.smallrye.reactive.messaging.memory.InMemoryConnector;
import io.vertx.core.json.JsonObject;
import jakarta.enterprise.inject.Any;
import jakarta.inject.Inject;

// Mensageria de ponta a ponta com os canais em memoria: o service publica o evento depois do commit,
// o consumidor grava a notificacao (e manda o e-mail nos tipos marcados) e o usuario le pela API.
@QuarkusTest
class NotificacaoResourceTest {

    @Inject
    @Any
    InMemoryConnector connector;

    @Inject
    MockMailbox mailbox;

    @Inject
    NotificacaoRepository notificacaoRepository;

    @BeforeEach
    void limpar() {
        Mensageria.limpar(connector);
        mailbox.clear();
    }

    @Test
    @TestSecurity(user = Usuarios.JOAO, roles = "USER")
    @OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.JOAO_SUB))
    void transacaoCriadaPublicaEventoQueViraNotificacao() {
        long antes = contarDoUsuario(Usuarios.JOAO_ID);

        given().contentType(ContentType.JSON)
                .body("{\"descricao\":\"Teste mensageria\",\"valor\":12.34,\"data\":\"2026-12-05\","
                        + "\"idTipo\":2,\"idEscopo\":1,\"idCategoria\":" + categoriaDeDespesaDoJoao() + "}")
                .when().post("/transacoes").then().statusCode(200);

        List<Mensageria.Publicado> publicados = Mensageria.publicados(connector, "transacao.criada");
        assertEquals(1, publicados.size());
        JsonObject corpo = publicados.get(0).corpo();
        assertEquals("TRANSACAO_CRIADA", corpo.getString("tipo"));
        assertEquals(Usuarios.JOAO_ID, corpo.getLong("idUsuario"));
        assertTrue(corpo.getString("mensagem").startsWith("Despesa de R$ 12,34 lançada em "), corpo.encode());

        Mensageria.entregarPublicados(connector);
        Mensageria.aguardar(() -> contarDoUsuario(Usuarios.JOAO_ID) > antes);

        String nova = "items.find { it.mensagem.startsWith('Despesa de R$ 12,34') }";
        given().queryParam("pageSize", 100).when().get("/notificacoes").then().statusCode(200)
                .body(nova + ".tipo.id", equalTo(2))
                .body(nova + ".tipo.nome", equalTo("Transação lançada"))
                .body(nova + ".lida", equalTo(false))
                .body(nova + ".link", equalTo("/transacoes"));
        // TRANSACAO_CRIADA nao manda e-mail
        assertTrue(mailbox.getMailsSentTo(Usuarios.JOAO).isEmpty());
    }

    @Test
    @TestSecurity(user = Usuarios.JOAO, roles = "USER")
    @OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.JOAO_SUB))
    void transacaoQueFalhaNaoPublica() {
        // categoria inexistente: a transacao e desfeita e nada sai no exchange (AFTER_SUCCESS)
        given().contentType(ContentType.JSON)
                .body("{\"descricao\":\"Falha\",\"valor\":1,\"data\":\"2026-12-05\",\"idTipo\":2,"
                        + "\"idEscopo\":1,\"idCategoria\":999999}")
                .when().post("/transacoes").then().statusCode(400);
        assertTrue(Mensageria.publicados(connector).isEmpty());
    }

    @Test
    void eventoComEmailGravaNotificacaoEEnviaEmail() {
        long antes = contarDoUsuario(Usuarios.JOAO_ID);
        connector.source("notificacoes-in").send(JsonObject.mapFrom(Eventos.boasVindas(Usuarios.JOAO_ID, "João")));

        Mensageria.aguardar(() -> !mailbox.getMailsSentTo(Usuarios.JOAO).isEmpty());
        Mail mail = mailbox.getMailsSentTo(Usuarios.JOAO).get(0);
        assertEquals("FinControl: Boas-vindas ao FinControl", mail.getSubject());
        assertTrue(mail.getHtml().contains("/inicio"));
        assertTrue(contarDoUsuario(Usuarios.JOAO_ID) > antes);
    }

    @Test
    void eventoDeUsuarioInexistenteEIgnorado() {
        long total = QuarkusTransaction.requiringNew().call(() -> notificacaoRepository.count());
        connector.source("notificacoes-in").send(JsonObject.mapFrom(Eventos.boasVindas(999_999L, "Ninguém")));
        connector.source("notificacoes-in").send(JsonObject.mapFrom(Eventos.boasVindas(Usuarios.DIEGO_ID, "Diego")));
        Mensageria.aguardar(() -> !mailbox.getMailsSentTo(Usuarios.DIEGO).isEmpty());
        assertEquals(total + 1, QuarkusTransaction.requiringNew().call(() -> notificacaoRepository.count()));
    }

    @Test
    @TestSecurity(user = Usuarios.JOAO, roles = "USER")
    @OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.JOAO_SUB))
    void marcaComoLidaEContaAsNaoLidas() {
        Long id = criar(Usuarios.JOAO_ID);
        int naoLidas = given().when().get("/notificacoes/nao-lidas").then().statusCode(200)
                .extract().path("total");
        assertTrue(naoLidas >= 1);

        given().when().patch("/notificacoes/" + id + "/leitura").then().statusCode(204);
        given().when().get("/notificacoes/nao-lidas").then().body("total", equalTo(naoLidas - 1));
        given().queryParam("somenteNaoLidas", true).queryParam("pageSize", 100).when().get("/notificacoes")
                .then().statusCode(200).body("items.lida", everyItem(equalTo(false)));

        criar(Usuarios.JOAO_ID);
        given().when().patch("/notificacoes/leitura").then().statusCode(204);
        given().when().get("/notificacoes/nao-lidas").then().body("total", equalTo(0));
        given().queryParam("pageSize", 100).when().get("/notificacoes").then()
                .body("items.id", hasItem(id.intValue()));
    }

    @Test
    @TestSecurity(user = Usuarios.JOAO, roles = "USER")
    @OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.JOAO_SUB))
    void notificacaoDeOutroUsuarioResponde404() {
        Long doDiego = criar(Usuarios.DIEGO_ID);
        given().when().patch("/notificacoes/" + doDiego + "/leitura").then().statusCode(404);
        given().queryParam("pageSize", 100).when().get("/notificacoes").then()
                .body("items.id", not(hasItem(doDiego.intValue())));
        boolean lida = QuarkusTransaction.requiringNew()
                .call(() -> notificacaoRepository.findById(doDiego).getLida());
        assertFalse(lida);
    }

    @Test
    @TestSecurity(user = Usuarios.ADMIN, roles = "ADMIN")
    @OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.ADMIN_SUB))
    void adminNaoAcessa() {
        given().when().get("/notificacoes").then().statusCode(403);
    }

    @Test
    void semTokenRecebe401() {
        given().when().get("/notificacoes/nao-lidas").then().statusCode(401);
    }

    private Long criar(long idUsuario) {
        return QuarkusTransaction.requiringNew().call(() -> {
            Notificacao n = new Notificacao();
            n.setUsuario(notificacaoRepository.getEntityManager().find(Usuario.class, idUsuario));
            n.setTipo(TipoNotificacao.TRANSACAO_CRIADA);
            n.setTitulo("Teste");
            n.setMensagem("Notificação de teste");
            n.setLida(false);
            notificacaoRepository.persist(n);
            return n.getId();
        });
    }

    private long contarDoUsuario(long idUsuario) {
        return QuarkusTransaction.requiringNew().call(() -> notificacaoRepository.count("usuario.id", idUsuario));
    }

    private Long categoriaDeDespesaDoJoao() {
        return QuarkusTransaction.requiringNew().call(() -> notificacaoRepository.getEntityManager()
                .createQuery("select c.id from Categoria c where c.usuario.id = 2 and c.tipo = :tipo", Long.class)
                .setParameter("tipo", TipoTransacao.DESPESA)
                .setMaxResults(1).getSingleResult());
    }
}
