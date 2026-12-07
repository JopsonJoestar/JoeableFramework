package com.joeableframework.core.page;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "分页查询结果")
public record PageResult<T>(
        @Schema(description = "当前页记录") List<T> items,
        @Schema(description = "符合查询条件的记录总数") long total) {
}
