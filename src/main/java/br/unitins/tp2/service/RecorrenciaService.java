package br.unitins.tp2.service;

import java.util.List;

import br.unitins.tp2.dto.RecorrenciaRequestDTO;
import br.unitins.tp2.model.Recorrencia;
import jakarta.validation.Valid;

// Recorrencias do usuario logado (RN12), so nos planos que liberam o modulo (RN17)
public interface RecorrenciaService {

    List<Recorrencia> buscar(int page, int pageSize);
    long contar();
    Recorrencia buscarPorId(long id);
    Recorrencia criar(@Valid RecorrenciaRequestDTO recorrencia);
    Recorrencia alterar(long id, @Valid RecorrenciaRequestDTO recorrencia);
    // as transacoes ja geradas continuam, sem o vinculo
    void excluir(long id);

    // gera os lancamentos pendentes do usuario logado ate hoje; devolve quantos criou
    int gerarPendentes();
    // agendador diario: todos os usuarios com recorrencias ativas e plano que libera o modulo
    int gerarParaTodos();
}
