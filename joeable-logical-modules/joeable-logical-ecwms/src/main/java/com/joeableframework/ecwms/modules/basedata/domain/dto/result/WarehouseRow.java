package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import com.joeableframework.core.domain.result.AuditResult;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "仓库资料")
public class WarehouseRow extends AuditResult {

    @Schema(description = "仓库主键")
    private String warehouseId;

    @Schema(description = "仓库编码")
    private String warehouseCode;

    @Schema(description = "仓库名称")
    private String warehouseName;

    @Schema(description = "所属组织主键")
    private String sysOrgId;

    @Schema(description = "所属组织名称")
    private String sysOrgName;

    @Schema(description = "备案代码")
    private String recordCode;

    @Schema(description = "海关账册号")
    private String customsEmsNo;

    @Schema(description = "业务时区")
    private String timeZone;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "版本号")
    private Long version;

    @Schema(description = "服务委托人（仅详情）")
    private List<WarehouseEntrusterRow> entrusters;
}
