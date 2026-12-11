package br.unitins.tp2.converter;

import br.unitins.tp2.model.SituacaoMeta;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class SituacaoMetaConverter extends EnumIdConverter<SituacaoMeta> {

    public SituacaoMetaConverter() {
        super(SituacaoMeta.class);
    }
}
