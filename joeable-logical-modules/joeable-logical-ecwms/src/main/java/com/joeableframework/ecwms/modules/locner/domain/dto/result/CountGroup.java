package com.joeableframework.ecwms.modules.locner.domain.dto.result;

import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

@Getter
@Setter
@Schema(description = "现场盘点分组")
public class CountGroup {

    @Schema(description = "盘点组主键")
    private String countGroupId;

    @Schema(description = "库位主键")
    private String wareBinId;

    @Schema(description = "库位码")
    private String wareBinCode;

    @Schema(description = "商品主键")
    private String skuId;

    @Schema(description = "商品编码")
    private String skuCode;

    @Schema(description = "商品名称")
    private String skuName;

    @Schema(description = "货主名称")
    private String shipperName;

    @Schema(description = "委托人名称")
    private String entrusterName;

    @Schema(description = "包装名")
    private String packName;

    @Schema(description = "实物托盘号")
    private String palletNo;

    @Schema(description = "批次号")
    private String batchNo;

    @Schema(description = "生产日期")
    private LocalDate productionDate;

    @Schema(description = "到期日期")
    private LocalDate expiryDate;

    @Schema(description = "品质")
    private QcStatusEnum qcStatus;

    @Schema(description = "主单位")
    private String qtyUnit;

    @Schema(description = "账面总量")
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal stockQty;

    @Schema(description = "实盘总量")
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal groupQty;

    @Schema(description = "当前轮次")
    private Integer roundNo;

    @Schema(description = "扫描包装换算量")
    @JsonSerialize(using = ToStringSerializer.class)
    private BigDecimal scanQty;

    @Schema(description = "盘点人")
    private String countId;

    @Schema(description = "实盘时间")
    private LocalDateTime countTime;

    @Schema(description = "审核原因")
    private String remark;

    @Schema(description = "来源分摊明细")
    private List<CountSource> sources;
}
