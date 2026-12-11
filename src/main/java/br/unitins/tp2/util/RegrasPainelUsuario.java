package br.unitins.tp2.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

// Indicadores do painel do usuario (RN01, RN03, RN04), calculados no servidor e sem Quarkus.
public final class RegrasPainelUsuario {

    private static final BigDecimal CEM = new BigDecimal("100");
    public static final int MESES_EVOLUCAO = 6;

    private RegrasPainelUsuario() {
    }

    // RN01: saldo = receitas - despesas
    public static BigDecimal saldo(BigDecimal receitas, BigDecimal despesas) {
        return dinheiro(receitas).subtract(dinheiro(despesas));
    }

    // RN04: variacao % do atual sobre o anterior, com 2 casas; null quando o anterior e zero (sem base)
    public static BigDecimal variacaoPercentual(BigDecimal atual, BigDecimal anterior) {
        if (anterior == null || anterior.signum() == 0)
            return null;
        return dinheiro(atual).subtract(anterior).multiply(CEM).divide(anterior, 2, RoundingMode.HALF_UP);
    }

    // participacao da parte no total, com 2 casas (0 se o total e zero)
    public static BigDecimal percentualDoTotal(BigDecimal parte, BigDecimal total) {
        if (total == null || total.signum() == 0)
            return BigDecimal.ZERO.setScale(2);
        return dinheiro(parte).multiply(CEM).divide(total, 2, RoundingMode.HALF_UP);
    }

    // RN03: projecao das despesas no fim do mes.
    // - mes atual: (despesas ate hoje / dia de hoje) x dias do mes, nunca abaixo do que ja foi lancado no mes;
    // - mes passado: as despesas do mes (ja fechado);
    // - mes futuro: 0.
    public static BigDecimal projecaoDespesas(BigDecimal despesasAteHoje, BigDecimal despesasDoMes, YearMonth mes,
            LocalDate hoje) {
        YearMonth atual = YearMonth.from(hoje);
        if (mes.isBefore(atual))
            return dinheiro(despesasDoMes);
        if (mes.isAfter(atual))
            return BigDecimal.ZERO.setScale(2);

        BigDecimal projecao = dinheiro(despesasAteHoje)
                .multiply(BigDecimal.valueOf(mes.lengthOfMonth()))
                .divide(BigDecimal.valueOf(hoje.getDayOfMonth()), 2, RoundingMode.HALF_UP);
        return projecao.max(dinheiro(despesasDoMes));
    }

    // dias que faltam para o fim do mes depois de hoje (mes passado: 0; futuro: o mes inteiro)
    public static int diasRestantes(YearMonth mes, LocalDate hoje) {
        YearMonth atual = YearMonth.from(hoje);
        if (mes.isBefore(atual))
            return 0;
        if (mes.isAfter(atual))
            return mes.lengthOfMonth();
        return mes.lengthOfMonth() - hoje.getDayOfMonth();
    }

    // os N meses que terminam no mes pedido, do mais antigo para o mais recente
    public static List<YearMonth> mesesAte(YearMonth mes, int quantidade) {
        List<YearMonth> meses = new ArrayList<>(quantidade);
        for (int i = quantidade - 1; i >= 0; i--)
            meses.add(mes.minusMonths(i));
        return meses;
    }

    public static BigDecimal dinheiro(BigDecimal valor) {
        return (valor == null ? BigDecimal.ZERO : valor).setScale(2, RoundingMode.HALF_UP);
    }
}
