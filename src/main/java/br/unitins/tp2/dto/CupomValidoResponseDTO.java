package br.unitins.tp2.dto;

import java.math.BigDecimal;

// Cupom digitado pelo cliente no checkout, ja validado
public record CupomValidoResponseDTO(Long id, String codigo, BigDecimal percentualDesconto) {
}
