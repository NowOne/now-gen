package com.nowone.cm.data.jpa.converter;

import com.nowone.cm.constant.CmConst;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class BooleanToStringConverter implements AttributeConverter<Boolean, String> {

    @Override
    public String convertToDatabaseColumn(Boolean value) {
        if (value == null) {
            return null;
        }

        return value ? CmConst.YES : CmConst.NO;
    }

    @Override
    public Boolean convertToEntityAttribute(String value) {

        if (value == null) {
            return null;
        }

        return CmConst.YES.equalsIgnoreCase(value);
    }
}
