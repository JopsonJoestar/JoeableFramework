package com.joeableframework.ecwms.modules.locin.domain.dto.param;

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

@Getter
@Setter
@Schema(description = "同一收货属性下的一种品质")
public class ReceiveItemParam {

    @Schema(description = "作业任务主键")
    @NotBlank
    @Size(max = 32)
    private String locinJobTaskItemId;

    @Schema(description = "实际品质")
    @NotNull
    private QcStatusEnum qcStatus;

    @Schema(description = "主单位实收数量")
    @NotNull
    @Positive
    @Digits(integer = 12, fraction = 6)
    private BigDecimal qty;

    @Schema(description = "实收折算件数")
    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    private BigDecimal piece;

    @Schema(description = "实测体积")
    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    private BigDecimal volume;

    @Schema(description = "实测净重")
    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    private BigDecimal netWeight;

    @Schema(description = "实测毛重")
    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    private BigDecimal grossWeight;

    @Schema(description = "占用面积")
    @PositiveOrZero
    @Digits(integer = 12, fraction = 6)
    private BigDecimal area;

    @Schema(description = "实物托盘号")
    @Size(max = 50)
    private String palletNo;

    @Schema(description = "实际批号")
    @Size(max = 50)
    private String batchNo;

    @Schema(description = "生产日期")
    private LocalDate productionDate;

    @Schema(description = "到期日期")
    private LocalDate expiryDate;

    @Schema(description = "实际原产地")
    @Size(min = 3, max = 3)
    private String countryCode;
}
