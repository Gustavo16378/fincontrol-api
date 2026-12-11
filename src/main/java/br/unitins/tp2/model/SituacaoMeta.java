package br.unitins.tp2.model;

import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonFormat;

// Semaforo da meta de gastos (RN02): calculado pelo percentual gasto do limite (RegrasMeta)
@JsonFormat(shape = JsonFormat.Shape.OBJECT)
public enum SituacaoMeta implements EnumComId {
    DENTRO(1L, "Dentro do limite"),
    // a partir de 80% do limite
    ALERTA(2L, "Alerta"),
    // a partir de 100% do limite
    ESTOURADA(3L, "Estourada");

    private final Long ID;
    private final String NOME;

    SituacaoMeta(Long id, String nome) {
        this.ID = id;
        this.NOME = nome;
    }

    @Override
    public Long getId() {
        return ID;
    }

    public String getNome() {
        return NOME;
    }

    public static SituacaoMeta valueOf(Long id) {
        if (id == null)
            return null;

        for (SituacaoMeta s : SituacaoMeta.values()) {
            if (Objects.equals(s.getId(), id))
                return s;
        }
        return null;
    }
}
