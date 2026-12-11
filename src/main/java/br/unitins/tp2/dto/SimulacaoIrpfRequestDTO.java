package br.unitins.tp2.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;

// Simulador de IRPF (RN10). Com usarReceitasDoMes = true a renda e a soma das receitas do mes.
public record SimulacaoIrpfRequestDTO(
    @PositiveOrZero(message = "A renda mensal não pode ser negativa.")
    BigDecimal rendaMensal,

    @Min(value = 0, message = "O número de dependentes não pode ser negativo.")
    @Max(value = 30, message = "Informe no máximo 30 dependentes.")
    Integer dependentes,

    @PositiveOrZero(message = "As outras deduções não podem ser negativas.")
    BigDecimal outrasDeducoes,

    Boolean usarReceitasDoMes,

    // AAAA-MM (padrao: mes atual); usado com usarReceitasDoMes
    @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])", message = "Informe o mês no formato AAAA-MM (ex.: 2026-12).")
    String mes
) {
}
