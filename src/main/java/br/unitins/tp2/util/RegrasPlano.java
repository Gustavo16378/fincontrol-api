package br.unitins.tp2.util;

import java.util.List;

import br.unitins.tp2.exception.Problem;
import br.unitins.tp2.exception.ValidationException;
import br.unitins.tp2.model.Assinatura;
import br.unitins.tp2.model.Plano;
import br.unitins.tp2.model.StatusAssinatura;

// RN17: limites e modulos do plano valendo para o usuario. Vale o plano da assinatura ATIVA ou
// PENDENTE (o vigente; uma troca agendada so vale na proxima cobranca). Sem assinatura valida,
// valem os limites do Gratuito.
public final class RegrasPlano {

    // campo do Problem para erro de limite do plano (o front mostra a mensagem com "Ver planos")
    public static final String CAMPO = "plano";

    public static final String SEM_RECORRENCIAS = "Recorrências não estão incluídas no seu plano.";
    public static final String SEM_FISCAL = "O simulador de IRPF não está incluído no seu plano.";

    private RegrasPlano() {
    }

    public static Plano vigente(Assinatura assinatura, Plano gratuito) {
        if (assinatura == null)
            return gratuito;
        if (assinatura.getStatus() == StatusAssinatura.ATIVA || assinatura.getStatus() == StatusAssinatura.PENDENTE)
            return assinatura.getPlano();
        return gratuito;
    }

    // null = pode lancar mais novas transacoes no mes
    public static String motivoLimiteTransacoes(int limite, long noMes, int novas) {
        if (noMes + novas <= limite)
            return null;
        return "Seu plano permite até " + limite + (limite == 1 ? " transação" : " transações")
                + " por mês. Troque de plano para lançar mais.";
    }

    // null = pode criar mais novas metas no mes
    public static String motivoLimiteMetas(int limite, long noMes, int novas) {
        if (noMes + novas <= limite)
            return null;
        return "Seu plano permite até " + limite + (limite == 1 ? " meta" : " metas")
                + " por mês. Troque de plano para criar mais.";
    }

    // 400 no campo "plano", com a mensagem tambem no detail
    public static ValidationException erroDeLimite(String motivo) {
        return new ValidationException(motivo, List.of(new Problem.FieldError(CAMPO, motivo)));
    }
}
