package com.joeableframework.ecwms.modules.locner.domain.dto.result;

import com.joeableframework.core.domain.result.AuditResult;
import com.joeableframework.ecwms.common.enums.LocnerMoveStatusEnum;
import com.joeableframework.ecwms.common.enums.LocnerMoveTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@Schema(description = "移仓单")
public class MoveDetail extends AuditResult {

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

    @Schema(description = "移仓主键")
    private String locnerMoveId;

    @Schema(description = "移仓单号")
    private String locnerMoveNo;

    @Schema(description = "移仓类型")
    private LocnerMoveTypeEnum locnerMoveType;

    @Schema(description = "移仓状态")
    private LocnerMoveStatusEnum locnerMoveStatus;

    @Schema(description = "是否即时移仓")
    private Boolean instant;

    @Schema(description = "取消原因")
    private String cancelReason;

    @Schema(description = "移仓明细")
    private List<MoveItemRow> items;

    @Schema(description = "实际移入且目前仍可移动的反向移仓草案")
    private List<MoveItemRow> reverseItems;
}
