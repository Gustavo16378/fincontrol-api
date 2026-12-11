package br.unitins.tp2.service;

import br.unitins.tp2.dto.PainelUsuarioResponseDTO;

// Painel financeiro do usuario logado (GET /meu-painel)
public interface PainelUsuarioService {

    // mes no formato AAAA-MM; vazio = mes atual
    PainelUsuarioResponseDTO painel(String mes);
}
