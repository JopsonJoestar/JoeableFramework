package com.joeableframework.core.domain.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;
import org.jspecify.annotations.Nullable;

@Value
@Schema(description = "参数校验错误")
public class ValidationError {

    @Nullable
    @Schema(description = "请求字段路径，表单级错误为 null", example = "extraOrgIds[1]")
    String field;

    @Schema(description = "可直接展示的错误提示")
    String message;
}
