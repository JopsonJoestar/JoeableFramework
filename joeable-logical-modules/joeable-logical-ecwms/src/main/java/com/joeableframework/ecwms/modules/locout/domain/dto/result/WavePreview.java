package com.joeableframework.ecwms.modules.locout.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "拟生成波次")
public class WavePreview {

    @Schema(description = "规则名称")
    private String ruleName;

    @Schema(description = "成员及排序")
    private List<String> jobs;

    @Schema(description = "订单数")
    private Integer orderCount;
}
