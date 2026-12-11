package br.unitins.tp2.dto;

import java.time.LocalDateTime;

import br.unitins.tp2.model.TipoNotificacao;

public record NotificacaoResponseDTO(
    Long id,
    TipoNotificacao tipo,
    String titulo,
    String mensagem,
    // rota do front (ex.: /metas); pode ser nula
    String link,
    boolean lida,
    LocalDateTime dataCadastro
) {
}
