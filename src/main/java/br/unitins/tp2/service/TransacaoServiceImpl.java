package br.unitins.tp2.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import br.unitins.tp2.dto.TransacaoRequestDTO;
import br.unitins.tp2.exception.ResourceNotFoundException;
import br.unitins.tp2.exception.ValidationException;
import br.unitins.tp2.mensageria.EventoDominio;
import br.unitins.tp2.mensageria.Eventos;
import br.unitins.tp2.model.Categoria;
import br.unitins.tp2.model.EscopoTransacao;
import br.unitins.tp2.model.TipoTransacao;
import br.unitins.tp2.model.Transacao;
import br.unitins.tp2.repository.CategoriaRepository;
import br.unitins.tp2.repository.TransacaoRepository;
import br.unitins.tp2.util.Meses;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class TransacaoServiceImpl implements TransacaoService {

    @Inject
    TransacaoRepository transacaoRepository;

    @Inject
    CategoriaRepository categoriaRepository;

    @Inject
    UsuarioLogadoService usuarioLogadoService;

    @Inject
    Event<EventoDominio> eventos;

    @Inject
    MetaService metaService;

    @Inject
    RecursosPlanoService recursosPlano;

    @Override
    @Transactional
    public Transacao create(TransacaoRequestDTO transacao) {
        Transacao novaTransacao = new Transacao();
        novaTransacao.setUsuario(usuarioLogadoService.atual());
        // RN17: limite de transacoes por mes do plano
        recursosPlano.validarNovaTransacao(novaTransacao.getUsuario(), transacao.data());
        aplicarDados(novaTransacao, transacao);
        BigDecimal gastoAntes = gastoDoMes(novaTransacao);

        transacaoRepository.persist(novaTransacao);
        verificarMeta(novaTransacao, gastoAntes);
        // publicado no RabbitMQ so depois do commit (PublicadorEventos)
        eventos.fire(Eventos.transacaoCriada(novaTransacao.getUsuario().getId(), novaTransacao.getTipo(),
                novaTransacao.getValor(), novaTransacao.getCategoria().getNome()));

        return novaTransacao;
    }

    @Override
    @Transactional
    public void update(long id, TransacaoRequestDTO transacao) {
        Transacao edicaoTransacao = buscarTransacaoOuFalhar(id);
        // gasto da categoria/mes de destino antes da alteracao (a consulta ainda ve os dados antigos)
        Long idCategoriaNova = transacao.idCategoria();
        LocalDate dataNova = transacao.data();
        BigDecimal gastoAntes = idCategoriaNova == null || dataNova == null ? null
                : somaDoMes(edicaoTransacao.getUsuario().getId(), idCategoriaNova, dataNova);
        aplicarDados(edicaoTransacao, transacao);
        if (gastoAntes != null)
            verificarMeta(edicaoTransacao, gastoAntes);
    }

    @Override
    @Transactional
    public void delete(long id) {
        Transacao transacao = buscarTransacaoOuFalhar(id);
        transacaoRepository.delete(transacao);
    }

    @Override
    public Transacao findById(long id) {
        return buscarTransacaoOuFalhar(id);
    }

    @Override
    public List<Transacao> findAll(int page, int pageSize) {
        return transacaoRepository.findAllByUsuario(usuarioLogadoService.idAtual()).page(page, pageSize).list();
    }

    @Override
    public List<Transacao> findByDescricao(String descricao, int page, int pageSize) {
        return transacaoRepository.findByDescricaoAndUsuario(descricao, usuarioLogadoService.idAtual())
                .page(page, pageSize).list();
    }

    @Override
    public List<Transacao> findByCategoria(Long idCategoria, int page, int pageSize) {
        return transacaoRepository.findByCategoriaAndUsuario(idCategoria, usuarioLogadoService.idAtual())
                .page(page, pageSize).list();
    }

    @Override
    public List<Transacao> findByDescricaoAndCategoria(String descricao, Long idCategoria, int page, int pageSize) {
        return transacaoRepository
                .findByDescricaoAndCategoriaAndUsuario(descricao, idCategoria, usuarioLogadoService.idAtual())
                .page(page, pageSize).list();
    }

    @Override
    public long count() {
        return transacaoRepository.countByUsuario(usuarioLogadoService.idAtual());
    }

    @Override
    public long count(String descricao) {
        return transacaoRepository.findByDescricaoAndUsuario(descricao, usuarioLogadoService.idAtual()).count();
    }

    @Override
    public long countByCategoria(Long idCategoria) {
        return transacaoRepository.findByCategoriaAndUsuario(idCategoria, usuarioLogadoService.idAtual()).count();
    }

    @Override
    public long count(String descricao, Long idCategoria) {
        return transacaoRepository
                .findByDescricaoAndCategoriaAndUsuario(descricao, idCategoria, usuarioLogadoService.idAtual())
                .count();
    }

    // RN02: despesa que faz a meta da categoria passar de 80% ou 100% gera META_ALERTA/META_ESTOURADA
    private void verificarMeta(Transacao transacao, BigDecimal gastoAntes) {
        if (transacao.getTipo() != TipoTransacao.DESPESA)
            return;
        BigDecimal gastoDepois = somaDoMes(transacao.getUsuario().getId(), transacao.getCategoria().getId(),
                transacao.getData());
        metaService.verificarAlerta(transacao.getUsuario(), transacao.getCategoria(), transacao.getData(),
                gastoAntes, gastoDepois);
    }

    private BigDecimal gastoDoMes(Transacao transacao) {
        return somaDoMes(transacao.getUsuario().getId(), transacao.getCategoria().getId(), transacao.getData());
    }

    // a consulta faz o flush antes: enxerga a transacao recem-persistida ou alterada
    private BigDecimal somaDoMes(Long idUsuario, Long idCategoria, LocalDate data) {
        YearMonth mes = YearMonth.from(data);
        return transacaoRepository.somaDespesasDaCategoria(idUsuario, idCategoria, Meses.inicio(mes), Meses.fim(mes));
    }

    private void aplicarDados(Transacao destino, TransacaoRequestDTO origem) {
        destino.setDescricao(origem.descricao());
        destino.setValor(origem.valor());
        destino.setData(origem.data());
        destino.setTipo(buscarTipoOuFalhar(origem.idTipo()));
        destino.setEscopo(buscarEscopoOuFalhar(origem.idEscopo()));
        destino.setCategoria(buscarCategoriaOuFalhar(origem.idCategoria()));
    }

    private TipoTransacao buscarTipoOuFalhar(Long idTipo) {
        TipoTransacao tipo = TipoTransacao.valueOf(idTipo);
        if (tipo == null)
            throw ValidationException.of("idTipo", "Tipo de transação não encontrado.");

        return tipo;
    }

    private EscopoTransacao buscarEscopoOuFalhar(Long idEscopo) {
        EscopoTransacao escopo = EscopoTransacao.valueOf(idEscopo);
        if (escopo == null)
            throw ValidationException.of("idEscopo", "Escopo de transação não encontrado.");

        return escopo;
    }

    // so aceita categoria do mesmo usuario, para nao criar transacao na categoria dos outros
    private Categoria buscarCategoriaOuFalhar(Long idCategoria) {
        Categoria categoria = categoriaRepository.findByIdAndUsuario(idCategoria, usuarioLogadoService.idAtual());
        if (categoria == null)
            throw ValidationException.of("idCategoria", "Categoria não encontrada.");

        return categoria;
    }

    private Transacao buscarTransacaoOuFalhar(long id) {
        Transacao transacao = transacaoRepository.findByIdAndUsuario(id, usuarioLogadoService.idAtual());
        if (transacao == null)
            throw new ResourceNotFoundException("Transação não encontrada.");

        return transacao;
    }
}
