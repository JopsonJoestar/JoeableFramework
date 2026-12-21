package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "合作关系明细")
public class CustomerRelationParam {

    @Size(max = 32)
    @Schema(description = "合作关系主键")
    private String customerRelationId;

    @PositiveOrZero
    @Schema(description = "版本号")
    private Long version;

    @Size(max = 32)
    @Schema(description = "客户主键")
    private String customerId;

    @NotNull
    @Schema(description = "客户角色")
    private CustomerTypeEnum customerType;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;

    @Schema(description = "自有货权")
    private Boolean own;
}
