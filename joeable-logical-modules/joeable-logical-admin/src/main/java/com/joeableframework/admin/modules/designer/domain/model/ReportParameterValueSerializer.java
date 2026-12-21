package com.joeableframework.admin.modules.designer.domain.model;

import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.SerializationContext;
import java.io.IOException;
import java.util.List;

/** 参数数字以十进制字符串传输，避免浏览器解析 JSON 时丢失精度。 */
public class ReportParameterValueSerializer extends ValueSerializer<Object> {
    @Override public void serialize(Object value, JsonGenerator generator, SerializationContext provider) {
        if (value instanceof Number number) generator.writeString(number.toString());
        else if (value instanceof List<?> list) {
            generator.writeStartArray();
            for (Object item : list) serialize(item, generator, provider);
            generator.writeEndArray();
        } else generator.writePOJO(value);
    }
}
