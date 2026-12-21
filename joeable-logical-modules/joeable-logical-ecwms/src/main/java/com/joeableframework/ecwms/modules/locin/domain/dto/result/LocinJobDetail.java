package com.joeableframework.ecwms.modules.locin.domain.dto.result;

import com.joeableframework.core.domain.result.AuditResult;
import com.joeableframework.ecwms.common.enums.HandlingModeEnum;
import com.joeableframework.ecwms.common.enums.JobModeEnum;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.common.enums.LocinTypeEnum;
import com.joeableframework.ecwms.common.enums.VehicleTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@Schema(description = "入库作业基本资料、进度及明细")
public class LocinJobDetail extends AuditResult {

    @Schema(description = "入库作业单主键")
    private String locinJobId;

    @Schema(description = "入库作业号")
    private String locinJobNo;

    @Schema(description = "入库订单主键")
    private String locinOrderId;

    @Schema(description = "入库订单号")
    private String locinOrderNo;

    @Schema(description = "客户订单号")
    private String customerOrderNo;

    @Schema(description = "入库类型")
    private LocinTypeEnum locinType;

    @Schema(description = "入库状态")
    private LocinStatusEnum locinStatus;

    @Schema(description = "预计到达时间")
    private LocalDateTime arrivingTime;

    @Schema(description = "仓库主键")
    private String warehouseId;

    @Schema(description = "是否保税")
    private Boolean bonded;

    @Schema(description = "委托人主键")
    private String entrusterId;

    @Schema(description = "供应商主键")
    private String supplierId;

    @Schema(description = "供应商联系人姓名")
    private String supplierContactName;

    @Schema(description = "供应商联系人电话")
    private String supplierContactPhone;

    @Schema(description = "提单号")
    private String billNo;

    @Schema(description = "集装箱号")
    private String containerNo;

    @Schema(description = "集装箱封志/封铅号")
    private String sealNo;

    @Schema(description = "航班航次号")
    private String voyageNo;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "托盘数量")
    private BigDecimal palletQty;

    @Schema(description = "车牌号")
    private String vehicleNo;

    @Schema(description = "车辆类型")
    private VehicleTypeEnum vehicleType;

    @Schema(description = "承运商主键")
    private String carrierId;

    @Schema(description = "承运商联系人姓名")
    private String carrierContactName;

    @Schema(description = "承运商联系人电话")
    private String carrierContactPhone;

    @Schema(description = "作业方式代码")
    private JobModeEnum jobMode;

    @Schema(description = "装卸方式代码")
    private HandlingModeEnum handlingMode;

    @Schema(description = "装卸队主键")
    private String loadingTeamId;

    @Schema(description = "叉车组主键")
    private String forkliftTeamId;

    @Schema(description = "吊机服务商主键")
    private String craneProviderId;

    @Schema(description = "理货公司主键")
    private String tallyCompanyId;

    @Schema(description = "实际到货时间")
    private LocalDateTime arrivedTime;

    @Schema(description = "上架完成时间")
    private LocalDateTime putTime;

    @Schema(description = "质检人主键")
    private String qcId;

    @Schema(description = "质检时间")
    private LocalDateTime qcTime;

    @Schema(description = "审核人主键")
    private String auditId;

    @Schema(description = "审核时间")
    private LocalDateTime auditTime;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "合计件数")
    private BigDecimal totalPiece;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "合计数量")
    private BigDecimal totalQty;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "合计体积")
    private BigDecimal totalVolume;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "合计净重")
    private BigDecimal totalNetWeight;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "合计毛重")
    private BigDecimal totalGrossWeight;

    @Schema(description = "件数单位代码")
    private String pieceUnit;

    @Schema(description = "数量单位代码")
    private String qtyUnit;

    @Schema(description = "体积单位代码")
    private String volumeUnit;

    @Schema(description = "重量单位代码")
    private String weightUnit;

    @Schema(description = "入库扩展JSON")
    private Map<String, Object> locinExtJson;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "乐观锁版本号")
    private Long version;

    @Schema(description = "仓库名称")
    private String warehouseName;

    @Schema(description = "委托人名称")
    private String entrusterName;

    @Schema(description = "供应商名称")
    private String supplierName;

    @Schema(description = "按数量单位分组合计")
    private List<LocinTotals> totals;

    @Schema(description = "业务明细")
    private List<LocinJobTaskItemRow> items;

    @Schema(description = "已关联的作业附件")
    private List<LocinAttachmentRow> attachments;
}
