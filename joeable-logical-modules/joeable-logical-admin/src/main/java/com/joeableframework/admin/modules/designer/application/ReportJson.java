package com.joeableframework.admin.modules.designer.application;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
public final class ReportJson {
    private ReportJson() {}
    // 配置 JSON 必须保留数字类型；Admin HTTP 的 BigDecimal 字符串序列化不适用于持久化协议。
    public static ObjectMapper createMapper() {
        return JsonMapper.builder().disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).build();
    }
}
