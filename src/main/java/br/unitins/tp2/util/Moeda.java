package br.unitins.tp2.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

// Valor em reais no formato brasileiro, para textos (notificacoes e e-mails): R$ 1.234,56
public final class Moeda {

    private static final DecimalFormatSymbols SIMBOLOS = DecimalFormatSymbols.getInstance(Locale.of("pt", "BR"));

    private Moeda() {
    }

    public static String formatar(BigDecimal valor) {
        if (valor == null)
            return "R$ 0,00";
        // DecimalFormat nao e thread-safe: um por chamada
        DecimalFormat formato = new DecimalFormat("#,##0.00", SIMBOLOS);
        return "R$ " + formato.format(valor.setScale(2, RoundingMode.HALF_UP));
    }
}
