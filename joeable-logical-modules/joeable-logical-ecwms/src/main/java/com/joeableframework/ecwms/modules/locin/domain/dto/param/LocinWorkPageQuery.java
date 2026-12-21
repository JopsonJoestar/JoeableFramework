package com.joeableframework.ecwms.modules.locin.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "手持端作业筛选")
public class LocinWorkPageQuery extends PageQuery {

    @Schema(description = "仓库主键")
    @NotBlank
    @Size(max = 32)
    private String warehouseId;

    @Schema(description = "作业单号或客户单号")
    @Size(max = 100)
    private String keyword;

    @Schema(description = "待收货或待上架")
    @Pattern(regexp = "RECEIVE|PUTAWAY")
    private String type;
}
