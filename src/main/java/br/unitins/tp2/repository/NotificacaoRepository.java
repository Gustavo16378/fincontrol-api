package br.unitins.tp2.repository;

import java.time.LocalDateTime;

import br.unitins.tp2.model.Notificacao;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

// Todas as consultas sao escopadas ao usuario logado (RN12).
@ApplicationScoped
public class NotificacaoRepository implements PanacheRepository<Notificacao> {

    // mais novas primeiro
    public PanacheQuery<Notificacao> findByUsuario(Long idUsuario, boolean somenteNaoLidas) {
        if (somenteNaoLidas)
            return find("usuario.id = ?1 and lida = false order by dataCadastro desc, id desc", idUsuario);
        return find("usuario.id = ?1 order by dataCadastro desc, id desc", idUsuario);
    }

    public Notificacao findByIdAndUsuario(Long id, Long idUsuario) {
        return find("id = ?1 and usuario.id = ?2", id, idUsuario).firstResult();
    }

    public long countNaoLidas(Long idUsuario) {
        return count("usuario.id = ?1 and lida = false", idUsuario);
    }

    public int marcarTodasComoLidas(Long idUsuario, LocalDateTime quando) {
        return update("lida = true, dataLeitura = ?1 where usuario.id = ?2 and lida = false", quando, idUsuario);
    }
}
