package br.unitins.tp2.service;

import br.unitins.tp2.dto.SimulacaoIrpfRequestDTO;
import br.unitins.tp2.dto.SimulacaoIrpfResponseDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

// Simulador de IRPF do usuario logado (RN10), so nos planos com liberaFiscal (RN17)
public interface SimuladorIrpfService {

    SimulacaoIrpfResponseDTO simular(@Valid @NotNull(message = "Informe os dados da simulação.") SimulacaoIrpfRequestDTO simulacao);
}
