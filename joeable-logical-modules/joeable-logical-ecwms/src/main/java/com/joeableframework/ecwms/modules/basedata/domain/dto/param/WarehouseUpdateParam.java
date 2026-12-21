package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "修改仓库")
public class WarehouseUpdateParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "仓库主键")
    private String warehouseId;

    @NotNull
    @PositiveOrZero
    @Schema(description = "版本号")
    private Long version;

    @NotBlank
    @Size(max = 50)
    @Schema(description = "仓库编码")
    private String warehouseCode;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "仓库名称")
    private String warehouseName;

    @NotBlank
    @Size(max = 32)
    @Schema(description = "所属组织主键")
    private String sysOrgId;

    @Size(max = 50)
    @Schema(description = "备案代码")
    private String recordCode;

    @Size(max = 100)
    @Schema(description = "海关账册号")
    private String customsEmsNo;

    @NotBlank
    @Size(max = 64)
    @Schema(description = "业务时区")
    private String timeZone;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;

    @Schema(description = "本次新增、修改或移除的服务委托人")
    private List<@NotNull @Valid WarehouseEntrusterParam> entrusters;
}
