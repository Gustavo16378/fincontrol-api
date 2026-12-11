package br.unitins.tp2.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.unitins.tp2.model.TipoTransacao;
import br.unitins.tp2.model.Transacao;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

// Todas as consultas sao escopadas ao usuario logado (RN12).
@ApplicationScoped
public class TransacaoRepository implements PanacheRepository<Transacao> {

    public PanacheQuery<Transacao> findAllByUsuario(Long idUsuario) {
        return find("usuario.id = ?1 order by data desc, descricao", idUsuario);
    }

    public PanacheQuery<Transacao> findByDescricaoAndUsuario(String descricao, Long idUsuario) {
        return find("usuario.id = ?1 and lower(descricao) like lower(?2) order by data desc, descricao",
                idUsuario, "%" + descricao + "%");
    }

    public PanacheQuery<Transacao> findByCategoriaAndUsuario(Long idCategoria, Long idUsuario) {
        return find("usuario.id = ?1 and categoria.id = ?2 order by data desc, descricao",
                idUsuario, idCategoria);
    }

    public PanacheQuery<Transacao> findByDescricaoAndCategoriaAndUsuario(String descricao, Long idCategoria,
            Long idUsuario) {
        return find(
                "usuario.id = ?1 and lower(descricao) like lower(?2) and categoria.id = ?3 "
                        + "order by data desc, descricao",
                idUsuario, "%" + descricao + "%", idCategoria);
    }

    // acesso cross-usuario devolve null (service traduz em 404)
    public Transacao findByIdAndUsuario(Long id, Long idUsuario) {
        return find("id = ?1 and usuario.id = ?2", id, idUsuario).firstResult();
    }

    public long countByUsuario(Long idUsuario) {
        return count("usuario.id = ?1", idUsuario);
    }

    // data da transacao mais recente do usuario (resumo do admin); null se nao tiver nenhuma
    public LocalDate findUltimaDataByUsuario(Long idUsuario) {
        return getEntityManager()
                .createQuery("select max(t.data) from Transacao t where t.usuario.id = :idUsuario", LocalDate.class)
                .setParameter("idUsuario", idUsuario)
                .getSingleResult();
    }

    // soma das despesas de uma categoria entre as datas (inclusive); zero se nao houver
    public BigDecimal somaDespesasDaCategoria(Long idUsuario, Long idCategoria, LocalDate inicio, LocalDate fim) {
        BigDecimal soma = getEntityManager()
                .createQuery("select sum(t.valor) from Transacao t where t.usuario.id = :u and t.categoria.id = :c "
                        + "and t.tipo = :tipo and t.data between :inicio and :fim", BigDecimal.class)
                .setParameter("u", idUsuario).setParameter("c", idCategoria)
                .setParameter("tipo", TipoTransacao.DESPESA)
                .setParameter("inicio", inicio).setParameter("fim", fim)
                .getSingleResult();
        return soma == null ? BigDecimal.ZERO : soma;
    }

    // soma das despesas de cada categoria entre as datas (inclusive): id da categoria -> total
    public Map<Long, BigDecimal> somaDespesasPorCategoria(Long idUsuario, LocalDate inicio, LocalDate fim) {
        List<Object[]> linhas = getEntityManager()
                .createQuery("select t.categoria.id, sum(t.valor) from Transacao t where t.usuario.id = :u "
                        + "and t.tipo = :tipo and t.data between :inicio and :fim group by t.categoria.id",
                        Object[].class)
                .setParameter("u", idUsuario).setParameter("tipo", TipoTransacao.DESPESA)
                .setParameter("inicio", inicio).setParameter("fim", fim)
                .getResultList();
        Map<Long, BigDecimal> somas = new HashMap<>();
        for (Object[] linha : linhas)
            somas.put((Long) linha[0], (BigDecimal) linha[1]);
        return somas;
    }

    // quantas transacoes o usuario tem com data entre as datas (limite do plano, RN17)
    public long countByUsuarioEntre(Long idUsuario, LocalDate inicio, LocalDate fim) {
        return count("usuario.id = ?1 and data between ?2 and ?3", idUsuario, inicio, fim);
    }

    // receitas e despesas de cada mes entre as datas: [ano, mes, tipo, soma]
    public List<Object[]> totaisPorMesETipo(Long idUsuario, LocalDate inicio, LocalDate fim) {
        return getEntityManager()
                .createQuery("select extract(year from t.data), extract(month from t.data), t.tipo, sum(t.valor) "
                        + "from Transacao t where t.usuario.id = :u and t.data between :inicio and :fim "
                        + "group by extract(year from t.data), extract(month from t.data), t.tipo", Object[].class)
                .setParameter("u", idUsuario).setParameter("inicio", inicio).setParameter("fim", fim)
                .getResultList();
    }

    // soma de um tipo entre as datas (inclusive); zero se nao houver
    public BigDecimal soma(Long idUsuario, TipoTransacao tipo, LocalDate inicio, LocalDate fim) {
        BigDecimal soma = getEntityManager()
                .createQuery("select sum(t.valor) from Transacao t where t.usuario.id = :u and t.tipo = :tipo "
                        + "and t.data between :inicio and :fim", BigDecimal.class)
                .setParameter("u", idUsuario).setParameter("tipo", tipo)
                .setParameter("inicio", inicio).setParameter("fim", fim)
                .getSingleResult();
        return soma == null ? BigDecimal.ZERO : soma;
    }

    // as mais recentes entre as datas (painel do usuario)
    public List<Transacao> findUltimasEntre(Long idUsuario, LocalDate inicio, LocalDate fim, int quantidade) {
        return find("usuario.id = ?1 and data between ?2 and ?3 order by data desc, id desc", idUsuario, inicio, fim)
                .page(0, quantidade).list();
    }

    // a recorrencia excluida deixa as transacoes que gerou, so sem o vinculo
    public int desvincularRecorrencia(Long idRecorrencia) {
        return update("recorrencia = null where recorrencia.id = ?1", idRecorrencia);
    }

    public long countByCategoria(Long idCategoria) {
        return count("categoria.id", idCategoria);
    }
}
