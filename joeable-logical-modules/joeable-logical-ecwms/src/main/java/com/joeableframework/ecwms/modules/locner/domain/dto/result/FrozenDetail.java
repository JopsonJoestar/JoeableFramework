package com.joeableframework.ecwms.modules.locner.domain.dto.result;

import com.joeableframework.core.domain.result.AuditResult;
import com.joeableframework.ecwms.common.enums.LocnerFrozenStatusEnum;
import com.joeableframework.ecwms.common.enums.LocnerFrozenTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@Schema(description = "冻结单")
public class FrozenDetail extends AuditResult {

    @Schema(description = "仓库主键")
    private String warehouseId;

    @Schema(description = "仓库名称")
    private String warehouseName;

    @Schema(description = "版本号")
    private Long version;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "确认时间")
    private LocalDateTime auditTime;

    @Schema(description = "冻结主键")
    private String locnerFrozenId;

    @Schema(description = "冻结单号")
    private String locnerFrozenNo;

    @Schema(description = "冻结类型")
    private LocnerFrozenTypeEnum locnerFrozenType;

    @Schema(description = "冻结状态")
    private LocnerFrozenStatusEnum locnerFrozenStatus;

    @Schema(description = "关联盘点单")
    private String locnerCountId;

    @Schema(description = "冻结明细")
    private List<FrozenItemRow> items;
}
