package br.unitins.tp2.service;

import static br.unitins.tp2.util.RegrasPainelUsuario.dinheiro;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.unitins.tp2.dto.MetaResponseDTO;
import br.unitins.tp2.dto.PainelUsuarioResponseDTO;
import br.unitins.tp2.mapper.TransacaoResponseMapper;
import br.unitins.tp2.model.Categoria;
import br.unitins.tp2.model.TipoTransacao;
import br.unitins.tp2.repository.CategoriaRepository;
import br.unitins.tp2.repository.TransacaoRepository;
import br.unitins.tp2.util.Meses;
import br.unitins.tp2.util.RegrasPainelUsuario;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class PainelUsuarioServiceImpl implements PainelUsuarioService {

    private static final int ULTIMAS_TRANSACOES = 5;

    @Inject
    TransacaoRepository transacaoRepository;

    @Inject
    CategoriaRepository categoriaRepository;

    @Inject
    MetaService metaService;

    @Inject
    UsuarioLogadoService usuarioLogadoService;

    // totais de um mes: chave "AAAA-MM"
    private record Totais(BigDecimal receitas, BigDecimal despesas) {
        static final Totais ZERO = new Totais(BigDecimal.ZERO, BigDecimal.ZERO);
    }

    @Override
    public PainelUsuarioResponseDTO painel(String textoMes) {
        YearMonth mes = Meses.ler(textoMes, "mes");
        Long idUsuario = usuarioLogadoService.idAtual();
        LocalDate hoje = LocalDate.now();
        YearMonth anterior = mes.minusMonths(1);

        List<YearMonth> meses = RegrasPainelUsuario.mesesAte(mes, RegrasPainelUsuario.MESES_EVOLUCAO);
        Map<YearMonth, Totais> totais = totaisPorMes(idUsuario, meses.get(0), mes);
        Totais doMes = totais.getOrDefault(mes, Totais.ZERO);
        Totais doAnterior = totais.getOrDefault(anterior, Totais.ZERO);

        BigDecimal despesasAteHoje = mes.equals(YearMonth.from(hoje))
                ? transacaoRepository.soma(idUsuario, TipoTransacao.DESPESA, Meses.inicio(mes), hoje)
                : doMes.despesas();

        List<PainelUsuarioResponseDTO.MesEvolucao> evolucao = meses.stream().map(m -> {
            Totais t = totais.getOrDefault(m, Totais.ZERO);
            return new PainelUsuarioResponseDTO.MesEvolucao(m.toString(), dinheiro(t.receitas()),
                    dinheiro(t.despesas()), RegrasPainelUsuario.saldo(t.receitas(), t.despesas()));
        }).toList();

        return new PainelUsuarioResponseDTO(
                mes.toString(),
                dinheiro(doMes.receitas()),
                dinheiro(doMes.despesas()),
                RegrasPainelUsuario.saldo(doMes.receitas(), doMes.despesas()),
                dinheiro(doAnterior.receitas()),
                dinheiro(doAnterior.despesas()),
                RegrasPainelUsuario.variacaoPercentual(doMes.despesas(), doAnterior.despesas()),
                RegrasPainelUsuario.projecaoDespesas(despesasAteHoje, doMes.despesas(), mes, hoje),
                RegrasPainelUsuario.diasRestantes(mes, hoje),
                gastosPorCategoria(idUsuario, mes, doMes.despesas()),
                evolucao,
                metaService.listar(mes.toString()).stream().map(PainelUsuarioServiceImpl::toMetaPainel).toList(),
                transacaoRepository.findUltimasEntre(idUsuario, Meses.inicio(mes), Meses.fim(mes), ULTIMAS_TRANSACOES)
                        .stream().map(TransacaoResponseMapper::toResponse).toList());
    }

    private Map<YearMonth, Totais> totaisPorMes(Long idUsuario, YearMonth de, YearMonth ate) {
        Map<YearMonth, Totais> totais = new HashMap<>();
        for (Object[] linha : transacaoRepository.totaisPorMesETipo(idUsuario, Meses.inicio(de), Meses.fim(ate))) {
            YearMonth mes = YearMonth.of(((Number) linha[0]).intValue(), ((Number) linha[1]).intValue());
            TipoTransacao tipo = (TipoTransacao) linha[2];
            BigDecimal soma = (BigDecimal) linha[3];
            Totais atual = totais.getOrDefault(mes, Totais.ZERO);
            totais.put(mes, tipo == TipoTransacao.RECEITA ? new Totais(atual.receitas().add(soma), atual.despesas())
                    : new Totais(atual.receitas(), atual.despesas().add(soma)));
        }
        return totais;
    }

    // RN04: so as categorias com despesa no mes, da maior para a menor, com a variacao sobre o mes anterior
    private List<PainelUsuarioResponseDTO.GastoCategoria> gastosPorCategoria(Long idUsuario, YearMonth mes,
            BigDecimal despesasDoMes) {
        Map<Long, BigDecimal> doMes = transacaoRepository.somaDespesasPorCategoria(idUsuario, Meses.inicio(mes),
                Meses.fim(mes));
        YearMonth anterior = mes.minusMonths(1);
        Map<Long, BigDecimal> doAnterior = transacaoRepository.somaDespesasPorCategoria(idUsuario,
                Meses.inicio(anterior), Meses.fim(anterior));

        return doMes.entrySet().stream()
                .filter(e -> e.getValue().signum() > 0)
                .sorted(Map.Entry.<Long, BigDecimal>comparingByValue(Comparator.reverseOrder()))
                .map(e -> {
                    Categoria categoria = categoriaRepository.findById(e.getKey());
                    BigDecimal anteriorDaCategoria = doAnterior.getOrDefault(e.getKey(), BigDecimal.ZERO);
                    return new PainelUsuarioResponseDTO.GastoCategoria(
                            categoria.getId(),
                            categoria.getNome(),
                            categoria.getCor(),
                            dinheiro(e.getValue()),
                            RegrasPainelUsuario.percentualDoTotal(e.getValue(), despesasDoMes),
                            dinheiro(anteriorDaCategoria),
                            RegrasPainelUsuario.variacaoPercentual(e.getValue(), anteriorDaCategoria));
                })
                .toList();
    }

    private static PainelUsuarioResponseDTO.MetaPainel toMetaPainel(MetaResponseDTO meta) {
        return new PainelUsuarioResponseDTO.MetaPainel(meta.id(), meta.categoria().nome(), meta.categoria().cor(),
                meta.valorLimite(), meta.gasto(), meta.percentual(), meta.situacao());
    }
}
