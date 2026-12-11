package br.unitins.tp2.service;

import java.time.LocalDate;
import java.time.YearMonth;

import br.unitins.tp2.dto.RecursosPlanoResponseDTO;
import br.unitins.tp2.exception.RecursoNaoLiberadoException;
import br.unitins.tp2.exception.ValidationException;
import br.unitins.tp2.model.Plano;
import br.unitins.tp2.model.Usuario;
import br.unitins.tp2.repository.AssinaturaRepository;
import br.unitins.tp2.repository.MetaRepository;
import br.unitins.tp2.repository.PlanoRepository;
import br.unitins.tp2.repository.TransacaoRepository;
import br.unitins.tp2.util.Meses;
import br.unitins.tp2.util.RegrasPlano;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class RecursosPlanoServiceImpl implements RecursosPlanoService {

    @Inject
    AssinaturaRepository assinaturaRepository;

    @Inject
    PlanoRepository planoRepository;

    @Inject
    TransacaoRepository transacaoRepository;

    @Inject
    MetaRepository metaRepository;

    @Inject
    UsuarioLogadoService usuarioLogadoService;

    @Override
    public Plano planoVigente(Usuario usuario) {
        Plano plano = RegrasPlano.vigente(assinaturaRepository.findByUsuario(usuario.getId()), null);
        if (plano != null)
            return plano;
        Plano gratuito = planoRepository.findByNomeExato(Plano.NOME_GRATUITO);
        if (gratuito == null)
            throw ValidationException.of("idPlano", "Plano \"" + Plano.NOME_GRATUITO + "\" não encontrado.");
        return gratuito;
    }

    @Override
    public RecursosPlanoResponseDTO recursosDoUsuarioLogado() {
        Usuario usuario = usuarioLogadoService.atual();
        Plano plano = planoVigente(usuario);
        YearMonth mes = YearMonth.now();
        return new RecursosPlanoResponseDTO(
                plano.getNome(),
                plano.getLimiteTransacoes(),
                transacaoRepository.countByUsuarioEntre(usuario.getId(), Meses.inicio(mes), Meses.fim(mes)),
                plano.getLimiteMetas(),
                metaRepository.countByUsuarioAndMes(usuario.getId(), Meses.inicio(mes)),
                Boolean.TRUE.equals(plano.getLiberaRecorrencias()),
                Boolean.TRUE.equals(plano.getLiberaFiscal()),
                Boolean.TRUE.equals(plano.getLiberaExportacao()));
    }

    @Override
    public void validarNovaTransacao(Usuario usuario, LocalDate data) {
        if (data == null)
            return;
        YearMonth mes = YearMonth.from(data);
        long noMes = transacaoRepository.countByUsuarioEntre(usuario.getId(), Meses.inicio(mes), Meses.fim(mes));
        String motivo = RegrasPlano.motivoLimiteTransacoes(planoVigente(usuario).getLimiteTransacoes(), noMes, 1);
        if (motivo != null)
            throw RegrasPlano.erroDeLimite(motivo);
    }

    @Override
    public void validarNovasMetas(Usuario usuario, LocalDate mesReferencia, int novas) {
        if (novas <= 0)
            return;
        long noMes = metaRepository.countByUsuarioAndMes(usuario.getId(), mesReferencia);
        String motivo = RegrasPlano.motivoLimiteMetas(planoVigente(usuario).getLimiteMetas(), noMes, novas);
        if (motivo != null)
            throw RegrasPlano.erroDeLimite(motivo);
    }

    @Override
    public void exigirRecorrencias(Usuario usuario) {
        if (!Boolean.TRUE.equals(planoVigente(usuario).getLiberaRecorrencias()))
            throw new RecursoNaoLiberadoException(RegrasPlano.SEM_RECORRENCIAS);
    }

    @Override
    public void exigirFiscal(Usuario usuario) {
        if (!Boolean.TRUE.equals(planoVigente(usuario).getLiberaFiscal()))
            throw new RecursoNaoLiberadoException(RegrasPlano.SEM_FISCAL);
    }
}
