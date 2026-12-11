package br.unitins.tp2.util;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

import br.unitins.tp2.exception.ValidationException;

// Mes de referencia no formato da API ("2026-12"), usado nas metas, no painel e no simulador.
public final class Meses {

    private Meses() {
    }

    // vazio = mes atual; formato invalido = 400 no campo informado
    public static YearMonth ler(String texto, String campo) {
        if (texto == null || texto.isBlank())
            return YearMonth.now();
        try {
            return YearMonth.parse(texto.trim());
        } catch (DateTimeParseException e) {
            throw ValidationException.of(campo, "Informe o mês no formato AAAA-MM (ex.: 2026-12).");
        }
    }

    public static LocalDate inicio(YearMonth mes) {
        return mes.atDay(1);
    }

    public static LocalDate fim(YearMonth mes) {
        return mes.atEndOfMonth();
    }
}
