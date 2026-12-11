package br.unitins.tp2.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

public record MetaRequestDTO(
    @NotNull(message = "Selecione a categoria.")
    Long idCategoria,

    @NotBlank(message = "Informe o mês.")
    @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])", message = "Informe o mês no formato AAAA-MM (ex.: 2026-12).")
    String mes,

    @NotNull(message = "Informe o valor limite.")
    @Positive(message = "O valor limite deve ser maior que zero.")
    BigDecimal valorLimite
) {
}
