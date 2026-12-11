package br.unitins.tp2.repository;

import java.time.LocalDate;
import java.util.List;

import br.unitins.tp2.model.Meta;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

// Todas as consultas sao escopadas ao usuario logado (RN12).
@ApplicationScoped
public class MetaRepository implements PanacheRepository<Meta> {

    public List<Meta> findByUsuarioAndMes(Long idUsuario, LocalDate mesReferencia) {
        return list("from Meta m join fetch m.categoria where m.usuario.id = ?1 and m.mesReferencia = ?2 "
                + "order by m.categoria.nome", idUsuario, mesReferencia);
    }

    public Meta findByIdAndUsuario(Long id, Long idUsuario) {
        return find("id = ?1 and usuario.id = ?2", id, idUsuario).firstResult();
    }

    public Meta findByCategoriaAndMes(Long idUsuario, Long idCategoria, LocalDate mesReferencia) {
        return find("usuario.id = ?1 and categoria.id = ?2 and mesReferencia = ?3", idUsuario, idCategoria,
                mesReferencia).firstResult();
    }

    public long countByUsuarioAndMes(Long idUsuario, LocalDate mesReferencia) {
        return count("usuario.id = ?1 and mesReferencia = ?2", idUsuario, mesReferencia);
    }

    // a categoria excluida leva as metas junto (meta sem categoria nao faz sentido)
    public long deleteByCategoria(Long idCategoria) {
        return delete("categoria.id", idCategoria);
    }
}
