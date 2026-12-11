package br.unitins.tp2.resource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import br.unitins.tp2.model.Categoria;
import br.unitins.tp2.model.EscopoTransacao;
import br.unitins.tp2.model.Meta;
import br.unitins.tp2.model.TipoTransacao;
import br.unitins.tp2.model.Transacao;
import br.unitins.tp2.model.Usuario;
import br.unitins.tp2.testes.Usuarios;
import io.quarkus.hibernate.orm.panache.Panache;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.quarkus.test.security.oidc.Claim;
import io.quarkus.test.security.oidc.OidcSecurity;
import jakarta.persistence.EntityManager;

// GET /meu-painel com dados montados para a Patricia (sem dados no seed) em meses passados (2025)
@QuarkusTest
@TestSecurity(user = Usuarios.PATRICIA, roles = "USER")
@OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.PATRICIA_SUB))
class PainelUsuarioResourceTest {

    private static Long alimentacao;
    private static Long transporte;

    @BeforeAll
    static void montarDados() {
        QuarkusTransaction.requiringNew().run(() -> {
            EntityManager em = Panache.getEntityManager();
            if (alimentacao != null)
                return;
            Usuario patricia = em.find(Usuario.class, Usuarios.PATRICIA_ID);
            Categoria salario = categoria(em, patricia, "Salário teste", TipoTransacao.RECEITA, "#4F46E5");
            Categoria ali = categoria(em, patricia, "Alimentação teste", TipoTransacao.DESPESA, "#F59E0B");
            Categoria tra = categoria(em, patricia, "Transporte teste", TipoTransacao.DESPESA, "#EF4444");
            // agosto/2025: so alimentacao
            transacao(em, patricia, salario, "2025-08-05", "5000.00");
            transacao(em, patricia, ali, "2025-08-10", "500.00");
            // setembro/2025: alimentacao 600, transporte 400
            transacao(em, patricia, salario, "2025-09-05", "5000.00");
            transacao(em, patricia, ali, "2025-09-10", "600.00");
            transacao(em, patricia, tra, "2025-09-12", "300.00");
            transacao(em, patricia, tra, "2025-09-20", "100.00");
            Meta meta = new Meta();
            meta.setUsuario(patricia);
            meta.setCategoria(ali);
            meta.setMesReferencia(LocalDate.of(2025, 9, 1));
            meta.setValorLimite(new BigDecimal("700.00"));
            em.persist(meta);
            alimentacao = ali.getId();
            transporte = tra.getId();
        });
    }

    @Test
    void totaisVariacaoEProjecaoDeMesFechado() {
        given().queryParam("mes", "2025-09").when().get("/meu-painel").then().statusCode(200)
                .body("mes", equalTo("2025-09"))
                .body("receitas", equalTo(5000.0f))
                .body("despesas", equalTo(1000.0f))
                .body("saldo", equalTo(4000.0f))
                .body("receitasMesAnterior", equalTo(5000.0f))
                .body("despesasMesAnterior", equalTo(500.0f))
                .body("variacaoDespesasPercentual", equalTo(100.0f))
                // mes passado: projecao = despesas do mes
                .body("projecaoDespesasFimMes", equalTo(1000.0f))
                .body("diasRestantes", equalTo(0));
    }

    @Test
    void gastosPorCategoriaComVariacao() {
        given().queryParam("mes", "2025-09").when().get("/meu-painel").then().statusCode(200)
                .body("gastosPorCategoria.size()", equalTo(2))
                .body("gastosPorCategoria[0].idCategoria", equalTo(alimentacao.intValue()))
                .body("gastosPorCategoria[0].total", equalTo(600.0f))
                .body("gastosPorCategoria[0].percentual", equalTo(60.0f))
                .body("gastosPorCategoria[0].cor", equalTo("#F59E0B"))
                .body("gastosPorCategoria[0].totalMesAnterior", equalTo(500.0f))
                .body("gastosPorCategoria[0].variacaoPercentual", equalTo(20.0f))
                .body("gastosPorCategoria[1].idCategoria", equalTo(transporte.intValue()))
                .body("gastosPorCategoria[1].variacaoPercentual", nullValue());
    }

    @Test
    void evolucaoMetasEUltimasTransacoes() {
        given().queryParam("mes", "2025-09").when().get("/meu-painel").then().statusCode(200)
                .body("evolucao.size()", equalTo(6))
                .body("evolucao[0].mes", equalTo("2025-04"))
                .body("evolucao[5].mes", equalTo("2025-09"))
                .body("evolucao[4].despesas", equalTo(500.0f))
                .body("evolucao[4].saldo", equalTo(4500.0f))
                .body("metas.size()", equalTo(1))
                .body("metas[0].categoria", equalTo("Alimentação teste"))
                .body("metas[0].gasto", equalTo(600.0f))
                .body("metas[0].percentual", equalTo(85.71f))
                .body("metas[0].situacao.nome", equalTo("Alerta"))
                .body("ultimasTransacoes.size()", equalTo(4))
                .body("ultimasTransacoes[0].data", equalTo("2025-09-20"));
    }

    @Test
    void mesVazioEFormatoInvalido() {
        given().queryParam("mes", "2025-01").when().get("/meu-painel").then().statusCode(200)
                .body("despesas", equalTo(0.0f))
                .body("variacaoDespesasPercentual", nullValue())
                .body("gastosPorCategoria.size()", equalTo(0));
        given().queryParam("mes", "setembro").when().get("/meu-painel").then().statusCode(400)
                .body("errors[0].field", equalTo("mes"));
        // sem mes: o mes atual
        given().when().get("/meu-painel").then().statusCode(200)
                .body("mes", equalTo(YearMonth.now().toString()));
    }

    @Test
    @TestSecurity(user = Usuarios.ADMIN, roles = "ADMIN")
    @OidcSecurity(claims = @Claim(key = "sub", value = Usuarios.ADMIN_SUB))
    void adminNaoVeOPainelDoUsuario() {
        given().when().get("/meu-painel").then().statusCode(403);
    }

    private static Categoria categoria(EntityManager em, Usuario usuario, String nome, TipoTransacao tipo,
            String cor) {
        Categoria c = new Categoria();
        c.setUsuario(usuario);
        c.setNome(nome);
        c.setTipo(tipo);
        c.setCor(cor);
        c.setAtiva(true);
        em.persist(c);
        return c;
    }

    private static void transacao(EntityManager em, Usuario usuario, Categoria categoria, String data,
            String valor) {
        Transacao t = new Transacao();
        t.setUsuario(usuario);
        t.setCategoria(categoria);
        t.setDescricao("Painel " + data);
        t.setValor(new BigDecimal(valor));
        t.setData(LocalDate.parse(data));
        t.setTipo(categoria.getTipo());
        t.setEscopo(EscopoTransacao.PESSOAL);
        em.persist(t);
    }
}
