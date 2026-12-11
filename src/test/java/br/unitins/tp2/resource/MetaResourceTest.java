package br.unitins.tp2.resource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import br.unitins.tp2.model.Categoria;
import br.unitins.tp2.model.Meta;
import br.unitins.tp2.model.TipoTransacao;
import br.unitins.tp2.model.Usuario;
import br.unitins.tp2.repository.CategoriaRepository;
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

// Metas do Joao (plano Empreendedor). Cada teste cria a propria categoria de despesa e usa um mes
// distante do seed, para nao depender da ordem dos testes nem dos dados da demonstracao.
@QuarkusTest
@TestSecurity(user = Usuarios.JOAO, roles = "USER")
@OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.JOAO_SUB))
class MetaResourceTest {

    @Inject
    @Any
    InMemoryConnector connector;

    @Inject
    CategoriaRepository categoriaRepository;

    @BeforeEach
    void limpar() {
        Mensageria.limpar(connector);
    }

    @Test
    void criaListaAlteraEExclui() {
        long categoria = criarCategoria(Usuarios.JOAO_ID, TipoTransacao.DESPESA);
        lancar(categoria, "2030-01-10", "250.00");

        int id = given().contentType(ContentType.JSON)
                .body(meta(categoria, "2030-01", "1000.00"))
                .when().post("/metas").then().statusCode(200)
                .body("mes", equalTo("2030-01"))
                .body("gasto", equalTo(250.0f))
                .body("percentual", equalTo(25.0f))
                .body("situacao.id", equalTo(1))
                .body("situacao.nome", equalTo("Dentro do limite"))
                .body("categoria.id", equalTo((int) categoria))
                .extract().path("id");

        given().queryParam("mes", "2030-01").when().get("/metas").then().statusCode(200)
                .body("id", hasItem(id));

        given().contentType(ContentType.JSON).body(meta(categoria, "2030-01", "300.00"))
                .when().put("/metas/" + id).then().statusCode(200)
                .body("percentual", equalTo(83.33f))
                .body("situacao.nome", equalTo("Alerta"));

        given().when().get("/metas/" + id).then().statusCode(200).body("valorLimite", equalTo(300.0f));
        given().when().delete("/metas/" + id).then().statusCode(204);
        given().when().get("/metas/" + id).then().statusCode(404);
    }

    @Test
    void naoAceitaCategoriaDeReceitaNemRepetida() {
        long receita = criarCategoria(Usuarios.JOAO_ID, TipoTransacao.RECEITA);
        given().contentType(ContentType.JSON).body(meta(receita, "2030-02", "100"))
                .when().post("/metas").then().statusCode(400)
                .body("errors[0].field", equalTo("idCategoria"));

        long despesa = criarCategoria(Usuarios.JOAO_ID, TipoTransacao.DESPESA);
        given().contentType(ContentType.JSON).body(meta(despesa, "2030-02", "100"))
                .when().post("/metas").then().statusCode(200);
        given().contentType(ContentType.JSON).body(meta(despesa, "2030-02", "200"))
                .when().post("/metas").then().statusCode(400)
                .body("errors[0].field", equalTo("idCategoria"));

        given().contentType(ContentType.JSON).body(meta(despesa, "2030/03", "0"))
                .when().post("/metas").then().statusCode(400);
    }

