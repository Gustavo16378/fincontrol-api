package br.unitins.tp2.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

// RN10: IRPF mensal pela tabela progressiva, sem banco.
// base = renda - dependentes x deducao por dependente - outras deducoes (nunca negativa);
// imposto = base x aliquota da faixa - parcela a deduzir (nunca negativo).
public final class RegrasIrpf {

    private static final BigDecimal CEM = new BigDecimal("100");
    private static final BigDecimal MESES = new BigDecimal("12");

    private RegrasIrpf() {
    }

    // uma faixa da tabela (limiteSuperior nulo = "acima de")
    public record Faixa(BigDecimal limiteInferior, BigDecimal limiteSuperior, BigDecimal aliquota,
            BigDecimal parcelaDeduzir) {
    }

    public record Resultado(BigDecimal rendaMensal, BigDecimal deducaoDependentes, BigDecimal outrasDeducoes,
            BigDecimal baseCalculo, Faixa faixa, BigDecimal impostoMensal, BigDecimal aliquotaEfetiva,
            BigDecimal impostoAnualEstimado) {
    }

    public static BigDecimal deducaoDependentes(int dependentes, BigDecimal valorPorDependente) {
        if (dependentes <= 0 || valorPorDependente == null)
            return dinheiro(BigDecimal.ZERO);
        return dinheiro(valorPorDependente.multiply(BigDecimal.valueOf(dependentes)));
    }

    public static BigDecimal baseCalculo(BigDecimal renda, BigDecimal deducaoDependentes, BigDecimal outras) {
        return dinheiro(renda).subtract(dinheiro(deducaoDependentes)).subtract(dinheiro(outras)).max(dinheiro(BigDecimal.ZERO));
    }

    // a faixa de maior limite inferior que a base alcanca (as faixas tem "buracos" de 1 centavo entre si)
    public static Faixa faixaDa(BigDecimal base, List<Faixa> faixas) {
        return faixas.stream()
                .filter(f -> f.limiteInferior().compareTo(base) <= 0)
                .max(Comparator.comparing(Faixa::limiteInferior))
                .orElse(faixas.stream().min(Comparator.comparing(Faixa::limiteInferior)).orElse(null));
    }

    public static BigDecimal imposto(BigDecimal base, Faixa faixa) {
        if (faixa == null)
            return dinheiro(BigDecimal.ZERO);
        BigDecimal imposto = base.multiply(faixa.aliquota()).divide(CEM, 10, RoundingMode.HALF_UP)
                .subtract(faixa.parcelaDeduzir());
        return dinheiro(imposto.max(BigDecimal.ZERO));
    }

    // imposto / renda x 100 (0 sem renda)
    public static BigDecimal aliquotaEfetiva(BigDecimal imposto, BigDecimal renda) {
        if (renda == null || renda.signum() == 0)
            return dinheiro(BigDecimal.ZERO);
        return imposto.multiply(CEM).divide(renda, 2, RoundingMode.HALF_UP);
    }

    public static Resultado calcular(BigDecimal renda, int dependentes, BigDecimal valorPorDependente,
            BigDecimal outrasDeducoes, List<Faixa> faixas) {
        BigDecimal deducao = deducaoDependentes(dependentes, valorPorDependente);
        BigDecimal outras = dinheiro(outrasDeducoes);
        BigDecimal base = baseCalculo(renda, deducao, outras);
        Faixa faixa = faixaDa(base, faixas);
        BigDecimal imposto = imposto(base, faixa);
        // estimativa simples: 12 meses iguais (sem 13o, ferias nem ajuste anual)
        return new Resultado(dinheiro(renda), deducao, outras, base, faixa, imposto, aliquotaEfetiva(imposto, renda),
                dinheiro(imposto.multiply(MESES)));
    }

    private static BigDecimal dinheiro(BigDecimal valor) {
        return (valor == null ? BigDecimal.ZERO : valor).setScale(2, RoundingMode.HALF_UP);
    }
}
