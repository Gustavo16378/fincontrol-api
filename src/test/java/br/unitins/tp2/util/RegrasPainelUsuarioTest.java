package br.unitins.tp2.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.junit.jupiter.api.Test;

class RegrasPainelUsuarioTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 12);
    private static final YearMonth DEZEMBRO = YearMonth.of(2026, 12);

    private static BigDecimal v(String valor) {
        return new BigDecimal(valor);
    }

    @Test
    void saldoEReceitasMenosDespesas() {
        assertEquals(v("3379.60"), RegrasPainelUsuario.saldo(v("6500"), v("3120.40")));
        assertEquals(v("-10.00"), RegrasPainelUsuario.saldo(null, v("10")));
    }

    @Test
    void variacaoSobreOMesAnterior() {
        assertEquals(v("4.71"), RegrasPainelUsuario.variacaoPercentual(v("3120.40"), v("2980.10")));
        assertEquals(v("-50.00"), RegrasPainelUsuario.variacaoPercentual(v("50"), v("100")));
        assertNull(RegrasPainelUsuario.variacaoPercentual(v("50"), BigDecimal.ZERO));
        assertNull(RegrasPainelUsuario.variacaoPercentual(v("50"), null));
    }

    @Test
    void participacaoNoTotal() {
        assertEquals(v("26.29"), RegrasPainelUsuario.percentualDoTotal(v("820.50"), v("3120.40")));
        assertEquals(v("0.00"), RegrasPainelUsuario.percentualDoTotal(v("10"), BigDecimal.ZERO));
    }

    @Test
    void projecaoNoMesAtualPeloRitmoDeGastos() {
        // 1.200 em 12 dias -> 100/dia x 31 dias
        assertEquals(v("3100.00"), RegrasPainelUsuario.projecaoDespesas(v("1200"), v("1200"), DEZEMBRO, HOJE));
        // nunca abaixo do que ja foi lancado no mes (ex.: despesa futura ja cadastrada)
        assertEquals(v("5000.00"), RegrasPainelUsuario.projecaoDespesas(v("1200"), v("5000"), DEZEMBRO, HOJE));
    }

    @Test
    void projecaoDeMesPassadoEFuturo() {
        assertEquals(v("2980.10"),
                RegrasPainelUsuario.projecaoDespesas(v("0"), v("2980.10"), YearMonth.of(2026, 11), HOJE));
        assertEquals(v("0.00"), RegrasPainelUsuario.projecaoDespesas(v("0"), v("100"), YearMonth.of(2027, 1), HOJE));
    }

    @Test
    void diasRestantes() {
        assertEquals(19, RegrasPainelUsuario.diasRestantes(DEZEMBRO, HOJE));
        assertEquals(0, RegrasPainelUsuario.diasRestantes(YearMonth.of(2026, 11), HOJE));
        assertEquals(28, RegrasPainelUsuario.diasRestantes(YearMonth.of(2027, 2), HOJE));
    }

    @Test
    void evolucaoDeSeisMesesTerminandoNoMesPedido() {
        List<YearMonth> meses = RegrasPainelUsuario.mesesAte(YearMonth.of(2026, 2), 6);
        assertEquals(6, meses.size());
        assertEquals(YearMonth.of(2025, 9), meses.get(0));
        assertEquals(YearMonth.of(2026, 2), meses.get(5));
    }
}
