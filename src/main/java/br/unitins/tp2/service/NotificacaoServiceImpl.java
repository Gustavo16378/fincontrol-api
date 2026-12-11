package br.unitins.tp2.service;

import java.time.LocalDateTime;
import java.util.List;

import br.unitins.tp2.exception.ResourceNotFoundException;
import br.unitins.tp2.mensageria.EventoDominio;
import br.unitins.tp2.model.Notificacao;
import br.unitins.tp2.model.TipoNotificacao;
import br.unitins.tp2.model.Usuario;
import br.unitins.tp2.repository.NotificacaoRepository;
import br.unitins.tp2.repository.UsuarioRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class NotificacaoServiceImpl implements NotificacaoService {

    @Inject
    NotificacaoRepository repository;

    @Inject
    UsuarioRepository usuarioRepository;

    @Inject
    UsuarioLogadoService usuarioLogadoService;

    @Override
    public List<Notificacao> buscar(boolean somenteNaoLidas, int page, int pageSize) {
        return repository.findByUsuario(usuarioLogadoService.idAtual(), somenteNaoLidas).page(page, pageSize).list();
    }

    @Override
    public long contar(boolean somenteNaoLidas) {
        return repository.findByUsuario(usuarioLogadoService.idAtual(), somenteNaoLidas).count();
    }

    @Override
    public long contarNaoLidas() {
        return repository.countNaoLidas(usuarioLogadoService.idAtual());
    }

    // id de outro usuario responde 404 (RN12)
    @Override
    @Transactional
    public void marcarComoLida(long id) {
        Notificacao notificacao = repository.findByIdAndUsuario(id, usuarioLogadoService.idAtual());
        if (notificacao == null)
            throw new ResourceNotFoundException("Notificação não encontrada.");
        notificacao.marcarComoLida(LocalDateTime.now());
    }

    @Override
    @Transactional
    public void marcarTodasComoLidas() {
        repository.marcarTodasComoLidas(usuarioLogadoService.idAtual(), LocalDateTime.now());
    }

    @Override
    @Transactional
    public Notificacao registrar(EventoDominio evento) {
        TipoNotificacao tipo = evento.tipoNotificacao();
        Usuario usuario = evento.idUsuario() == null ? null : usuarioRepository.findById(evento.idUsuario());
        if (tipo == null || usuario == null)
            return null;

        Notificacao notificacao = new Notificacao();
        notificacao.setUsuario(usuario);
        notificacao.setTipo(tipo);
        notificacao.setTitulo(limitar(evento.titulo(), 120));
        notificacao.setMensagem(limitar(evento.mensagem(), 500));
        notificacao.setLink(limitar(evento.link(), 200));
        notificacao.setLida(false);
        repository.persist(notificacao);
        return notificacao;
    }

    private static String limitar(String texto, int tamanho) {
        if (texto == null)
            return null;
        return texto.length() <= tamanho ? texto : texto.substring(0, tamanho);
    }
}
