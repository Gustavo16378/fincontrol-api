package br.unitins.tp2.service;

import java.time.LocalDate;
import java.util.List;

import br.unitins.tp2.dto.CupomValidoResponseDTO;
import br.unitins.tp2.dto.TrocaPlanoDTO;
import br.unitins.tp2.dto.TrocaPlanoResponseDTO;
import br.unitins.tp2.exception.ValidationException;
import br.unitins.tp2.model.Assinatura;
import br.unitins.tp2.model.Cupom;
import br.unitins.tp2.model.OrigemMudancaAssinatura;
import br.unitins.tp2.model.Pagamento;
import br.unitins.tp2.model.Plano;
import br.unitins.tp2.repository.CupomRepository;
import br.unitins.tp2.repository.PagamentoRepository;
import br.unitins.tp2.repository.PlanoRepository;
import br.unitins.tp2.util.RegrasCupom;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class MinhaAssinaturaServiceImpl implements MinhaAssinaturaService {

    @Inject
    AssinaturaService assinaturaService;

    @Inject
    UsuarioLogadoService usuarioLogadoService;

    @Inject
    CupomRepository cupomRepository;

    @Inject
    PlanoRepository planoRepository;

    @Inject
    PagamentoRepository pagamentoRepository;

    @Override
    public Assinatura buscar() {
        return assinaturaService.buscarDoUsuario(usuarioLogadoService.idAtual());
    }

    @Override
    public CupomValidoResponseDTO validarCupom(String codigo, Long idPlano) {
        Cupom cupom = codigo == null || codigo.isBlank() ? null : cupomRepository.findByCodigoExato(codigo);
        Plano plano = idPlano == null ? null : planoRepository.findById(idPlano);
        if (idPlano != null && plano == null)
            throw ValidationException.of("idPlano", "Plano não encontrado.");

        Assinatura assinatura = buscar();
        String motivo = RegrasCupom.motivoParaCliente(cupom, plano, LocalDate.now(),
                cupom != null && cupom.getLimiteUsos() != null && cupomRepository.jaAderiu(cupom.getId(),
                        assinatura.getId()),
                () -> cupomRepository.countAdesoes(cupom.getId()));
        if (motivo != null)
            throw ValidationException.of("codigoCupom", motivo);

        return new CupomValidoResponseDTO(cupom.getId(), cupom.getCodigo(), cupom.getPercentualDesconto());
    }

    @Override
    public TrocaPlanoResponseDTO simularTroca(TrocaPlanoDTO troca) {
        return assinaturaService.simularTroca(usuarioLogadoService.idAtual(), troca);
    }

    @Override
    public TrocaPlanoResponseDTO trocarPlano(TrocaPlanoDTO troca) {
        return assinaturaService.trocarPlano(usuarioLogadoService.idAtual(), troca, OrigemMudancaAssinatura.USUARIO);
    }

    @Override
    public Assinatura desfazerTroca() {
        return assinaturaService.desfazerTroca(usuarioLogadoService.idAtual(), OrigemMudancaAssinatura.USUARIO);
    }

    @Override
    public TrocaPlanoResponseDTO cancelarPlanoPago() {
        return assinaturaService.cancelarPlanoPago(usuarioLogadoService.idAtual(), OrigemMudancaAssinatura.USUARIO);
    }

    // so os pagamentos da assinatura do proprio usuario (RN12)
    @Override
    public List<Pagamento> buscarPagamentos(int page, int pageSize) {
        return pagamentoRepository.findPaginaDoUsuario(usuarioLogadoService.idAtual()).page(page, pageSize).list();
    }

    @Override
    public long contarPagamentos() {
        return pagamentoRepository.findPaginaDoUsuario(usuarioLogadoService.idAtual()).count();
    }
}
