package br.unitins.tp2.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import br.unitins.tp2.model.Cupom;
import br.unitins.tp2.model.Periodicidade;
import br.unitins.tp2.model.Plano;

// Restricao por plano e limite de usos do cupom (uso = adesao)
class RegrasCupomTest {

    private final Plano essencial = plano("Essencial", "19.90", "199.00");
    private final Plano empreendedor = plano("Empreendedor", "39.90", "399.00");

    @Test
    void cupomSemRestricaoESemLimiteValeParaTodos() {
        Cupom cupom = cupom("BEMVINDO10", null);

        assertNull(RegrasCupom.motivoParaNaoAplicar(cupom, essencial, false, () -> {
            throw new AssertionError("sem limite, nao conta usos");
        }));
        assertNull(RegrasCupom.motivoParaNaoAplicar(cupom, empreendedor, false, () -> 999));
    }

    @Test
    void cupomRestritoNaoValeParaOutroPlano() {
        Cupom cupom = cupom("PARCEIRO", null);
        cupom.getPlanos().add(empreendedor);

        assertNull(RegrasCupom.motivoParaNaoAplicar(cupom, empreendedor, false, () -> 0));
        assertEquals("O cupom PARCEIRO não vale para o plano Essencial. Vale para: Empreendedor.",
                RegrasCupom.motivoParaNaoAplicar(cupom, essencial, false, () -> 0));
    }

    @Test
    void limiteAtingidoBloqueiaNovaAdesao() {
        Cupom cupom = cupom("PARCEIRO", 1);

        assertNull(RegrasCupom.motivoParaNaoAplicar(cupom, essencial, false, () -> 0));
        assertEquals("O cupom PARCEIRO já atingiu o limite de 1 uso.",
                RegrasCupom.motivoParaNaoAplicar(cupom, essencial, false, () -> 1));
    }

    @Test
    void quemJaAderiuNaoGastaOutroUso() {
        Cupom cupom = cupom("BLACKFRIDAY", 100);

        assertNull(RegrasCupom.motivoParaNaoAplicar(cupom, essencial, true, () -> 100));
    }

    @Test
    void descontoDoPagamentoEOPrecoCheioMenosOCobrado() {
        Cupom cupom = cupom("BLACKFRIDAY", 100);
        cupom.setPercentualDesconto(new BigDecimal("30.00"));

        BigDecimal cobrado = essencial.calcularValor(Periodicidade.MENSAL, cupom);
        BigDecimal cheio = essencial.calcularValor(Periodicidade.MENSAL, null);

        assertEquals(new BigDecimal("13.93"), cobrado);
        assertEquals(new BigDecimal("5.97"), cheio.subtract(cobrado));
    }

    // ===== cupom digitado pelo cliente (Minha assinatura) =====

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 12);

    @Test
    void clienteRecebeSoQueOCupomNaoVale() {
        Cupom inativo = cupom("LANCAMENTO", null);
        inativo.setAtivo(false);
        Cupom vencido = cupom("BLACKFRIDAY", null);
        vencido.setValidade(LocalDate.of(2026, 11, 30));
        Cupom esgotado = cupom("PARCEIRO", 1);

        assertEquals(RegrasCupom.CUPOM_INVALIDO, RegrasCupom.motivoParaCliente(null, essencial, HOJE, false, () -> 0));
        assertEquals(RegrasCupom.CUPOM_INVALIDO, RegrasCupom.motivoParaCliente(inativo, essencial, HOJE, false, () -> 0));
        assertEquals(RegrasCupom.CUPOM_INVALIDO, RegrasCupom.motivoParaCliente(vencido, essencial, HOJE, false, () -> 0));
        assertEquals(RegrasCupom.CUPOM_INVALIDO, RegrasCupom.motivoParaCliente(esgotado, essencial, HOJE, false, () -> 1));
        // quem ja aderiu continua podendo usar
        assertNull(RegrasCupom.motivoParaCliente(esgotado, essencial, HOJE, true, () -> 1));
        // o ultimo dia da validade ainda vale
        vencido.setValidade(HOJE);
        assertNull(RegrasCupom.motivoParaCliente(vencido, essencial, HOJE, false, () -> 0));
    }

    @Test
    void clienteEscolheuPlanoQueOCupomNaoCobre() {
        Cupom cupom = cupom("PARCEIRO", null);
        cupom.getPlanos().add(empreendedor);

        assertEquals(RegrasCupom.CUPOM_DE_OUTRO_PLANO,
                RegrasCupom.motivoParaCliente(cupom, essencial, HOJE, false, () -> 0));
        assertNull(RegrasCupom.motivoParaCliente(cupom, empreendedor, HOJE, false, () -> 0));
        // sem plano escolhido nao confere a restricao
        assertNull(RegrasCupom.motivoParaCliente(cupom, null, HOJE, false, () -> 0));
    }

    private static Plano plano(String nome, String mensal, String anual) {
        Plano plano = new Plano();
        plano.setNome(nome);
        plano.setPrecoMensal(new BigDecimal(mensal));
        plano.setPrecoAnual(new BigDecimal(anual));
        plano.setAtivo(true);
        return plano;
    }

    private static Cupom cupom(String codigo, Integer limite) {
        Cupom cupom = new Cupom();
        cupom.setCodigo(codigo);
        cupom.setPercentualDesconto(new BigDecimal("10.00"));
        cupom.setValidade(LocalDate.of(2026, 12, 31));
        cupom.setAtivo(true);
        cupom.setLimiteUsos(limite);
        return cupom;
    }
}
