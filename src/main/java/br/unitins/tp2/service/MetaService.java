package br.unitins.tp2.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import br.unitins.tp2.dto.MetaRequestDTO;
import br.unitins.tp2.dto.MetaResponseDTO;
import br.unitins.tp2.model.Categoria;
import br.unitins.tp2.model.Usuario;
import jakarta.validation.Valid;

// Metas de gastos por categoria e mes do usuario logado (RN02, RN12)
public interface MetaService {

    // mes no formato AAAA-MM; vazio = mes atual
    List<MetaResponseDTO> listar(String mes);
    MetaResponseDTO buscar(long id);
    MetaResponseDTO criar(@Valid MetaRequestDTO meta);
    MetaResponseDTO alterar(long id, @Valid MetaRequestDTO meta);
    void excluir(long id);
    // copia as metas de um mes para outro (so as categorias que ainda nao tem meta no destino)
    List<MetaResponseDTO> copiar(String de, String para);

    // chamado pela transacao de despesa: se o gasto da categoria no mes cruzou 80% ou 100% da meta,
    // dispara META_ALERTA ou META_ESTOURADA
    void verificarAlerta(Usuario usuario, Categoria categoria, LocalDate data, BigDecimal gastoAntes,
            BigDecimal gastoDepois);
}
