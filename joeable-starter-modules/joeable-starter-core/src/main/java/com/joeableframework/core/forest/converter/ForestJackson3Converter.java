package com.joeableframework.core.forest.converter;

import com.dtflys.forest.converter.ConvertOptions;
import com.dtflys.forest.converter.json.ForestJsonConverter;
import com.dtflys.forest.exceptions.ForestConvertException;
import com.dtflys.forest.http.ForestRequest;
import com.dtflys.forest.http.Lazy;
import com.dtflys.forest.utils.ForestDataType;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.lang.reflect.Type;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ForestJackson3Converter implements ForestJsonConverter {

    private static final TypeReference<Map<String, Object>> OBJECT_MAP = new TypeReference<>() {};

    private final JsonMapper applicationMapper;
    private volatile JsonMapper forestMapper;

    public ForestJackson3Converter(JsonMapper applicationMapper) {
        this.applicationMapper = applicationMapper;
        this.forestMapper = applicationMapper;
    }

    @Override
    public <T> T convertToJavaObject(String source, Type targetType) {
        JsonMapper currentMapper = forestMapper;
        try {
            return currentMapper.readValue(source, currentMapper.constructType(targetType));
        } catch (JacksonException exception) {
            throw new ForestConvertException(this, exception);
        }
    }

    @Override
    public <T> T convertToJavaObject(byte[] source, Class<T> targetType, Charset charset) {
        return convertToJavaObject(source, (Type) targetType, charset);
    }

    @Override
    public <T> T convertToJavaObject(byte[] source, Type targetType, Charset charset) {
        if (charset != null && !StandardCharsets.UTF_8.equals(charset)) {
            return convertToJavaObject(new String(source, charset), targetType);
        }
        JsonMapper currentMapper = forestMapper;
        try {
            return currentMapper.readValue(source, currentMapper.constructType(targetType));
        } catch (JacksonException exception) {
            throw new ForestConvertException(this, exception);
        }
    }

    @Override
    public String encodeToString(Object source) {
        try {
            return forestMapper.writeValueAsString(source);
        } catch (JacksonException exception) {
            throw new ForestConvertException(this, exception);
        }
    }

    @Override
    @SuppressWarnings("rawtypes")
    public Map<String, Object> convertObjectToMap(Object source, ForestRequest request, ConvertOptions options) {
        if (source == null) {
            return null;
        }
        Map<?, ?> values = source instanceof Map<?, ?> map ? map : readObjectMap(source);
        if (values == null) {
            return null;
        }
        Map<String, Object> result = new LinkedHashMap<>(values.size());
        values.forEach((key, value) -> {
            String name = String.valueOf(key);
            if ((options != null && options.shouldExclude(name)) || Lazy.isEvaluatingLazyValue(value, request)) {
                return;
            }
            Object resolved = options == null ? value : options.getValue(value, request);
            if (options == null || !options.shouldIgnore(resolved)) {
                result.put(name, resolved);
            }
        });
        return result;
    }

    private Map<String, Object> readObjectMap(Object source) {
        JsonMapper currentMapper = forestMapper;
        var reader = currentMapper.readerFor(OBJECT_MAP).with(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);
        try {
            if (source instanceof CharSequence text) {
                return reader.readValue(text.toString());
            }
            JsonNode tree = currentMapper.valueToTree(source);
            return reader.readValue(tree);
        } catch (JacksonException exception) {
            throw new ForestConvertException(this, exception);
        }
    }

    @Override
    public String getDateFormat() {
        if (forestMapper.serializationConfig().getDateFormat() instanceof SimpleDateFormat format) {
            return format.toPattern();
        }
        return null;
    }

    @Override
    public void setDateFormat(String pattern) {
        if (pattern == null || pattern.isBlank()) {
            forestMapper = applicationMapper;
            return;
        }
        var config = applicationMapper.serializationConfig();
        var format = new SimpleDateFormat(pattern, config.getLocale());
        format.setTimeZone(config.getTimeZone());
        forestMapper = applicationMapper.rebuild().defaultDateFormat(format).build();
    }

    @Override
    public ForestDataType getDataType() {
        return ForestDataType.JSON;
    }
}
