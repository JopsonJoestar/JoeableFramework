package com.joeableframework.core.domain.page;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Value
@Schema(description = "分页查询结果")
public class PageResult<T> {

    @Schema(description = "当前页记录")
    List<T> items;

    @Schema(description = "符合查询条件的记录总数", example = "42")
    Long total;

    @JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
    public PageResult(@JsonProperty("items") List<T> items, @JsonProperty("total") long total) {
        this.items = items == null ? null : Collections.unmodifiableList(new ArrayList<>(items));
        this.total = total;
    }
}
