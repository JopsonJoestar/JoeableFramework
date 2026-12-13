package com.joeableframework.core.domain.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

import java.util.List;

@Value
@Schema(description = "参数校验结果")
public class ValidationResult {

    @Schema(description = "每个错误字段保留一条提示")
    List<ValidationError> errors;
}
