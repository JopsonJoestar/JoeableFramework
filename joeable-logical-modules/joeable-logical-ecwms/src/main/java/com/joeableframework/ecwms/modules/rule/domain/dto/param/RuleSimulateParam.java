package com.joeableframework.ecwms.modules.rule.domain.dto.param;

import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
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
import java.util.List;

@Getter
@Setter
@Schema(description = "无副作用规则试算，未提供草稿时按范围自动匹配")
public class RuleSimulateParam {

    @Schema(description = "指定规则（包括未保存配置）")
    @Valid
    private RuleCreateParam draft;

    @Schema(description = "仓库")
    @NotBlank
    @Size(max = 32)
    private String warehouseId;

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

    @Schema(description = "需求主数量")
    @Positive
    @Digits(integer = 12, fraction = 6)
    private BigDecimal qty;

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

    @Schema(description = "总占地面积（商品单位）")
    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    private BigDecimal area;

    @Schema(description = "库位实际或待上架占用")
    @Size(max = 3000)
    private List<@NotNull @Valid BinOccupancy> occupancies;

    @Schema(description = "模拟库存来源")
    @Size(max = 1000)
    private List<@NotNull @Valid StockSample> stocks;

    @Schema(description = "模拟订单")
    @Size(max = 2000)
    private List<@NotNull @Valid OrderSample> orders;
}
