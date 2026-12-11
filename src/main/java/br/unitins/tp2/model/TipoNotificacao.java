package br.unitins.tp2.model;

import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;

// Tipo de evento de dominio publicado no RabbitMQ e da notificacao que ele gera. Codigos explicitos e
// estaveis: novos tipos entram no fim. enviaEmail = o consumidor tambem manda e-mail ao usuario.
@JsonFormat(shape = JsonFormat.Shape.OBJECT)
public enum TipoNotificacao implements EnumComId {
    BOAS_VINDAS(1L, "Boas-vindas", true),
    TRANSACAO_CRIADA(2L, "Transação lançada", false),
    META_ALERTA(3L, "Meta em alerta", true),
    META_ESTOURADA(4L, "Meta estourada", true),
    PAGAMENTO_APROVADO(5L, "Pagamento aprovado", true),
    PAGAMENTO_RECUSADO(6L, "Pagamento recusado", true),
    PAGAMENTO_ESTORNADO(7L, "Pagamento estornado", true),
    ASSINATURA_ALTERADA(8L, "Assinatura alterada", true),
    RECORRENCIA_GERADA(9L, "Recorrência gerada", false);

    private final Long ID;
    private final String NOME;
    private final boolean ENVIA_EMAIL;

    TipoNotificacao(Long id, String nome, boolean enviaEmail) {
        this.ID = id;
        this.NOME = nome;
        this.ENVIA_EMAIL = enviaEmail;
    }

    @Override
    public Long getId() {
        return ID;
    }

    public String getNome() {
        return NOME;
    }

    // fora do JSON da API: so o consumidor usa
    @JsonIgnore
    public boolean isEnviaEmail() {
        return ENVIA_EMAIL;
    }

    // routing key no exchange topic: nome em minusculas com ponto (META_ALERTA -> meta.alerta)
    @JsonIgnore
    public String getRoutingKey() {
        return name().toLowerCase().replace('_', '.');
    }

    public static TipoNotificacao valueOf(Long id) {
        if (id == null)
            return null;

        for (TipoNotificacao t : TipoNotificacao.values()) {
            if (Objects.equals(t.getId(), id))
                return t;
        }
        return null;
    }
}
