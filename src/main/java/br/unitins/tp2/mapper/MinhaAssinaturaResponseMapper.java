package br.unitins.tp2.mapper;

import br.unitins.tp2.dto.AssinaturaResponseDTO;
import br.unitins.tp2.dto.MinhaAssinaturaResponseDTO;
import br.unitins.tp2.dto.MinhaTrocaPlanoResponseDTO;
import br.unitins.tp2.dto.TrocaPlanoResponseDTO;
import br.unitins.tp2.model.Assinatura;

// Assinatura vista pelo proprio usuario: parte do DTO do admin e tira observacao e simulacao de recusa
public final class MinhaAssinaturaResponseMapper {

    private MinhaAssinaturaResponseMapper() {
    }

    public static MinhaAssinaturaResponseDTO toResponse(Assinatura assinatura) {
        return toResponse(AssinaturaResponseMapper.toResponse(assinatura));
    }

    public static MinhaAssinaturaResponseDTO toResponse(AssinaturaResponseDTO a) {
        if (a == null)
            return null;
        return new MinhaAssinaturaResponseDTO(a.id(), a.idUsuario(), a.nomeUsuario(), a.emailUsuario(), a.idPlano(),
                a.nomePlano(), a.periodicidade(), a.idCupom(), a.codigoCupom(), a.percentualDesconto(),
                a.formaPagamento(), a.status(), a.dataInicio(), a.valor(), a.dataInicioPeriodo(),
                a.dataProximaCobranca(), a.trocaAgendada(), a.tentativasRecusadas());
    }

    public static MinhaTrocaPlanoResponseDTO toResponse(TrocaPlanoResponseDTO t) {
        return new MinhaTrocaPlanoResponseDTO(t.efeito(), t.credito(), t.diasCobertos(), t.valorCobradoAgora(),
                t.dataProximaCobranca(), t.valorProximaCobranca(), toResponse(t.assinatura()));
    }
}
