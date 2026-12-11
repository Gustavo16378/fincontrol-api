package br.unitins.tp2.dto;

import java.math.BigDecimal;
import java.util.List;

import br.unitins.tp2.model.SituacaoMeta;

// Painel do usuario logado num mes (RN01, RN03, RN04): totais, projecao, gastos por categoria,
// evolucao de 6 meses, metas do mes e ultimas transacoes
public record PainelUsuarioResponseDTO(
    // AAAA-MM
    String mes,
    BigDecimal receitas,
    BigDecimal despesas,
    BigDecimal saldo,
    BigDecimal receitasMesAnterior,
    BigDecimal despesasMesAnterior,
    // null quando o mes anterior nao teve despesas
    BigDecimal variacaoDespesasPercentual,
    BigDecimal projecaoDespesasFimMes,
    int diasRestantes,
    List<GastoCategoria> gastosPorCategoria,
    List<MesEvolucao> evolucao,
    List<MetaPainel> metas,
    List<TransacaoResponseDTO> ultimasTransacoes
) {

    public record GastoCategoria(
        Long idCategoria,
        String nome,
        String cor,
        BigDecimal total,
        // participacao nas despesas do mes
        BigDecimal percentual,
        BigDecimal totalMesAnterior,
        // null quando a categoria nao teve despesas no mes anterior
        BigDecimal variacaoPercentual
    ) {
    }

    public record MesEvolucao(String mes, BigDecimal receitas, BigDecimal despesas, BigDecimal saldo) {
    }

    public record MetaPainel(
        Long id,
        String categoria,
        String cor,
        BigDecimal valorLimite,
        BigDecimal gasto,
        BigDecimal percentual,
        SituacaoMeta situacao
    ) {
    }
}
