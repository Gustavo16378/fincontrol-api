package br.unitins.tp2.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

// Aviso ao usuario gerado pelo consumidor da fila fincontrol.notificacoes (um por evento de dominio).
// Pertence ao usuario (RN12): cada um ve e marca como lidas so as proprias.
@Entity
@Table(indexes = @Index(columnList = "usuario_id, lida"))
public class Notificacao extends DefaultEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false)
    private TipoNotificacao tipo;

    @Column(length = 120, nullable = false)
    private String titulo;

    @Column(length = 500, nullable = false)
    private String mensagem;

    // rota do front para onde a notificacao leva (ex.: /metas); opcional
    @Column(length = 200)
    private String link;

    @Column(nullable = false)
    private Boolean lida = false;

    private LocalDateTime dataLeitura;

    public void marcarComoLida(LocalDateTime quando) {
        if (Boolean.TRUE.equals(lida))
            return;
        lida = true;
        dataLeitura = quando;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public TipoNotificacao getTipo() {
        return tipo;
    }

    public void setTipo(TipoNotificacao tipo) {
        this.tipo = tipo;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getMensagem() {
        return mensagem;
    }

    public void setMensagem(String mensagem) {
        this.mensagem = mensagem;
    }

    public String getLink() {
        return link;
    }

    public void setLink(String link) {
        this.link = link;
    }

    public Boolean getLida() {
        return lida;
    }

    public void setLida(Boolean lida) {
        this.lida = lida;
    }

    public LocalDateTime getDataLeitura() {
        return dataLeitura;
    }

    public void setDataLeitura(LocalDateTime dataLeitura) {
        this.dataLeitura = dataLeitura;
    }
}
