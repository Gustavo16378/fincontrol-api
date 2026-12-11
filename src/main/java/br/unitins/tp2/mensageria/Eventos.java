package br.unitins.tp2.mensageria;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import br.unitins.tp2.model.TipoNotificacao;
import br.unitins.tp2.model.TipoTransacao;
import br.unitins.tp2.util.Moeda;

// Textos dos eventos de dominio (titulo, mensagem e rota do front), num lugar so e sem Quarkus.
// Os services montam o evento aqui e o disparam com Event<EventoDominio>.fire(...).
public final class Eventos {

    private static final DateTimeFormatter DATA_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public static final String ROTA_INICIO = "/inicio";
    public static final String ROTA_TRANSACOES = "/transacoes";
    public static final String ROTA_METAS = "/metas";
    public static final String ROTA_ASSINATURA = "/minha-assinatura";

    private Eventos() {
    }

    public static EventoDominio boasVindas(Long idUsuario, String nome) {
        return EventoDominio.de(TipoNotificacao.BOAS_VINDAS, idUsuario, "Boas-vindas ao FinControl",
                "Olá, " + primeiroNome(nome) + "! Sua conta está pronta: lance suas receitas e despesas, "
                        + "defina metas por categoria e acompanhe tudo no painel.",
                ROTA_INICIO);
    }

    public static EventoDominio transacaoCriada(Long idUsuario, TipoTransacao tipo, BigDecimal valor,
            String categoria) {
        return EventoDominio.de(TipoNotificacao.TRANSACAO_CRIADA, idUsuario, "Transação lançada",
                tipo.getNome() + " de " + Moeda.formatar(valor) + " lançada em " + categoria + ".",
                ROTA_TRANSACOES);
    }

    public static EventoDominio metaAlerta(Long idUsuario, String categoria, BigDecimal gasto, BigDecimal limite,
            BigDecimal percentual) {
        return EventoDominio.de(TipoNotificacao.META_ALERTA, idUsuario, "Meta de " + categoria + " em alerta",
                "Você já usou " + percentual.stripTrailingZeros().toPlainString().replace('.', ',') + "% da meta de "
                        + categoria + " (" + Moeda.formatar(gasto) + " de " + Moeda.formatar(limite) + ").",
                ROTA_METAS);
    }

    public static EventoDominio metaEstourada(Long idUsuario, String categoria, BigDecimal gasto,
            BigDecimal limite) {
        return EventoDominio.de(TipoNotificacao.META_ESTOURADA, idUsuario, "Meta de " + categoria + " estourada",
                "Os gastos em " + categoria + " chegaram a " + Moeda.formatar(gasto) + " e passaram do limite de "
                        + Moeda.formatar(limite) + " deste mês.",
                ROTA_METAS);
    }

    public static EventoDominio pagamentoAprovado(Long idUsuario, String plano, BigDecimal valor) {
        return EventoDominio.de(TipoNotificacao.PAGAMENTO_APROVADO, idUsuario, "Pagamento aprovado",
                "O pagamento de " + Moeda.formatar(valor) + " do plano " + plano + " foi aprovado.",
                ROTA_ASSINATURA);
    }

    public static EventoDominio pagamentoRecusado(Long idUsuario, String plano, BigDecimal valor, int tentativa,
            int maxTentativas) {
        String consequencia = tentativa >= maxTentativas ? "A assinatura voltou ao plano Gratuito."
                : "O plano continua e a cobrança será tentada de novo.";
        return EventoDominio.de(TipoNotificacao.PAGAMENTO_RECUSADO, idUsuario, "Pagamento recusado",
                "O pagamento de " + Moeda.formatar(valor) + " do plano " + plano + " foi recusado (tentativa "
                        + tentativa + " de " + maxTentativas + "). " + consequencia,
                ROTA_ASSINATURA);
    }

    public static EventoDominio pagamentoEstornado(Long idUsuario, String plano, BigDecimal valor, String motivo) {
        return EventoDominio.de(TipoNotificacao.PAGAMENTO_ESTORNADO, idUsuario, "Pagamento estornado",
                "O pagamento de " + Moeda.formatar(valor) + " do plano " + plano + " foi estornado. Motivo: "
                        + motivo,
                ROTA_ASSINATURA);
    }

    // troca imediata: o plano novo ja vale
    public static EventoDominio planoTrocado(Long idUsuario, String plano, LocalDate proximaCobranca) {
        return assinaturaAlterada(idUsuario, "Seu plano agora é o " + plano + "."
                + (proximaCobranca == null ? "" : " Próxima cobrança em " + proximaCobranca.format(DATA_BR) + "."));
    }

    // plano mais barato ou cancelamento: vale na proxima cobranca
    public static EventoDominio trocaAgendada(Long idUsuario, String plano, LocalDate data, boolean cancelamento) {
        String quando = data == null ? "na próxima cobrança" : "em " + data.format(DATA_BR);
        return assinaturaAlterada(idUsuario, cancelamento
                ? "Cancelamento agendado: você volta ao plano " + plano + " " + quando
                        + ". Até lá, os recursos atuais continuam liberados."
                : "Troca agendada para o plano " + plano + " " + quando
                        + ". Até lá, os recursos atuais continuam liberados.");
    }

    public static EventoDominio trocaDesfeita(Long idUsuario, String plano) {
        return assinaturaAlterada(idUsuario, "A troca agendada foi desfeita: você continua no plano " + plano + ".");
    }

    // troca agendada aplicada pela cobranca
    public static EventoDominio trocaAplicada(Long idUsuario, String plano) {
        return assinaturaAlterada(idUsuario, "A troca agendada passou a valer: seu plano agora é o " + plano + ".");
    }

    public static EventoDominio voltaAoGratuito(Long idUsuario, String motivo) {
        return assinaturaAlterada(idUsuario, "Sua assinatura voltou ao plano Gratuito. " + motivo);
    }

    public static EventoDominio recorrenciasGeradas(Long idUsuario, int quantidade) {
        return EventoDominio.de(TipoNotificacao.RECORRENCIA_GERADA, idUsuario, "Lançamentos recorrentes gerados",
                quantidade == 1 ? "1 lançamento recorrente foi gerado nas suas transações."
                        : quantidade + " lançamentos recorrentes foram gerados nas suas transações.",
                ROTA_TRANSACOES);
    }

    private static EventoDominio assinaturaAlterada(Long idUsuario, String mensagem) {
        return EventoDominio.de(TipoNotificacao.ASSINATURA_ALTERADA, idUsuario, "Assinatura alterada", mensagem,
                ROTA_ASSINATURA);
    }

    private static String primeiroNome(String nome) {
        if (nome == null || nome.isBlank())
            return "";
        return nome.trim().split("\\s+")[0];
    }
}
