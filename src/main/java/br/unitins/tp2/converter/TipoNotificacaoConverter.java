package br.unitins.tp2.converter;

import br.unitins.tp2.model.TipoNotificacao;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class TipoNotificacaoConverter extends EnumIdConverter<TipoNotificacao> {

    public TipoNotificacaoConverter() {
        super(TipoNotificacao.class);
    }
}
