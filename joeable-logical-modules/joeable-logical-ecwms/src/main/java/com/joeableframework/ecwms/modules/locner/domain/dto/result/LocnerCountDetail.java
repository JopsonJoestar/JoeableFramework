package com.joeableframework.ecwms.modules.locner.domain.dto.result;

import com.joeableframework.core.domain.result.AuditResult;
import com.joeableframework.ecwms.common.enums.LocnerCountMethodEnum;
import com.joeableframework.ecwms.common.enums.LocnerCountStatusEnum;
import com.joeableframework.ecwms.common.enums.LocnerCountTypeEnum;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "盘点单")
public class LocnerCountDetail extends AuditResult {

    @Schema(description = "盘点单主键")
    private String locnerCountId;

    @Schema(description = "版本")
    private Long version;

    @Schema(description = "仓库主键")
    private String warehouseId;

    @Schema(description = "盘点类型")
    private LocnerCountTypeEnum locnerCountType;

    @Schema(description = "盘点方法")
    private LocnerCountMethodEnum locnerCountMethod;

    @Schema(description = "冻结盘点范围")
    private Boolean freezeScope;

    @Schema(description = "库区主键")
    private String wareZoneId;

    @Schema(description = "库位主键")
    private String wareBinId;

    @Schema(description = "委托人主键")
    private String entrusterId;

    @Schema(description = "货主主键")
    private String shipperId;

    @Schema(description = "供应商主键")
    private String supplierId;

    @Schema(description = "商品主键")
    private String skuId;

    @Schema(description = "实物托盘号")
    private String palletNo;

    @Schema(description = "批次号")
    private String batchNo;

    @Schema(description = "品质")
    private QcStatusEnum qcStatus;

    @Schema(description = "上架时间起")
    private LocalDateTime putStartTime;

    @Schema(description = "上架时间止")
    private LocalDateTime putEndTime;

    @Schema(description = "异动时间起")
    private LocalDateTime eventStartTime;

    @Schema(description = "异动时间止")
    private LocalDateTime eventEndTime;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "盘点单号")
    private String locnerCountNo;

    @Schema(description = "盘点状态")
    private LocnerCountStatusEnum locnerCountStatus;

    @Schema(description = "仓库名称")
    private String warehouseName;

    @Schema(description = "当前人员已领取")
    private Boolean claimed;

    @Schema(description = "现场盘点人")
    private String counterName;

    @Schema(description = "审核人姓名")
    private String auditName;

    @Schema(description = "已被其他人员领取")
    private Boolean occupied;

    @Schema(description = "复盘历史")
    private Boolean archived;

    @Schema(description = "原盘点单主键")
    private String parentCountId;

    @Schema(description = "生成计划时间")
    private LocalDateTime plannedTime;

    @Schema(description = "审核人")
    private String auditId;

    @Schema(description = "审核时间")
    private LocalDateTime auditTime;

    @Schema(description = "现场盘点组")
    private List<CountGroup> groups;

    @Schema(description = "历次盘点结果")
    private List<CountRound> history;
}
