package com.joeableframework.core.domain.page;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "分页查询参数")
public class PageQuery {

    @NotNull
    @Min(1)
    @Schema(description = "页码，从 1 开始")
    private Integer page;

    @NotNull
    @Min(1)
    @Schema(description = "每页记录数")
    private Integer pageSize;
}
