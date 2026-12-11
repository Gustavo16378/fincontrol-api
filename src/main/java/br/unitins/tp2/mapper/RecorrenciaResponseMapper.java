package br.unitins.tp2.mapper;

import br.unitins.tp2.dto.RecorrenciaResponseDTO;
import br.unitins.tp2.model.Recorrencia;
import br.unitins.tp2.util.RegrasRecorrencia;

public final class RecorrenciaResponseMapper {

    private RecorrenciaResponseMapper() {
    }

    public static RecorrenciaResponseDTO toResponse(Recorrencia r) {
        boolean ativa = Boolean.TRUE.equals(r.getAtiva());
        return new RecorrenciaResponseDTO(
                r.getId(),
                r.getDescricao(),
                r.getValor(),
                r.getTipo(),
                r.getEscopo(),
                CategoriaResponseMapper.toResponse(r.getCategoria()),
                r.getDiaDoMes(),
                r.getDataInicio(),
                r.getDataFim(),
                ativa,
                r.getUltimaGeracao(),
                RegrasRecorrencia.proximaData(r.getDiaDoMes(), r.getDataInicio(), r.getDataFim(), r.getUltimaGeracao(),
                        ativa));
    }
}
