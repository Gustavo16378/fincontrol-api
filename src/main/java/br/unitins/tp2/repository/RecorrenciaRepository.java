package br.unitins.tp2.repository;

import java.util.List;

import br.unitins.tp2.model.Recorrencia;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

// Todas as consultas sao escopadas ao usuario logado (RN12), menos a do agendador.
@ApplicationScoped
public class RecorrenciaRepository implements PanacheRepository<Recorrencia> {

    public PanacheQuery<Recorrencia> findByUsuario(Long idUsuario) {
        return find("usuario.id = ?1 order by diaDoMes, descricao", idUsuario);
    }

    public Recorrencia findByIdAndUsuario(Long id, Long idUsuario) {
        return find("id = ?1 and usuario.id = ?2", id, idUsuario).firstResult();
    }

    public List<Recorrencia> findAtivasDoUsuario(Long idUsuario) {
        return list("usuario.id = ?1 and ativa = true order by id", idUsuario);
    }

    // usuarios com alguma recorrencia ativa (agendador diario)
    public List<Long> findIdsUsuariosComAtivas() {
        return getEntityManager()
                .createQuery("select distinct r.usuario.id from Recorrencia r where r.ativa = true", Long.class)
                .getResultList();
    }

    public long countByCategoria(Long idCategoria) {
        return count("categoria.id", idCategoria);
    }
}