    @Test
    void categoriaEMetaDeOutroUsuarioRespondem404() {
        long doDiego = criarCategoria(Usuarios.DIEGO_ID, TipoTransacao.DESPESA);
        given().contentType(ContentType.JSON).body(meta(doDiego, "2030-04", "100"))
                .when().post("/metas").then().statusCode(400)
                .body("errors[0].field", equalTo("idCategoria"));

        Long metaDoDiego = QuarkusTransaction.requiringNew().call(() -> {
            Meta m = new Meta();
            m.setUsuario(categoriaRepository.getEntityManager().find(Usuario.class, Usuarios.DIEGO_ID));
            m.setCategoria(categoriaRepository.findById(doDiego));
            m.setMesReferencia(LocalDate.of(2030, 4, 1));
            m.setValorLimite(new BigDecimal("100"));
            categoriaRepository.getEntityManager().persist(m);
            return m.getId();
        });
        given().when().get("/metas/" + metaDoDiego).then().statusCode(404);
        given().contentType(ContentType.JSON).body(meta(criarCategoria(Usuarios.JOAO_ID, TipoTransacao.DESPESA),
                "2030-04", "100")).when().put("/metas/" + metaDoDiego).then().statusCode(404);
        given().when().delete("/metas/" + metaDoDiego).then().statusCode(404);
        given().queryParam("mes", "2030-04").when().get("/metas").then()
                .body("id", not(hasItem(metaDoDiego.intValue())));
    }

    @Test
    void copiaSoAsCategoriasQueFaltamNoDestino() {
        long a = criarCategoria(Usuarios.JOAO_ID, TipoTransacao.DESPESA);
        long b = criarCategoria(Usuarios.JOAO_ID, TipoTransacao.DESPESA);
        given().contentType(ContentType.JSON).body(meta(a, "2030-05", "100")).post("/metas").then().statusCode(200);
        given().contentType(ContentType.JSON).body(meta(b, "2030-05", "200")).post("/metas").then().statusCode(200);
        given().contentType(ContentType.JSON).body(meta(a, "2030-06", "999")).post("/metas").then().statusCode(200);

        List<Float> limites = given().queryParam("de", "2030-05").queryParam("para", "2030-06")
                .when().post("/metas/copia").then().statusCode(200)
                .body("size()", equalTo(2))
                .body("mes", everyItem(equalTo("2030-06")))
                .extract().path("valorLimite");
        // a meta que ja existia no destino nao muda
        assertTrue(limites.contains(999.0f) && limites.contains(200.0f), limites.toString());

        given().queryParam("de", "2030-05").queryParam("para", "2030-05").when().post("/metas/copia")
                .then().statusCode(400).body("errors[0].field", equalTo("para"));
    }

    @Test
    void despesaQueCruzaAFaixaDisparaOAlerta() {
        long categoria = criarCategoria(Usuarios.JOAO_ID, TipoTransacao.DESPESA);
        given().contentType(ContentType.JSON).body(meta(categoria, "2030-07", "100.00"))
                .post("/metas").then().statusCode(200);

        lancar(categoria, "2030-07-01", "50.00");
        assertTrue(Mensageria.publicados(connector, "meta.alerta").isEmpty());

        lancar(categoria, "2030-07-02", "35.00");
        assertEquals(1, Mensageria.publicados(connector, "meta.alerta").size());
        assertTrue(Mensageria.publicados(connector, "meta.alerta").get(0).corpo().getString("mensagem")
                .contains("85%"));

        lancar(categoria, "2030-07-03", "5.00");
        assertEquals(1, Mensageria.publicados(connector, "meta.alerta").size());

        lancar(categoria, "2030-07-04", "20.00");
        assertEquals(1, Mensageria.publicados(connector, "meta.estourada").size());
        // receita na mesma categoria nao conta (e outra categoria/mes nao tem meta)
        lancar(categoria, "2030-08-01", "500.00");
        assertEquals(1, Mensageria.publicados(connector, "meta.estourada").size());
    }

    private static String meta(long idCategoria, String mes, String limite) {
        return "{\"idCategoria\":" + idCategoria + ",\"mes\":\"" + mes + "\",\"valorLimite\":" + limite + "}";
    }

    private static void lancar(long idCategoria, String data, String valor) {
        given().contentType(ContentType.JSON)
                .body("{\"descricao\":\"Despesa de teste\",\"valor\":" + valor + ",\"data\":\"" + data
                        + "\",\"idTipo\":2,\"idEscopo\":1,\"idCategoria\":" + idCategoria + "}")
                .when().post("/transacoes").then().statusCode(200);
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
