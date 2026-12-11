package br.unitins.tp2.service;

import br.unitins.tp2.dto.ObservacaoAssinaturaDTO;
import br.unitins.tp2.dto.SimulacaoRecusaDTO;
import br.unitins.tp2.dto.TrocaPlanoDTO;
import br.unitins.tp2.dto.TrocaPlanoResponseDTO;
import br.unitins.tp2.model.Assinatura;
import br.unitins.tp2.model.OrigemMudancaAssinatura;
import br.unitins.tp2.model.Usuario;
import jakarta.validation.Valid;

public interface AssinaturaService {

    // RN13: assinatura inicial de toda conta nova, no plano Gratuito
    Assinatura criarGratuita(Usuario usuario);
    Assinatura buscarDoUsuario(long idUsuario);

    // RN16: troca no estilo da Netflix (mais caro vale na hora, mais barato na proxima cobranca).
    // origem = quem pediu (ADMIN na area administrativa, USUARIO na area do cliente): vai para o historico.
    TrocaPlanoResponseDTO simularTroca(long idUsuario, @Valid TrocaPlanoDTO troca);
    TrocaPlanoResponseDTO trocarPlano(long idUsuario, @Valid TrocaPlanoDTO troca, OrigemMudancaAssinatura origem);
    // agenda a volta ao Gratuito na proxima cobranca (com cobranca recusada pendente, volta na hora)
    TrocaPlanoResponseDTO cancelarPlanoPago(long idUsuario, OrigemMudancaAssinatura origem);
    Assinatura desfazerTroca(long idUsuario, OrigemMudancaAssinatura origem);
    Assinatura salvarObservacao(long idUsuario, @Valid ObservacaoAssinaturaDTO observacao);
    // liga/desliga a recusa simulada das proximas cobrancas (sem gateway real, RN15)
    Assinatura definirSimulacaoRecusa(long idUsuario, @Valid SimulacaoRecusaDTO simulacao);
}
