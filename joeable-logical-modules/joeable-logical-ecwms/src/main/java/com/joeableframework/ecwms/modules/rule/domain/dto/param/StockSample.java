package com.joeableframework.ecwms.modules.rule.domain.dto.param;

import com.joeableframework.ecwms.common.enums.ExpiryTypeEnum;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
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
import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "模拟可分配库存，辅助量为扣除占用和冻结后的实测值")
public class StockSample {

    @Schema(description = "来源标识")
    @NotBlank
    @Size(max = 80)
    private String source;

    @Schema(description = "所在库位")
    @NotBlank
    @Size(max = 32)
    private String wareBinId;

    @Schema(description = "委托人")
    @Size(max = 32)
    private String entrusterId;

    @Schema(description = "货主标识")
    @Size(max = 80)
    private String shipperId;

    @Schema(description = "商品")
    @Size(max = 32)
    private String skuId;

    @Schema(description = "包装")
    @Size(max = 32)
    private String packId;

    @Schema(description = "供应商标识")
    @Size(max = 80)
    private String supplierId;

    @Schema(description = "批号")
    @Size(max = 100)
    private String batchNo;

    @Schema(description = "生产日期")
    private LocalDate productionDate;

    @Schema(description = "托盘号")
    @Size(max = 100)
    private String palletNo;

    @Schema(description = "原产国")
    @Size(max = 3)
    private String countryCode;

    @Schema(description = "是否保税")
    private Boolean bonded;

    @Schema(description = "质检状态")
    private QcStatusEnum qcStatus;

    @Schema(description = "存放阶段")
    @NotNull
    private StockStageEnum stockStage;

    @Schema(description = "在库数量")
    @NotNull
    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    private BigDecimal qty;

    @Schema(description = "占用数量")
    @NotNull
    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    private BigDecimal usedQty;

    @Schema(description = "冻结数量")
    @NotNull
    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    private BigDecimal frozenQty;

    @Schema(description = "体积（商品单位）")
    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    private BigDecimal volume;

    @Schema(description = "毛重（商品单位）")
    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    private BigDecimal gross;

    @Schema(description = "净重（商品单位）")
    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    private BigDecimal net;

    @Schema(description = "件数")
    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    private BigDecimal piece;

    @Schema(description = "收货时间")
    @NotNull
    private LocalDateTime receiveTime;

    @Schema(description = "到期日")
    private LocalDate expiryDate;

    @Schema(description = "收货快照效期类型")
    private ExpiryTypeEnum expiryType;

    @Schema(description = "收货快照效期天数")
    @Positive
    private Integer expiryDays;

    @Schema(description = "来源快照每箱数量")
    @Positive
    @Digits(integer = 12, fraction = 6)
    private BigDecimal cartonQty;

    @Schema(description = "来源快照每托数量")
    @Positive
    @Digits(integer = 12, fraction = 6)
    private BigDecimal palletQty;

    @Schema(description = "实际可用整箱数（不含整托）")
    @PositiveOrZero
    private Integer cartons;

    @Schema(description = "实际可用整托数")
    @PositiveOrZero
    private Integer pallets;
}
