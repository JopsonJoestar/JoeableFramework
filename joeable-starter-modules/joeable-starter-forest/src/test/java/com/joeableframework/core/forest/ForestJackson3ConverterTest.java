package com.joeableframework.core.forest;

import com.dtflys.forest.exceptions.ForestConvertException;
import com.joeableframework.core.forest.converter.ForestJackson3Converter;
import org.junit.jupiter.api.Test;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ForestJackson3ConverterTest {

    private final JsonMapper mapper = JsonMapper.builder().build();
    private final ForestJackson3Converter converter = new ForestJackson3Converter(mapper);

    @Test
    void readsGenericTypesFromStringsAndEncodedBytes() {
        var type = new TypeReference<List<Map<String, BigDecimal>>>() {}.getType();
        String json = "[{\"金额\":123.4567890123456789}]";
        var expected = List.of(Map.of("金额", new BigDecimal("123.4567890123456789")));
        List<Map<String, BigDecimal>> fromText = converter.convertToJavaObject(json, type);
        assertThat(fromText).isEqualTo(expected);
        for (var charset : List.of(StandardCharsets.UTF_8, StandardCharsets.UTF_16LE)) {
            List<Map<String, BigDecimal>> fromBytes = converter.convertToJavaObject(json.getBytes(charset), type, charset);
            assertThat(fromBytes).isEqualTo(expected);
        }
    }

    @Test
    void keepsDecimalPrecisionWhenConvertingJsonToParameters() {
        assertThat(converter.convertObjectToMap("{\"price\":0.123456789123456789}"))
                .containsEntry("price", new BigDecimal("0.123456789123456789"));
    }

    @Test
    void resetsTheDateFormatWithoutChangingTheApplicationMapper() {
        var date = new Date(0);
        String original = mapper.writeValueAsString(date);
        converter.setDateFormat("yyyy/MM/dd");
        assertThat(converter.encodeToString(date)).isEqualTo("\"1970/01/01\"");
        assertThat(mapper.writeValueAsString(date)).isEqualTo(original);
        converter.setDateFormat("");
        assertThat(converter.encodeToString(date)).isEqualTo(original);
    }

    @Test
    void reportsInvalidJsonAsForestConversionFailure() {
        assertThatThrownBy(() -> converter.convertToJavaObject("{", Map.class))
                .isInstanceOf(ForestConvertException.class);
    }
}
