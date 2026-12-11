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

// POST /irpf/simulacao com a tabela vigente do seed (05/2025) e a deducao por dependente de 189,59
@QuarkusTest
class SimuladorIrpfResourceTest {

    @Inject
    CategoriaRepository categoriaRepository;

    @Test
    @TestSecurity(user = Usuarios.JOAO, roles = "USER")
    @OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.JOAO_SUB))
    void simulaComRendaInformada() {
        given().contentType(ContentType.JSON)
                .body("{\"rendaMensal\":6500.00,\"dependentes\":1,\"outrasDeducoes\":0,\"usarReceitasDoMes\":false}")
                .when().post("/irpf/simulacao").then().statusCode(200)
                .body("deducaoDependentes", equalTo(189.59f))
                .body("baseCalculo", equalTo(6310.41f))
                .body("aliquota", equalTo(27.5f))
                .body("parcelaDeduzir", equalTo(908.73f))
                .body("impostoMensal", equalTo(826.63f))
                .body("aliquotaEfetiva", equalTo(12.72f))
                .body("impostoAnualEstimado", equalTo(9919.56f))
                .body("vigenciaTabela", equalTo("2025-05-01"))
                .body("faixas.size()", equalTo(5))
                .body("faixas.findAll { it.aplicada }.size()", equalTo(1))
                .body("faixas[4].aplicada", equalTo(true))
                .body("faixas[4].limiteSuperior", equalTo(null));
    }

    @Test
    @TestSecurity(user = Usuarios.BRUNO, roles = "USER")
    @OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.BRUNO_SUB))
    void usaAsReceitasDoMes() {
        QuarkusTransaction.requiringNew().run(() -> {
            var em = categoriaRepository.getEntityManager();
            Usuario bruno = em.find(Usuario.class, Usuarios.BRUNO_ID);
            Categoria c = new Categoria();
            c.setUsuario(bruno);
            c.setNome("Receita IRPF " + System.nanoTime());
            c.setTipo(TipoTransacao.RECEITA);
            c.setAtiva(true);
            em.persist(c);
            for (String valor : new String[] { "2000.00", "1000.00" }) {
                Transacao t = new Transacao();
                t.setUsuario(bruno);
                t.setCategoria(c);
                t.setDescricao("Receita");
                t.setValor(new BigDecimal(valor));
                t.setData(LocalDate.of(2033, 1, 10));
                t.setTipo(TipoTransacao.RECEITA);
                t.setEscopo(EscopoTransacao.PESSOAL);
                em.persist(t);
            }
        });
        given().contentType(ContentType.JSON)
                .body("{\"usarReceitasDoMes\":true,\"mes\":\"2033-01\",\"outrasDeducoes\":200}")
                .when().post("/irpf/simulacao").then().statusCode(200)
                .body("rendaMensal", equalTo(3000.0f))
                .body("baseCalculo", equalTo(2800.0f))
                .body("impostoMensal", equalTo(27.84f));
    }

    @Test
    @TestSecurity(user = Usuarios.JOAO, roles = "USER")
    @OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.JOAO_SUB))
    void validaOsCampos() {
        given().contentType(ContentType.JSON).body("{\"dependentes\":1}").when().post("/irpf/simulacao")
                .then().statusCode(400).body("errors[0].field", equalTo("rendaMensal"));
        given().contentType(ContentType.JSON).body("{\"rendaMensal\":-1}").when().post("/irpf/simulacao")
                .then().statusCode(400).body("errors[0].field", equalTo("rendaMensal"));
        given().contentType(ContentType.JSON).body("{\"rendaMensal\":1000,\"dependentes\":-2}")
                .when().post("/irpf/simulacao").then().statusCode(400)
                .body("errors[0].field", equalTo("dependentes"));
    }

    @Test
    @TestSecurity(user = Usuarios.DIEGO, roles = "USER")
    @OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.DIEGO_SUB))
    void planoSemFiscalRecebe403() {
        given().contentType(ContentType.JSON).body("{\"rendaMensal\":6500}").when().post("/irpf/simulacao")
                .then().statusCode(403)
                .body("detail", equalTo("O simulador de IRPF não está incluído no seu plano."));
    }
}
