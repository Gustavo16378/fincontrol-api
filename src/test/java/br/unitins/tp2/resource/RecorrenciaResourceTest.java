package br.unitins.tp2.resource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.unitins.tp2.model.Categoria;
import br.unitins.tp2.model.EscopoTransacao;
import br.unitins.tp2.model.Recorrencia;
import br.unitins.tp2.model.TipoTransacao;
import br.unitins.tp2.model.Usuario;
import br.unitins.tp2.repository.CategoriaRepository;
import br.unitins.tp2.service.RecorrenciaService;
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

// Recorrencias do Bruno (Empreendedor, sem dados no seed); o Diego (Gratuito) nao tem o modulo (RN17)
@QuarkusTest
class RecorrenciaResourceTest {

    @Inject
    CategoriaRepository categoriaRepository;

    @Inject
    RecorrenciaService recorrenciaService;

    @Inject
    @Any
    InMemoryConnector connector;

    @BeforeEach
    void limpar() {
        Mensageria.limpar(connector);
    }

    @Test
    @TestSecurity(user = Usuarios.BRUNO, roles = "USER")
    @OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.BRUNO_SUB))
    void criaGeraOsMesesPendentesUmaVezSoEExclui() {
        long categoria = criarCategoria(Usuarios.BRUNO_ID, TipoTransacao.DESPESA);
        LocalDate inicio = LocalDate.now().minusMonths(2).withDayOfMonth(1);

        int id = given().contentType(ContentType.JSON).body(recorrencia(categoria, 2, 1, inicio, null))
                .when().post("/recorrencias").then().statusCode(200)
                .body("ativa", equalTo(true))
                .body("ultimaGeracao", nullValue())
                .body("proximaData", equalTo(inicio.toString()))
                .body("tipo.nome", equalTo("Despesa"))
                .extract().path("id");

        given().when().post("/recorrencias/geracao").then().statusCode(200).body("geradas", equalTo(3));
        assertEquals(1, Mensageria.publicados(connector, "recorrencia.gerada").size());
        given().when().post("/recorrencias/geracao").then().statusCode(200).body("geradas", equalTo(0));

        given().when().get("/recorrencias/" + id).then().statusCode(200)
                .body("ultimaGeracao", equalTo(LocalDate.now().withDayOfMonth(1).toString()))
                .body("proximaData", equalTo(LocalDate.now().plusMonths(1).withDayOfMonth(1).toString()));
        given().queryParam("idCategoria", categoria).queryParam("pageSize", 50).when().get("/transacoes")
                .then().statusCode(200)
                .body("totalItems", equalTo(3))
                .body("items.idRecorrencia", everyItem(equalTo(id)));

        // excluir a recorrencia mantem as transacoes, sem o vinculo
        given().when().delete("/recorrencias/" + id).then().statusCode(204);
        given().when().get("/recorrencias/" + id).then().statusCode(404);
        given().queryParam("idCategoria", categoria).when().get("/transacoes").then()
                .body("totalItems", equalTo(3))
                .body("items.idRecorrencia", everyItem(nullValue()));
    }

    @Test
    @TestSecurity(user = Usuarios.BRUNO, roles = "USER")
    @OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.BRUNO_SUB))
    void validaCategoriaEDatas() {
        long receita = criarCategoria(Usuarios.BRUNO_ID, TipoTransacao.RECEITA);
        given().contentType(ContentType.JSON).body(recorrencia(receita, 2, 10, LocalDate.of(2026, 1, 1), null))
                .when().post("/recorrencias").then().statusCode(400)
                .body("errors[0].field", equalTo("idCategoria"));
        given().contentType(ContentType.JSON)
                .body(recorrencia(receita, 1, 10, LocalDate.of(2026, 5, 1), LocalDate.of(2026, 4, 1)))
                .when().post("/recorrencias").then().statusCode(400)
                .body("errors[0].field", equalTo("dataFim"));
        given().contentType(ContentType.JSON).body(recorrencia(receita, 1, 32, LocalDate.of(2026, 5, 1), null))
                .when().post("/recorrencias").then().statusCode(400)
                .body("errors[0].field", equalTo("diaDoMes"));
        long doJoao = criarCategoria(Usuarios.JOAO_ID, TipoTransacao.RECEITA);
        given().contentType(ContentType.JSON).body(recorrencia(doJoao, 1, 10, LocalDate.of(2026, 5, 1), null))
                .when().post("/recorrencias").then().statusCode(400)
                .body("errors[0].field", equalTo("idCategoria"));
    }

    @Test
    @TestSecurity(user = Usuarios.BRUNO, roles = "USER")
    @OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.BRUNO_SUB))
    void recorrenciaDeOutroUsuarioResponde404() {
        long categoria = criarCategoria(Usuarios.JOAO_ID, TipoTransacao.DESPESA);
        Long doJoao = QuarkusTransaction.requiringNew().call(() -> {
            Recorrencia r = new Recorrencia();
            r.setUsuario(categoriaRepository.getEntityManager().find(Usuario.class, Usuarios.JOAO_ID));
            r.setDescricao("Do João");
            r.setValor(BigDecimal.TEN);
            r.setTipo(TipoTransacao.DESPESA);
            r.setEscopo(EscopoTransacao.PESSOAL);
            r.setCategoria(categoriaRepository.findById(categoria));
            r.setDiaDoMes(10);
            r.setDataInicio(LocalDate.of(2026, 1, 1));
            r.setAtiva(true);
            categoriaRepository.getEntityManager().persist(r);
            return r.getId();
        });
        given().when().get("/recorrencias/" + doJoao).then().statusCode(404);
        given().when().delete("/recorrencias/" + doJoao).then().statusCode(404);
    }

    @Test
    @TestSecurity(user = Usuarios.BRUNO, roles = "USER")
    @OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.BRUNO_SUB))
    void agendadorGeraParaTodos() {
        long categoria = criarCategoria(Usuarios.BRUNO_ID, TipoTransacao.RECEITA);
        LocalDate inicio = LocalDate.now().withDayOfMonth(1);
        given().contentType(ContentType.JSON).body(recorrencia(categoria, 1, 1, inicio, null))
                .when().post("/recorrencias").then().statusCode(200);

        recorrenciaService.gerarParaTodos();
        given().queryParam("idCategoria", categoria).when().get("/transacoes").then().body("totalItems", equalTo(1));
    }

    @Test
    @TestSecurity(user = Usuarios.DIEGO, roles = "USER")
    @OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.DIEGO_SUB))
    void planoSemOModuloRecebe403() {
        given().when().get("/recorrencias").then().statusCode(403)
                .body("detail", equalTo("Recorrências não estão incluídas no seu plano."));
        given().when().post("/recorrencias/geracao").then().statusCode(403);
        given().contentType(ContentType.JSON).body(recorrencia(1, 1, 1, LocalDate.of(2026, 1, 1), null))
                .when().post("/recorrencias").then().statusCode(403);
    }

    private static String recorrencia(long idCategoria, int idTipo, int dia, LocalDate inicio, LocalDate fim) {
        return "{\"descricao\":\"Recorrência de teste\",\"valor\":100.00,\"idTipo\":" + idTipo
                + ",\"idEscopo\":1,\"idCategoria\":" + idCategoria + ",\"diaDoMes\":" + dia + ",\"dataInicio\":\""
                + inicio + "\",\"dataFim\":" + (fim == null ? "null" : "\"" + fim + "\"") + ",\"ativa\":true}";
    }

    private long criarCategoria(long idUsuario, TipoTransacao tipo) {
        return QuarkusTransaction.requiringNew().call(() -> {
            Categoria c = new Categoria();
            c.setUsuario(categoriaRepository.getEntityManager().find(Usuario.class, idUsuario));
            c.setNome("Teste " + System.nanoTime());
            c.setTipo(tipo);
            c.setCor("#123456");
            c.setAtiva(true);
            categoriaRepository.persist(c);
            return c.getId();
        });
    }
}
