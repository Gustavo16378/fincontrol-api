package br.unitins.tp2.service;

import java.util.List;

import br.unitins.tp2.dto.CupomValidoResponseDTO;
import br.unitins.tp2.dto.TrocaPlanoDTO;
import br.unitins.tp2.dto.TrocaPlanoResponseDTO;
import br.unitins.tp2.model.Assinatura;
import br.unitins.tp2.model.Pagamento;

// A assinatura do usuario logado (checkout do cliente). Reusa o AssinaturaService: as regras da troca
// (RN16) sao as mesmas do admin, com origem USUARIO no historico.
public interface MinhaAssinaturaService {

    Assinatura buscar();
    // 400 no campo codigoCupom se o cupom nao vale (para o plano, quando informado)
    CupomValidoResponseDTO validarCupom(String codigo, Long idPlano);
    TrocaPlanoResponseDTO simularTroca(TrocaPlanoDTO troca);
    TrocaPlanoResponseDTO trocarPlano(TrocaPlanoDTO troca);
    Assinatura desfazerTroca();
    TrocaPlanoResponseDTO cancelarPlanoPago();
    List<Pagamento> buscarPagamentos(int page, int pageSize);
    long contarPagamentos();
}
