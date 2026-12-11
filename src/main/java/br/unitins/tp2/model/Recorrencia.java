package br.unitins.tp2.model;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

// Lancamento que se repete todo mes no mesmo dia (salario, aluguel, internet). A geracao cria a
// Transacao de cada mes vencido (RegrasRecorrencia) e guarda a data da ultima gerada. Pertence ao
// usuario (RN12); so os planos com liberaRecorrencias usam (RN17).
@Entity
public class Recorrencia extends DefaultEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(length = 120, nullable = false)
    private String descricao;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal valor;

    @Column(nullable = false)
    private TipoTransacao tipo;

    @Column(nullable = false)
    private EscopoTransacao escopo;

    @ManyToOne(optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    // 1 a 31; nos meses mais curtos vale o ultimo dia do mes
    @Column(nullable = false)
    private Integer diaDoMes;

    @Column(nullable = false)
    private LocalDate dataInicio;

    // nula = sem fim
    private LocalDate dataFim;

    @Column(nullable = false)
    private Boolean ativa;

    // data da ultima transacao gerada; nula = nenhuma ainda
    private LocalDate ultimaGeracao;

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public void setValor(BigDecimal valor) {
        this.valor = valor;
    }

    public TipoTransacao getTipo() {
        return tipo;
    }

    public void setTipo(TipoTransacao tipo) {
        this.tipo = tipo;
    }

    public EscopoTransacao getEscopo() {
        return escopo;
    }

    public void setEscopo(EscopoTransacao escopo) {
        this.escopo = escopo;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
    }

    public Integer getDiaDoMes() {
        return diaDoMes;
    }

    public void setDiaDoMes(Integer diaDoMes) {
        this.diaDoMes = diaDoMes;
    }

    public LocalDate getDataInicio() {
        return dataInicio;
    }

    public void setDataInicio(LocalDate dataInicio) {
        this.dataInicio = dataInicio;
    }

    public LocalDate getDataFim() {
        return dataFim;
    }

    public void setDataFim(LocalDate dataFim) {
        this.dataFim = dataFim;
    }

    public Boolean getAtiva() {
        return ativa;
    }

    public void setAtiva(Boolean ativa) {
        this.ativa = ativa;
    }

    public LocalDate getUltimaGeracao() {
        return ultimaGeracao;
    }

    public void setUltimaGeracao(LocalDate ultimaGeracao) {
        this.ultimaGeracao = ultimaGeracao;
    }
}
