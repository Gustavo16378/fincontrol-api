package br.unitins.tp2.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.hibernate.validator.constraints.Length;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record RecorrenciaRequestDTO(
    @NotBlank(message = "Informe a descrição.")
    @Length(min = 2, max = 120, message = "A descrição deve ter entre 2 e 120 caracteres.")
    String descricao,

    @NotNull(message = "Informe o valor.")
    @Positive(message = "O valor deve ser maior que zero.")
    BigDecimal valor,

    @NotNull(message = "Selecione o tipo.")
    Long idTipo,

    @NotNull(message = "Selecione o escopo.")
    Long idEscopo,

    @NotNull(message = "Selecione a categoria.")
    Long idCategoria,

    @NotNull(message = "Informe o dia do mês.")
    @Min(value = 1, message = "O dia do mês deve estar entre 1 e 31.")
    @Max(value = 31, message = "O dia do mês deve estar entre 1 e 31.")
    Integer diaDoMes,

    @NotNull(message = "Informe a data de início.")
    LocalDate dataInicio,

    // opcional: sem fim
    LocalDate dataFim,

    // vazio = ativa
    Boolean ativa
) {
}
