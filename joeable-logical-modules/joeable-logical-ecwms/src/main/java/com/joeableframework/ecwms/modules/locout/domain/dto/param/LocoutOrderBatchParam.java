package com.joeableframework.ecwms.modules.locout.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "出库订单批量操作")
public class LocoutOrderBatchParam {

    @NotEmpty
    @Schema(description = "已勾选单据及版本")
    private List<@Valid @NotNull LocoutOrderActionParam> items;
}
