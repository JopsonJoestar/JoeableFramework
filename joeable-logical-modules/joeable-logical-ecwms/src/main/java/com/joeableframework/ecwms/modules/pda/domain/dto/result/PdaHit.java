package com.joeableframework.ecwms.modules.pda.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@AllArgsConstructor
@Getter
@Setter
@Schema(description = "扫码精确匹配候选")
public class PdaHit {

    @Schema(description = "类型")
    private String kind;

    @Schema(description = "业务标识")
    private String id;

    @Schema(description = "编码")
    private String code;

    @Schema(description = "名称")
    private String name;

    @Schema(description = "委托人名称")
    private String entrusterName;
}
