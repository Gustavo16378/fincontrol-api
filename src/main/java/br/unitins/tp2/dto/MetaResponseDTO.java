package br.unitins.tp2.dto;

import java.math.BigDecimal;

import br.unitins.tp2.model.SituacaoMeta;

// Meta do mes com o gasto calculado das despesas da categoria (RN02)
public record MetaResponseDTO(
    Long id,
    // AAAA-MM
    String mes,
    BigDecimal valorLimite,
    BigDecimal gasto,
    // gasto / limite * 100 (pode passar de 100)
    BigDecimal percentual,
    SituacaoMeta situacao,
    CategoriaResponseDTO categoria
) {
}
