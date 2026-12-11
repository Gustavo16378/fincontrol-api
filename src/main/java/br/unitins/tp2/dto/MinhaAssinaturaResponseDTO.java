package br.unitins.tp2.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import br.unitins.tp2.model.FormaPagamento;
import br.unitins.tp2.model.Periodicidade;
import br.unitins.tp2.model.StatusAssinatura;

// A assinatura vista pelo proprio usuario: igual a AssinaturaResponseDTO, sem a observacao interna do
// admin e sem a simulacao de recusa (ferramenta da area administrativa)
public record MinhaAssinaturaResponseDTO(
    Long id,
    Long idUsuario,
    String nomeUsuario,
    String emailUsuario,
    Long idPlano,
    String nomePlano,
    Periodicidade periodicidade,
    Long idCupom,
    String codigoCupom,
    BigDecimal percentualDesconto,
    FormaPagamento formaPagamento,
    StatusAssinatura status,
    LocalDate dataInicio,
    BigDecimal valor,
    LocalDate dataInicioPeriodo,
    LocalDate dataProximaCobranca,
    AssinaturaResponseDTO.TrocaAgendada trocaAgendada,
    int tentativasRecusadas
) {
}
