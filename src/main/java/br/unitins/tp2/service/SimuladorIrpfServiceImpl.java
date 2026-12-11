package br.unitins.tp2.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import br.unitins.tp2.dto.SimulacaoIrpfRequestDTO;
import br.unitins.tp2.dto.SimulacaoIrpfResponseDTO;
import br.unitins.tp2.exception.ValidationException;
import br.unitins.tp2.model.ParametroFiscal;
import br.unitins.tp2.model.TipoTransacao;
import br.unitins.tp2.model.Usuario;
import br.unitins.tp2.repository.FaixaIrpfRepository;
import br.unitins.tp2.repository.ParametroFiscalRepository;
import br.unitins.tp2.repository.TransacaoRepository;
import br.unitins.tp2.util.Meses;
import br.unitins.tp2.util.RegrasIrpf;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class SimuladorIrpfServiceImpl implements SimuladorIrpfService {

    // parametro fiscal com a deducao mensal por dependente
    public static final String CHAVE_DEDUCAO_DEPENDENTE = "DEDUCAO_DEPENDENTE_IRPF";

    @Inject
    FaixaIrpfRepository faixaRepository;

    @Inject
    ParametroFiscalRepository parametroRepository;

    @Inject
    TransacaoRepository transacaoRepository;

    @Inject
    UsuarioLogadoService usuarioLogadoService;

    @Inject
    RecursosPlanoService recursosPlano;

    @Override
    public SimulacaoIrpfResponseDTO simular(SimulacaoIrpfRequestDTO dto) {
        Usuario usuario = usuarioLogadoService.atual();
        recursosPlano.exigirFiscal(usuario);
        LocalDate hoje = LocalDate.now();

        BigDecimal renda = rendaDaSimulacao(dto, usuario.getId());
        int dependentes = dto.dependentes() == null ? 0 : dto.dependentes();
        BigDecimal porDependente = dependentes == 0 ? BigDecimal.ZERO : deducaoPorDependente(hoje);

        // a tabela vigente hoje: a de inicio mais recente ate hoje
        LocalDate vigencia = faixaRepository.findVigenciaEm(hoje);
        if (vigencia == null)
            throw ValidationException.of("rendaMensal", "Nenhuma tabela do IRPF vigente está cadastrada.");
        List<RegrasIrpf.Faixa> faixas = faixaRepository.findByVigencia(vigencia).list().stream()
                .map(f -> new RegrasIrpf.Faixa(f.getLimiteInferior(), f.getLimiteSuperior(), f.getAliquota(),
                        f.getParcelaDeduzir()))
                .toList();

        RegrasIrpf.Resultado r = RegrasIrpf.calcular(renda, dependentes, porDependente, dto.outrasDeducoes(), faixas);
        return new SimulacaoIrpfResponseDTO(r.rendaMensal(), r.deducaoDependentes(), r.outrasDeducoes(),
                r.baseCalculo(), r.faixa().aliquota(), r.faixa().parcelaDeduzir(), r.impostoMensal(),
                r.aliquotaEfetiva(), r.impostoAnualEstimado(), vigencia,
                faixas.stream().map(f -> new SimulacaoIrpfResponseDTO.Faixa(f.limiteInferior(), f.limiteSuperior(),
                        f.aliquota(), f.parcelaDeduzir(), f.equals(r.faixa()))).toList());
    }

    private BigDecimal rendaDaSimulacao(SimulacaoIrpfRequestDTO dto, Long idUsuario) {
        if (Boolean.TRUE.equals(dto.usarReceitasDoMes())) {
            YearMonth mes = Meses.ler(dto.mes(), "mes");
            return transacaoRepository.soma(idUsuario, TipoTransacao.RECEITA, Meses.inicio(mes), Meses.fim(mes));
        }
        if (dto.rendaMensal() == null)
            throw ValidationException.of("rendaMensal", "Informe a renda mensal.");
        return dto.rendaMensal();
    }

    private BigDecimal deducaoPorDependente(LocalDate hoje) {
        ParametroFiscal parametro = parametroRepository.findVigente(CHAVE_DEDUCAO_DEPENDENTE, hoje);
        if (parametro == null)
            throw ValidationException.of("dependentes", "A dedução por dependente (parâmetro fiscal "
                    + CHAVE_DEDUCAO_DEPENDENTE + ") não está cadastrada.");
        return parametro.getValor();
    }
}
