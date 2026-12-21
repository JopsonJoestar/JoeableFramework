package com.joeableframework.ecwms.modules.rule.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "规则分页")
public class RulePageQuery extends PageQuery {

    @Schema(description = "所属仓库")
    @Size(max = 32)
    private String warehouseId;

    @Schema(description = "限定委托人")
    @Size(min = 1, max = 32)
    private String entrusterId;

    @Schema(description = "限定商品")
    @Size(min = 1, max = 32)
    private String skuId;

    @Schema(description = "限定承运商")
    @Size(min = 1, max = 32)
    private String carrierId;

    @Schema(description = "规则名称")
    @Size(max = 100)
    private String keyword;

    @Schema(description = "是否启用")
    private Boolean enabled;
}
