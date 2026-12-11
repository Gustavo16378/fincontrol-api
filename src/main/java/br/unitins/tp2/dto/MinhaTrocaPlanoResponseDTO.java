package br.unitins.tp2.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import br.unitins.tp2.model.EfeitoTroca;

// TrocaPlanoResponseDTO para o proprio usuario: mesmos campos, com a assinatura sem os dados internos do admin
public record MinhaTrocaPlanoResponseDTO(
    EfeitoTroca efeito,
    BigDecimal credito,
    long diasCobertos,
    BigDecimal valorCobradoAgora,
    LocalDate dataProximaCobranca,
    BigDecimal valorProximaCobranca,
    MinhaAssinaturaResponseDTO assinatura
) {
}
