package br.unitins.tp2.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

// Tabela de 05/2025 do seed (limites com "buracos" de 1 centavo entre as faixas)
class RegrasIrpfTest {

    private static final List<RegrasIrpf.Faixa> TABELA = List.of(
            faixa("0.00", "2428.80", "0.00", "0.00"),
            faixa("2428.81", "2826.65", "7.50", "182.16"),
            faixa("2826.66", "3751.05", "15.00", "394.16"),
            faixa("3751.06", "4664.68", "22.50", "675.49"),
            faixa("4664.69", null, "27.50", "908.73"));

    private static BigDecimal v(String valor) {
        return new BigDecimal(valor);
    }

    private static RegrasIrpf.Faixa faixa(String inf, String sup, String aliquota, String parcela) {
        return new RegrasIrpf.Faixa(v(inf), sup == null ? null : v(sup), v(aliquota), v(parcela));
    }

    @Test
    void rendaAltaComUmDependente() {
        RegrasIrpf.Resultado r = RegrasIrpf.calcular(v("6500.00"), 1, v("189.59"), BigDecimal.ZERO, TABELA);
        assertEquals(v("189.59"), r.deducaoDependentes());
        assertEquals(v("6310.41"), r.baseCalculo());
        assertEquals(v("27.50"), r.faixa().aliquota());
        // 6310,41 x 27,5% - 908,73 = 826,63
        assertEquals(v("826.63"), r.impostoMensal());
        assertEquals(v("12.72"), r.aliquotaEfetiva());
        assertEquals(v("9919.56"), r.impostoAnualEstimado());
    }

    @Test
    void isentoEBaseNuncaNegativa() {
        RegrasIrpf.Resultado r = RegrasIrpf.calcular(v("2000.00"), 0, null, null, TABELA);
        assertEquals(v("0.00"), r.impostoMensal());
        assertEquals(v("0.00"), r.faixa().aliquota());
        assertEquals(v("0.00"), RegrasIrpf.calcular(v("100"), 3, v("189.59"), v("50"), TABELA).baseCalculo());
    }

    @Test
    void faixaPeloLimiteInferiorSemCairNoBuraco() {
        assertEquals(v("0.00"), RegrasIrpf.faixaDa(v("2428.80"), TABELA).aliquota());
        // 2.428,805 cairia no "buraco" entre as faixas: fica na anterior
        assertEquals(v("0.00"), RegrasIrpf.faixaDa(v("2428.805"), TABELA).aliquota());
        assertEquals(v("7.50"), RegrasIrpf.faixaDa(v("2428.81"), TABELA).aliquota());
        assertEquals(v("15.00"), RegrasIrpf.faixaDa(v("3000"), TABELA).aliquota());
    }

    @Test
    void outrasDeducoesReduzemABase() {
        RegrasIrpf.Resultado r = RegrasIrpf.calcular(v("3000.00"), 0, null, v("200.00"), TABELA);
        assertEquals(v("2800.00"), r.baseCalculo());
        // 2.800 x 7,5% - 182,16 = 27,84
        assertEquals(v("27.84"), r.impostoMensal());
        assertEquals(v("0.93"), r.aliquotaEfetiva());
    }
}
