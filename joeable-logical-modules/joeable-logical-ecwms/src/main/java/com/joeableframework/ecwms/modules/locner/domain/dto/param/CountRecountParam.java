package com.joeableframework.ecwms.modules.locner.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "重新核对库存")
public class CountRecountParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "盘点单主键")
    private String locnerCountId;

    @NotNull
    @Schema(description = "版本")
    private Long version;

    @Schema(description = "指定复盘分组")
    private List<String> countGroupIds;
}
