package br.unitins.tp2.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// Resultado do simulador de IRPF (RN10) com a tabela usada e a faixa aplicada destacada
public record SimulacaoIrpfResponseDTO(
    BigDecimal rendaMensal,
    BigDecimal deducaoDependentes,
    BigDecimal outrasDeducoes,
    BigDecimal baseCalculo,
    // percentual da faixa aplicada
    BigDecimal aliquota,
    BigDecimal parcelaDeduzir,
    BigDecimal impostoMensal,
    // imposto / renda x 100
    BigDecimal aliquotaEfetiva,
    // impostoMensal x 12
    BigDecimal impostoAnualEstimado,
    // inicio da vigencia da tabela usada
    LocalDate vigenciaTabela,
    List<Faixa> faixas
) {

    public record Faixa(BigDecimal limiteInferior, BigDecimal limiteSuperior, BigDecimal aliquota,
            BigDecimal parcelaDeduzir, boolean aplicada) {
    }
}
