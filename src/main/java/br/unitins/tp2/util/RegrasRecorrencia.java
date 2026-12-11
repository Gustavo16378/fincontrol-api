package br.unitins.tp2.util;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

// Geracao dos lancamentos de uma recorrencia, sem banco. Uma transacao por mes, no dia
// min(diaDoMes, ultimo dia do mes), so se a data ja chegou e esta dentro de [dataInicio, dataFim].
// Idempotente: comeca no mes seguinte ao da ultima gerada (ultimaGeracao), entao rodar de novo no
// mesmo dia nao repete nada.
public final class RegrasRecorrencia {

    private RegrasRecorrencia() {
    }

    // dia da recorrencia no mes (31 em fevereiro vira 28/29)
    public static LocalDate dataNoMes(int diaDoMes, YearMonth mes) {
        return mes.atDay(Math.min(diaDoMes, mes.lengthOfMonth()));
    }

    // datas ainda nao geradas, ate hoje (inclusive), em ordem
    public static List<LocalDate> datasPendentes(int diaDoMes, LocalDate dataInicio, LocalDate dataFim,
            LocalDate ultimaGeracao, LocalDate hoje) {
        List<LocalDate> datas = new ArrayList<>();
        YearMonth ultimo = YearMonth.from(hoje);
        for (YearMonth mes = primeiroMes(dataInicio, ultimaGeracao); !mes.isAfter(ultimo); mes = mes.plusMonths(1)) {
            LocalDate data = dataNoMes(diaDoMes, mes);
            if (data.isAfter(hoje) || (dataFim != null && data.isAfter(dataFim)))
                break;
            if (!data.isBefore(dataInicio))
                datas.add(data);
        }
        return datas;
    }

    // proxima data que a geracao vai criar; null se a recorrencia ja terminou ou esta inativa
    public static LocalDate proximaData(int diaDoMes, LocalDate dataInicio, LocalDate dataFim,
            LocalDate ultimaGeracao, boolean ativa) {
        if (!ativa)
            return null;
        YearMonth mes = primeiroMes(dataInicio, ultimaGeracao);
        LocalDate data = dataNoMes(diaDoMes, mes);
        if (data.isBefore(dataInicio))
            data = dataNoMes(diaDoMes, mes.plusMonths(1));
        if (dataFim != null && data.isAfter(dataFim))
            return null;
        return data;
    }

    private static YearMonth primeiroMes(LocalDate dataInicio, LocalDate ultimaGeracao) {
        return ultimaGeracao == null ? YearMonth.from(dataInicio) : YearMonth.from(ultimaGeracao).plusMonths(1);
    }
}
