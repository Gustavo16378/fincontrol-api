package br.unitins.tp2.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import br.unitins.tp2.dto.MetaRequestDTO;
import br.unitins.tp2.dto.MetaResponseDTO;
import br.unitins.tp2.exception.ResourceNotFoundException;
import br.unitins.tp2.exception.ValidationException;
import br.unitins.tp2.mapper.MetaResponseMapper;
import br.unitins.tp2.mensageria.EventoDominio;
import br.unitins.tp2.mensageria.Eventos;
import br.unitins.tp2.model.Categoria;
import br.unitins.tp2.model.Meta;
import br.unitins.tp2.model.SituacaoMeta;
import br.unitins.tp2.model.TipoTransacao;
import br.unitins.tp2.model.Usuario;
import br.unitins.tp2.repository.CategoriaRepository;
import br.unitins.tp2.repository.MetaRepository;
import br.unitins.tp2.repository.TransacaoRepository;
import br.unitins.tp2.util.Meses;
import br.unitins.tp2.util.RegrasMeta;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class MetaServiceImpl implements MetaService {

    @Inject
    MetaRepository metaRepository;

    @Inject
    CategoriaRepository categoriaRepository;

    @Inject
    TransacaoRepository transacaoRepository;

    @Inject
    UsuarioLogadoService usuarioLogadoService;

    @Inject
    Event<EventoDominio> eventos;

    @Inject
    RecursosPlanoService recursosPlano;

    @Override
    public List<MetaResponseDTO> listar(String mes) {
        YearMonth referencia = Meses.ler(mes, "mes");
        return listarDoMes(usuarioLogadoService.idAtual(), referencia);
    }

    @Override
    public MetaResponseDTO buscar(long id) {
        return comGasto(buscarOuFalhar(id, usuarioLogadoService.idAtual()));
    }

    @Override
    @Transactional
    public MetaResponseDTO criar(MetaRequestDTO dto) {
        Usuario usuario = usuarioLogadoService.atual();
        YearMonth mes = Meses.ler(dto.mes(), "mes");
        Categoria categoria = buscarCategoriaDeDespesaOuFalhar(dto.idCategoria(), usuario.getId());
        validarUnica(usuario.getId(), categoria.getId(), mes, null);
        // RN17: limite de metas por mes do plano
        recursosPlano.validarNovasMetas(usuario, Meses.inicio(mes), 1);

        Meta meta = new Meta();
        meta.setUsuario(usuario);
        meta.setCategoria(categoria);
        meta.setMesReferencia(Meses.inicio(mes));
        meta.setValorLimite(dto.valorLimite());
        metaRepository.persist(meta);
        return comGasto(meta);
    }

    @Override
    @Transactional
    public MetaResponseDTO alterar(long id, MetaRequestDTO dto) {
        Long idUsuario = usuarioLogadoService.idAtual();
        Meta meta = buscarOuFalhar(id, idUsuario);
        YearMonth mes = Meses.ler(dto.mes(), "mes");
        Categoria categoria = buscarCategoriaDeDespesaOuFalhar(dto.idCategoria(), idUsuario);
        validarUnica(idUsuario, categoria.getId(), mes, meta.getId());

        meta.setCategoria(categoria);
        meta.setMesReferencia(Meses.inicio(mes));
        meta.setValorLimite(dto.valorLimite());
        return comGasto(meta);
    }

    @Override
    @Transactional
    public void excluir(long id) {
        metaRepository.delete(buscarOuFalhar(id, usuarioLogadoService.idAtual()));
    }

    @Override
    @Transactional
    public List<MetaResponseDTO> copiar(String de, String para) {
        Usuario usuario = usuarioLogadoService.atual();
        YearMonth origem = Meses.ler(obrigatorio(de, "de"), "de");
        YearMonth destino = Meses.ler(obrigatorio(para, "para"), "para");
        if (origem.equals(destino))
            throw ValidationException.of("para", "Escolha um mês de destino diferente do de origem.");

        List<Meta> aCopiar = metaRepository.findByUsuarioAndMes(usuario.getId(), Meses.inicio(origem)).stream()
                .filter(m -> metaRepository.findByCategoriaAndMes(usuario.getId(), m.getCategoria().getId(),
                        Meses.inicio(destino)) == null)
                .toList();
        // RN17: as copias tambem contam no limite de metas do mes de destino
        recursosPlano.validarNovasMetas(usuario, Meses.inicio(destino), aCopiar.size());

        for (Meta meta : aCopiar) {
            Meta copia = new Meta();
            copia.setUsuario(usuario);
            copia.setCategoria(meta.getCategoria());
            copia.setMesReferencia(Meses.inicio(destino));
            copia.setValorLimite(meta.getValorLimite());
            metaRepository.persist(copia);
        }
        return listarDoMes(usuario.getId(), destino);
    }

    @Override
    public void verificarAlerta(Usuario usuario, Categoria categoria, LocalDate data, BigDecimal gastoAntes,
            BigDecimal gastoDepois) {
        Meta meta = metaRepository.findByCategoriaAndMes(usuario.getId(), categoria.getId(),
                Meses.inicio(YearMonth.from(data)));
        if (meta == null)
            return;

        SituacaoMeta atingida = RegrasMeta.faixaAtingida(gastoAntes, gastoDepois, meta.getValorLimite());
        if (atingida == SituacaoMeta.ESTOURADA)
            eventos.fire(Eventos.metaEstourada(usuario.getId(), categoria.getNome(), gastoDepois,
                    meta.getValorLimite()));
        else if (atingida == SituacaoMeta.ALERTA)
            eventos.fire(Eventos.metaAlerta(usuario.getId(), categoria.getNome(), gastoDepois,
                    meta.getValorLimite(), RegrasMeta.percentual(gastoDepois, meta.getValorLimite())));
    }

    private List<MetaResponseDTO> listarDoMes(Long idUsuario, YearMonth mes) {
        Map<Long, BigDecimal> gastos = transacaoRepository.somaDespesasPorCategoria(idUsuario, Meses.inicio(mes),
                Meses.fim(mes));
        return metaRepository.findByUsuarioAndMes(idUsuario, Meses.inicio(mes)).stream()
                .map(m -> MetaResponseMapper.toResponse(m, gastos.get(m.getCategoria().getId())))
                .toList();
    }

    private MetaResponseDTO comGasto(Meta meta) {
        YearMonth mes = YearMonth.from(meta.getMesReferencia());
        BigDecimal gasto = transacaoRepository.somaDespesasDaCategoria(meta.getUsuario().getId(),
                meta.getCategoria().getId(), Meses.inicio(mes), Meses.fim(mes));
        return MetaResponseMapper.toResponse(meta, gasto);
    }

    private Meta buscarOuFalhar(long id, Long idUsuario) {
        Meta meta = metaRepository.findByIdAndUsuario(id, idUsuario);
        if (meta == null)
            throw new ResourceNotFoundException("Meta não encontrada.");
        return meta;
    }

    // so categoria de DESPESA do proprio usuario (RN12)
    private Categoria buscarCategoriaDeDespesaOuFalhar(Long idCategoria, Long idUsuario) {
        Categoria categoria = categoriaRepository.findByIdAndUsuario(idCategoria, idUsuario);
        if (categoria == null)
            throw ValidationException.of("idCategoria", "Categoria não encontrada.");
        if (categoria.getTipo() != TipoTransacao.DESPESA)
            throw ValidationException.of("idCategoria", "A meta só vale para categorias de despesa.");
        return categoria;
    }

    private void validarUnica(Long idUsuario, Long idCategoria, YearMonth mes, Long idAtual) {
        Meta existente = metaRepository.findByCategoriaAndMes(idUsuario, idCategoria, Meses.inicio(mes));
        if (existente != null && !existente.getId().equals(idAtual))
            throw ValidationException.of("idCategoria", "Já existe uma meta desta categoria neste mês.");
    }

    private static String obrigatorio(String valor, String campo) {
        if (valor == null || valor.isBlank())
            throw ValidationException.of(campo, "Informe o mês no formato AAAA-MM (ex.: 2026-12).");
        return valor;
    }
}
