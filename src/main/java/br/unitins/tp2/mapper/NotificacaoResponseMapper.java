package br.unitins.tp2.mapper;

import br.unitins.tp2.dto.NotificacaoResponseDTO;
import br.unitins.tp2.model.Notificacao;

public final class NotificacaoResponseMapper {

    private NotificacaoResponseMapper() {
    }

    public static NotificacaoResponseDTO toResponse(Notificacao notificacao) {
        return new NotificacaoResponseDTO(
                notificacao.getId(),
                notificacao.getTipo(),
                notificacao.getTitulo(),
                notificacao.getMensagem(),
                notificacao.getLink(),
                Boolean.TRUE.equals(notificacao.getLida()),
                notificacao.getDataCadastro());
    }
}
