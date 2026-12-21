package com.joeableframework.ecwms.modules.locout.domain.dto.param;

import com.joeableframework.ecwms.common.enums.LoadSelectionEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@Schema(description = "装车资料")
public class LoadConfirmParam {

    @Schema(description = "仓库主键")
    @NotBlank @Size(max = 32)
    private String warehouseId;

    @Schema(description = "业务执行键")
    @NotBlank @Size(max = 64)
    private String eventKey;

    @Schema(description = "装车单主键")
    private String locoutLoadId;

    @Schema(description = "版本号")
    private Long version;

    @Schema(description = "挑选方式")
    @NotNull
    private LoadSelectionEnum selectionMode;

    @Schema(description = "车牌号")
    @Size(max = 50)
    private String vehicleNo;

    @Schema(description = "装车时间")
    private LocalDateTime loadTime;

    @Schema(description = "所选作业或复核明细")
    @NotEmpty
    private List<@NotNull @Valid LoadLineParam> items;

    @Schema(description = "备注")
    @Size(max = 500)
    private String remark;
}
