package br.unitins.tp2.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import br.unitins.tp2.model.SituacaoMeta;

class RegrasMetaTest {

    private static final BigDecimal LIMITE = new BigDecimal("1000.00");

    private static BigDecimal v(String valor) {
        return new BigDecimal(valor);
    }

    @Test
    void percentualComDuasCasas() {
        assertEquals(v("82.05"), RegrasMeta.percentual(v("820.50"), LIMITE));
        assertEquals(v("33.33"), RegrasMeta.percentual(v("1"), v("3")));
        assertEquals(v("150.00"), RegrasMeta.percentual(v("1500"), LIMITE));
        assertEquals(v("0.00"), RegrasMeta.percentual(v("10"), BigDecimal.ZERO));
    }

    @Test
    void semaforoPorFaixa() {
        assertEquals(SituacaoMeta.DENTRO, RegrasMeta.situacao(v("799.99"), LIMITE));
        assertEquals(SituacaoMeta.ALERTA, RegrasMeta.situacao(v("800.00"), LIMITE));
        assertEquals(SituacaoMeta.ALERTA, RegrasMeta.situacao(v("999.99"), LIMITE));
        assertEquals(SituacaoMeta.ESTOURADA, RegrasMeta.situacao(v("1000.00"), LIMITE));
        assertEquals(SituacaoMeta.ESTOURADA, RegrasMeta.situacao(v("2000.00"), LIMITE));
    }

    @Test
    void avisaSoQuandoCruzaAFaixa() {
        assertEquals(SituacaoMeta.ALERTA, RegrasMeta.faixaAtingida(v("700"), v("850"), LIMITE));
        assertEquals(SituacaoMeta.ESTOURADA, RegrasMeta.faixaAtingida(v("900"), v("1000"), LIMITE));
        // pulou direto: avisa so o estouro
        assertEquals(SituacaoMeta.ESTOURADA, RegrasMeta.faixaAtingida(v("100"), v("1200"), LIMITE));
        // ja estava na faixa: nao repete
        assertNull(RegrasMeta.faixaAtingida(v("850"), v("900"), LIMITE));
        assertNull(RegrasMeta.faixaAtingida(v("1100"), v("1200"), LIMITE));
        // gasto diminuiu
        assertNull(RegrasMeta.faixaAtingida(v("900"), v("500"), LIMITE));
        assertNull(RegrasMeta.faixaAtingida(v("100"), v("200"), LIMITE));
    }
}
