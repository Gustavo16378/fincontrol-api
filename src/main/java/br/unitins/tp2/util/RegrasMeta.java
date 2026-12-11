package br.unitins.tp2.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

import br.unitins.tp2.model.SituacaoMeta;

// RN02: semaforo da meta pelo percentual gasto do limite (alerta a partir de 80%, estourada a partir de
// 100%) e o aviso quando uma despesa faz a meta mudar de faixa.
public final class RegrasMeta {

    public static final BigDecimal PERCENTUAL_ALERTA = new BigDecimal("80");
    public static final BigDecimal PERCENTUAL_ESTOURO = new BigDecimal("100");
    private static final BigDecimal CEM = new BigDecimal("100");

    private RegrasMeta() {
    }

    // gasto / limite * 100, com 2 casas; limite zero ou nulo = 0
    public static BigDecimal percentual(BigDecimal gasto, BigDecimal limite) {
        if (limite == null || limite.signum() <= 0 || gasto == null)
            return BigDecimal.ZERO.setScale(2);
        return gasto.multiply(CEM).divide(limite, 2, RoundingMode.HALF_UP);
    }

    public static SituacaoMeta situacao(BigDecimal percentual) {
        if (percentual.compareTo(PERCENTUAL_ESTOURO) >= 0)
            return SituacaoMeta.ESTOURADA;
        if (percentual.compareTo(PERCENTUAL_ALERTA) >= 0)
            return SituacaoMeta.ALERTA;
        return SituacaoMeta.DENTRO;
    }

    // compara sem arredondar: 799,99 de 1.000 ainda esta dentro (o percentual exibido seria 80,00)
    public static SituacaoMeta situacao(BigDecimal gasto, BigDecimal limite) {
        if (limite == null || limite.signum() <= 0 || gasto == null)
            return SituacaoMeta.DENTRO;
        BigDecimal exato = gasto.multiply(CEM).divide(limite, 10, RoundingMode.HALF_UP);
        return situacao(exato);
    }

    // A faixa que a meta acabou de atingir (antes abaixo, depois acima): ESTOURADA ou ALERTA.
    // null = nada a avisar (continuou na mesma faixa ou o gasto diminuiu). Pular direto de baixo de 80%
    // para acima de 100% avisa so o estouro.
    public static SituacaoMeta faixaAtingida(BigDecimal gastoAntes, BigDecimal gastoDepois, BigDecimal limite) {
        SituacaoMeta antes = situacao(gastoAntes, limite);
        SituacaoMeta depois = situacao(gastoDepois, limite);
        if (depois == SituacaoMeta.ESTOURADA && antes != SituacaoMeta.ESTOURADA)
            return SituacaoMeta.ESTOURADA;
        if (depois == SituacaoMeta.ALERTA && antes == SituacaoMeta.DENTRO)
            return SituacaoMeta.ALERTA;
        return null;
    }
}
