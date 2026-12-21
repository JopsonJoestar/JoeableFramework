package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "合作关系信息")
public class CustomerRelationRow {

    @Schema(description = "合作关系主键")
    private String customerRelationId;

    @Schema(description = "版本号")
    private Long version;

    @Schema(description = "客户主键")
    private String customerId;

    @Schema(description = "客户角色")
    private CustomerTypeEnum customerType;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "自有货权")
    private Boolean own;
}
