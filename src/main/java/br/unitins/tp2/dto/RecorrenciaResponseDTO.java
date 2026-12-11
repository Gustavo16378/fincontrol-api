package br.unitins.tp2.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import br.unitins.tp2.model.EscopoTransacao;
import br.unitins.tp2.model.TipoTransacao;

public record RecorrenciaResponseDTO(
    Long id,
    String descricao,
    BigDecimal valor,
    TipoTransacao tipo,
    EscopoTransacao escopo,
    CategoriaResponseDTO categoria,
    Integer diaDoMes,
    LocalDate dataInicio,
    LocalDate dataFim,
    boolean ativa,
    // data da ultima transacao gerada (null = nenhuma)
    LocalDate ultimaGeracao,
    // proxima data a gerar (null = inativa ou terminada); no passado = lancamento pendente
    LocalDate proximaData
) {
}
