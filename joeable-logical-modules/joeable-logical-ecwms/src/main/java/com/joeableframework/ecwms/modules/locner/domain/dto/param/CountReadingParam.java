package com.joeableframework.ecwms.modules.locner.domain.dto.param;

import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "实盘录入或补录账外实物")
public class CountReadingParam {

    @Size(max = 32)
    @Schema(description = "盘点组主键（补录时留空）")
    private String countGroupId;

    @NotNull
    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    @Schema(description = "现场实盘主数量")
    private BigDecimal qty;

    @Size(max = 32)
    @Schema(description = "补录库位主键")
    private String wareBinId;

    @Size(max = 32)
    @Schema(description = "补录商品主键")
    private String skuId;

    @Size(max = 32)
    @Schema(description = "补录包装主键")
    private String packId;

    @Size(max = 32)
    @Schema(description = "补录货主主键")
    private String shipperId;

    @Size(max = 32)
    @Schema(description = "补录供应商主键")
    private String supplierId;

    @Size(max = 50)
    @Schema(description = "实物托盘号")
    private String palletNo;

    @Size(max = 50)
    @Schema(description = "批次号")
    private String batchNo;

    @Schema(description = "品质")
    private QcStatusEnum qcStatus;

    @Schema(description = "生产日期")
    private LocalDate productionDate;

    @Schema(description = "到期日期")
    private LocalDate expiryDate;
}
