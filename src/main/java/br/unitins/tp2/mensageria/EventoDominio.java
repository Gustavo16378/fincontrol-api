package br.unitins.tp2.mensageria;

import java.time.OffsetDateTime;

import br.unitins.tp2.model.TipoNotificacao;

// Evento de dominio publicado no exchange fincontrol.eventos (JSON). tipo = nome do TipoNotificacao,
// que tambem da a routing key (META_ALERTA -> meta.alerta). link = rota do front.
public record EventoDominio(
    String tipo,
    Long idUsuario,
    String titulo,
    String mensagem,
    String link,
    OffsetDateTime ocorridoEm
) {

    public static EventoDominio de(TipoNotificacao tipo, Long idUsuario, String titulo, String mensagem,
            String link) {
        return new EventoDominio(tipo.name(), idUsuario, titulo, mensagem, link, OffsetDateTime.now());
    }

    // null se o tipo nao existe (mensagem de outra versao do app)
    public TipoNotificacao tipoNotificacao() {
        try {
            return tipo == null ? null : TipoNotificacao.valueOf(tipo);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public String routingKey() {
        TipoNotificacao t = tipoNotificacao();
        return t == null ? "desconhecido" : t.getRoutingKey();
    }
}
