package br.unitins.tp2.dto;

// Uso do plano do usuario logado no mes atual (RN17)
public record RecursosPlanoResponseDTO(
    String plano,
    int limiteTransacoes,
    long transacoesNoMes,
    int limiteMetas,
    long metasNoMes,
    boolean liberaRecorrencias,
    boolean liberaFiscal,
    boolean liberaExportacao
) {
}
