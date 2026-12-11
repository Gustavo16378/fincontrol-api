package br.unitins.tp2.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.junit.jupiter.api.Test;

class RegrasRecorrenciaTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 12);

    private static LocalDate d(String data) {
        return LocalDate.parse(data);
    }

    @Test
    void diaQueNaoExisteNoMesViraOUltimoDia() {
        assertEquals(d("2026-02-28"), RegrasRecorrencia.dataNoMes(31, YearMonth.of(2026, 2)));
        assertEquals(d("2028-02-29"), RegrasRecorrencia.dataNoMes(30, YearMonth.of(2028, 2)));
        assertEquals(d("2026-04-30"), RegrasRecorrencia.dataNoMes(31, YearMonth.of(2026, 4)));
        assertEquals(d("2026-12-15"), RegrasRecorrencia.dataNoMes(15, YearMonth.of(2026, 12)));
    }

    @Test
    void geraCadaMesDesdeOInicioAteHoje() {
        assertEquals(List.of(d("2026-10-05"), d("2026-11-05"), d("2026-12-05")),
                RegrasRecorrencia.datasPendentes(5, d("2026-10-01"), null, null, HOJE));
        // o dia 15 de dezembro ainda nao chegou
        assertEquals(List.of(d("2026-10-15"), d("2026-11-15")),
                RegrasRecorrencia.datasPendentes(15, d("2026-10-01"), null, null, HOJE));
    }

    @Test
    void comecaNoMesSeguinteAUltimaGeracao() {
        assertEquals(List.of(d("2026-12-15")),
                RegrasRecorrencia.datasPendentes(15, d("2026-07-01"), null, d("2026-11-15"), d("2026-12-20")));
        // idempotente: rodar de novo no mesmo dia nao gera nada
        assertTrue(RegrasRecorrencia.datasPendentes(5, d("2026-07-01"), null, d("2026-12-05"), HOJE).isEmpty());
    }

    @Test
    void respeitaInicioEFim() {
        // comecou depois do dia 5 de outubro: outubro nao entra
        assertEquals(List.of(d("2026-11-05"), d("2026-12-05")),
                RegrasRecorrencia.datasPendentes(5, d("2026-10-20"), null, null, HOJE));
        // terminou em 10/11
        assertEquals(List.of(d("2026-10-05"), d("2026-11-05")),
                RegrasRecorrencia.datasPendentes(5, d("2026-10-01"), d("2026-11-10"), null, HOJE));
        // comeca no futuro
        assertTrue(RegrasRecorrencia.datasPendentes(5, d("2027-01-01"), null, null, HOJE).isEmpty());
    }

    @Test
    void proximaData() {
        assertEquals(d("2026-12-15"), RegrasRecorrencia.proximaData(15, d("2026-07-01"), null, d("2026-11-15"), true));
        assertEquals(d("2027-01-05"), RegrasRecorrencia.proximaData(5, d("2026-07-01"), null, d("2026-12-05"), true));
        // inicio depois do dia no primeiro mes: vai para o mes seguinte
        assertEquals(d("2026-11-05"), RegrasRecorrencia.proximaData(5, d("2026-10-20"), null, null, true));
        assertNull(RegrasRecorrencia.proximaData(5, d("2026-07-01"), d("2026-12-31"), d("2026-12-05"), true));
        assertNull(RegrasRecorrencia.proximaData(5, d("2026-07-01"), null, null, false));
    }
}
