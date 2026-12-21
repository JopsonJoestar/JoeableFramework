package com.joeableframework.ecwms.modules.locout.domain.dto.param;

import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

@Getter
@Setter
@Schema(description = "出库作业明细")
public class LocoutJobTaskItemParam {

    @Size(max = 32)
    @Schema(description = "编辑时传入原任务主键，保留未显示的历史扩展属性")
    private String locoutJobTaskItemId;

    @Size(max = 32)
    @Schema(description = "出库订单明细主键")
    private String locoutOrderItemId;

    @NotBlank
    @Size(max = 32)
    @Schema(description = "货主主键")
    private String shipperId;

    @Size(max = 32)
    @Schema(description = "供应商主键")
    private String supplierId;

    @NotBlank
    @Size(max = 32)
    @Schema(description = "商品主键")
    private String skuId;

    @Size(max = 100)
    @Schema(description = "商品条码快照")
    private String barcode;

    @Size(max = 50)
    @Schema(description = "批次号")
    private String batchNo;

    @Size(max = 50)
    @Schema(description = "托盘号")
    private String palletNo;

    @Schema(description = "生产日期")
    private LocalDate productionDate;

    @Schema(description = "到期日期")
    private LocalDate expiryDate;

    @Size(max = 3)
    @Schema(description = "实际原产国代码")
    private String countryCode;

    @NotBlank
    @Size(max = 32)
    @Schema(description = "包装主键")
    private String packId;

    @Size(max = 3)
    @Schema(description = "件数单位代码")
    private String pieceUnit;

    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "单价")
    private BigDecimal price;

    @Size(max = 3)
    @Schema(description = "币别代码")
    private String currencyCode;

    @Schema(description = "明细扩展JSON")
    private Map<String, Object> itemExtJson;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;

    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "任务件数")
    private BigDecimal taskPiece;

    @NotNull
    @Positive
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "任务数量")
    private BigDecimal taskQty;

    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "任务体积")
    private BigDecimal taskVolume;

    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "任务净重")
    private BigDecimal taskNetWeight;

    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "任务毛重")
    private BigDecimal taskGrossWeight;

    @Schema(description = "品质，当前仅支持正品")
    private QcStatusEnum qcStatus;
}
