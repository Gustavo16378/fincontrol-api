package br.unitins.tp2.service;

import java.time.LocalDate;

import br.unitins.tp2.dto.RecursosPlanoResponseDTO;
import br.unitins.tp2.model.Plano;
import br.unitins.tp2.model.Usuario;

// RN17: limites e modulos do plano vigente do usuario
public interface RecursosPlanoService {

    Plano planoVigente(Usuario usuario);

    // uso do mes atual do usuario logado (GET /meu-plano/recursos)
    RecursosPlanoResponseDTO recursosDoUsuarioLogado();

    // 400 no campo "plano" se a transacao passar do limite do mes da data
    void validarNovaTransacao(Usuario usuario, LocalDate data);

    // 400 no campo "plano" se as novas metas passarem do limite do mes
    void validarNovasMetas(Usuario usuario, LocalDate mesReferencia, int novas);

    // 403 se o plano nao libera o modulo
    void exigirRecorrencias(Usuario usuario);
    void exigirFiscal(Usuario usuario);
}
