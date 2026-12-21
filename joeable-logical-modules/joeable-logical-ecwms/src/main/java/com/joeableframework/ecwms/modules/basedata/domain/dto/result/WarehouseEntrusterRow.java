package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "仓库服务委托人")
public class WarehouseEntrusterRow {

    @Schema(description = "服务关系主键")
    private String warehouseEntrusterId;

    @Schema(description = "委托人主键")
    private String entrusterId;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "版本号")
    private Long version;

    @Schema(description = "委托人代码")
    private String customerCode;

    @Schema(description = "委托人名称")
    private String customerName;

    @Schema(description = "当前身份同时具有关系维护权限和双方数据权限")
    private Boolean editable;
}
