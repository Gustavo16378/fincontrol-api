package br.unitins.tp2.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.time.YearMonth;

import org.junit.jupiter.api.Test;

import br.unitins.tp2.exception.ValidationException;

class MesesTest {

    @Test
    void lePadraoAAAAMM() {
        assertEquals(YearMonth.of(2026, 12), Meses.ler("2026-12", "mes"));
        assertEquals(YearMonth.now(), Meses.ler(null, "mes"));
        assertEquals(YearMonth.now(), Meses.ler(" ", "mes"));
        assertEquals(LocalDate.of(2026, 2, 28), Meses.fim(YearMonth.of(2026, 2)));
    }

    @Test
    void formatoInvalidoVira400NoCampo() {
        ValidationException erro = assertThrows(ValidationException.class, () -> Meses.ler("12/2026", "de"));
        assertEquals("de", erro.getFieldErrors().get(0).field);
    }
}
