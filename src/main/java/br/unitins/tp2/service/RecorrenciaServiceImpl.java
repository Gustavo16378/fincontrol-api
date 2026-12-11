package br.unitins.tp2.service;

import java.time.LocalDate;
import java.util.List;

import org.jboss.logging.Logger;

import br.unitins.tp2.dto.RecorrenciaRequestDTO;
import br.unitins.tp2.exception.ResourceNotFoundException;
import br.unitins.tp2.exception.ValidationException;
import br.unitins.tp2.mensageria.EventoDominio;
import br.unitins.tp2.mensageria.Eventos;
import br.unitins.tp2.model.Categoria;
import br.unitins.tp2.model.EscopoTransacao;
import br.unitins.tp2.model.Recorrencia;
import br.unitins.tp2.model.TipoTransacao;
import br.unitins.tp2.model.Transacao;
import br.unitins.tp2.model.Usuario;
import br.unitins.tp2.repository.CategoriaRepository;
import br.unitins.tp2.repository.RecorrenciaRepository;
import br.unitins.tp2.repository.TransacaoRepository;
import br.unitins.tp2.repository.UsuarioRepository;
import br.unitins.tp2.util.RegrasRecorrencia;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class RecorrenciaServiceImpl implements RecorrenciaService {

    private static final Logger LOG = Logger.getLogger(RecorrenciaServiceImpl.class);

    @Inject
    RecorrenciaRepository recorrenciaRepository;

    @Inject
    TransacaoRepository transacaoRepository;

    @Inject
    CategoriaRepository categoriaRepository;

    @Inject
    UsuarioRepository usuarioRepository;

    @Inject
    UsuarioLogadoService usuarioLogadoService;

    @Inject
    RecursosPlanoService recursosPlano;

    @Inject
    Event<EventoDominio> eventos;

    @Override
    public List<Recorrencia> buscar(int page, int pageSize) {
        return recorrenciaRepository.findByUsuario(usuarioComModulo().getId()).page(page, pageSize).list();
    }

    @Override
    public long contar() {
        return recorrenciaRepository.findByUsuario(usuarioLogadoService.idAtual()).count();
    }

    @Override
    public Recorrencia buscarPorId(long id) {
        return buscarOuFalhar(id, usuarioComModulo().getId());
    }

    @Override
    @Transactional
    public Recorrencia criar(RecorrenciaRequestDTO dto) {
        Usuario usuario = usuarioComModulo();
        Recorrencia recorrencia = new Recorrencia();
        recorrencia.setUsuario(usuario);
        aplicar(recorrencia, dto, usuario.getId());
        recorrenciaRepository.persist(recorrencia);
        return recorrencia;
    }

    @Override
    @Transactional
    public Recorrencia alterar(long id, RecorrenciaRequestDTO dto) {
        Usuario usuario = usuarioComModulo();
        Recorrencia recorrencia = buscarOuFalhar(id, usuario.getId());
        aplicar(recorrencia, dto, usuario.getId());
        return recorrencia;
    }

    @Override
    @Transactional
    public void excluir(long id) {
        Recorrencia recorrencia = buscarOuFalhar(id, usuarioComModulo().getId());
        transacaoRepository.desvincularRecorrencia(recorrencia.getId());
        recorrenciaRepository.delete(recorrencia);
    }

    @Override
    @Transactional
    public int gerarPendentes() {
        return gerar(usuarioComModulo(), LocalDate.now());
    }

    @Scheduled(cron = "{fincontrol.recorrencia.cron}", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void gerarDiariamente() {
        int geradas = gerarParaTodos();
        LOG.infof("Recorrencias de %s: %d lancamento(s) gerado(s)", LocalDate.now(), geradas);
    }

    // cada usuario na propria transacao: o que falhar so vai para o log e os outros seguem
    @Override
    public int gerarParaTodos() {
        LocalDate hoje = LocalDate.now();
        int total = 0;
        List<Long> ids = QuarkusTransaction.requiringNew().call(recorrenciaRepository::findIdsUsuariosComAtivas);
        for (Long idUsuario : ids) {
            try {
                total += QuarkusTransaction.requiringNew().call(() -> {
                    Usuario usuario = usuarioRepository.findById(idUsuario);
                    // conta desativada ou plano sem o modulo (ex.: voltou ao Gratuito) nao gera
                    if (!Boolean.TRUE.equals(usuario.getAtivo())
                            || !Boolean.TRUE.equals(recursosPlano.planoVigente(usuario).getLiberaRecorrencias()))
                        return 0;
                    return gerar(usuario, hoje);
                });
            } catch (RuntimeException e) {
                LOG.errorf(e, "Geracao das recorrencias do usuario %d falhou; os demais seguem", idUsuario);
            }
        }
        return total;
    }

    // cria as transacoes pendentes de cada recorrencia ativa e avanca a ultima geracao
    private int gerar(Usuario usuario, LocalDate hoje) {
        int geradas = 0;
        for (Recorrencia r : recorrenciaRepository.findAtivasDoUsuario(usuario.getId())) {
            List<LocalDate> datas = RegrasRecorrencia.datasPendentes(r.getDiaDoMes(), r.getDataInicio(),
                    r.getDataFim(), r.getUltimaGeracao(), hoje);
            for (LocalDate data : datas) {
                Transacao t = new Transacao();
                t.setUsuario(usuario);
                t.setDescricao(r.getDescricao());
                t.setValor(r.getValor());
                t.setData(data);
                t.setTipo(r.getTipo());
                t.setEscopo(r.getEscopo());
                t.setCategoria(r.getCategoria());
                t.setRecorrencia(r);
                transacaoRepository.persist(t);
                r.setUltimaGeracao(data);
                geradas++;
            }
        }
        if (geradas > 0)
            eventos.fire(Eventos.recorrenciasGeradas(usuario.getId(), geradas));
        return geradas;
    }

    private void aplicar(Recorrencia destino, RecorrenciaRequestDTO dto, Long idUsuario) {
        TipoTransacao tipo = TipoTransacao.valueOf(dto.idTipo());
        if (tipo == null)
            throw ValidationException.of("idTipo", "Tipo de transação não encontrado.");
        EscopoTransacao escopo = EscopoTransacao.valueOf(dto.idEscopo());
        if (escopo == null)
            throw ValidationException.of("idEscopo", "Escopo de transação não encontrado.");
        Categoria categoria = categoriaRepository.findByIdAndUsuario(dto.idCategoria(), idUsuario);
        if (categoria == null)
            throw ValidationException.of("idCategoria", "Categoria não encontrada.");
        if (categoria.getTipo() != tipo)
            throw ValidationException.of("idCategoria", "A categoria precisa ser do mesmo tipo da recorrência ("
                    + tipo.getNome().toLowerCase() + ").");
        if (dto.dataFim() != null && dto.dataFim().isBefore(dto.dataInicio()))
            throw ValidationException.of("dataFim", "A data de fim deve ser igual ou posterior à de início.");

        destino.setDescricao(dto.descricao().trim());
        destino.setValor(dto.valor());
        destino.setTipo(tipo);
        destino.setEscopo(escopo);
        destino.setCategoria(categoria);
        destino.setDiaDoMes(dto.diaDoMes());
        destino.setDataInicio(dto.dataInicio());
        destino.setDataFim(dto.dataFim());
        destino.setAtiva(dto.ativa() == null || dto.ativa());
    }

    // RN17: 403 se o plano do usuario nao libera recorrencias
    private Usuario usuarioComModulo() {
        Usuario usuario = usuarioLogadoService.atual();
        recursosPlano.exigirRecorrencias(usuario);
        return usuario;
    }

    private Recorrencia buscarOuFalhar(long id, Long idUsuario) {
        Recorrencia recorrencia = recorrenciaRepository.findByIdAndUsuario(id, idUsuario);
        if (recorrencia == null)
            throw new ResourceNotFoundException("Recorrência não encontrada.");
        return recorrencia;
    }
}
