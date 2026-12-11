package br.unitins.tp2.mapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;

import br.unitins.tp2.dto.MetaResponseDTO;
import br.unitins.tp2.model.Meta;
import br.unitins.tp2.util.RegrasMeta;

public final class MetaResponseMapper {

    private MetaResponseMapper() {
    }

    // gasto = soma das despesas da categoria no mes da meta
    public static MetaResponseDTO toResponse(Meta meta, BigDecimal gasto) {
        BigDecimal total = (gasto == null ? BigDecimal.ZERO : gasto).setScale(2, RoundingMode.HALF_UP);
        BigDecimal percentual = RegrasMeta.percentual(total, meta.getValorLimite());
        return new MetaResponseDTO(
                meta.getId(),
                YearMonth.from(meta.getMesReferencia()).toString(),
                meta.getValorLimite(),
                total,
                percentual,
                RegrasMeta.situacao(total, meta.getValorLimite()),
                CategoriaResponseMapper.toResponse(meta.getCategoria()));
    }
}
