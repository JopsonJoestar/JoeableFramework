package com.joeableframework.ecwms.modules.locner.domain.dto.param;

import com.joeableframework.ecwms.common.enums.LocnerCountMethodEnum;
import com.joeableframework.ecwms.common.enums.LocnerCountTypeEnum;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "编辑盘点单")
public class LocnerCountUpdateParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "盘点单主键")
    private String locnerCountId;

    @NotNull
    @Schema(description = "版本")
    private Long version;

    @NotBlank
    @Size(max = 32)
    @Schema(description = "仓库主键")
    private String warehouseId;

    @NotNull
    @Schema(description = "盘点类型")
    private LocnerCountTypeEnum locnerCountType;

    @NotNull
    @Schema(description = "盘点方法")
    private LocnerCountMethodEnum locnerCountMethod;

    @NotNull
    @Schema(description = "冻结盘点范围")
    private Boolean freezeScope;

    @Size(max = 32)
    @Schema(description = "库区主键")
    private String wareZoneId;

    @Size(max = 32)
    @Schema(description = "库位主键")
    private String wareBinId;

    @Size(max = 32)
    @Schema(description = "委托人主键")
    private String entrusterId;

    @Size(max = 32)
    @Schema(description = "货主主键")
    private String shipperId;

    @Size(max = 32)
    @Schema(description = "供应商主键")
    private String supplierId;

    @Size(max = 32)
    @Schema(description = "商品主键")
    private String skuId;

    @Size(max = 50)
    @Schema(description = "实物托盘号")
    private String palletNo;

    @Size(max = 50)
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

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;
}
