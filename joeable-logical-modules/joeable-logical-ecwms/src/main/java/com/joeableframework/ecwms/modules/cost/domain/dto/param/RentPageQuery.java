package com.joeableframework.ecwms.modules.cost.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Schema(description = "仓租历史查询")
public class RentPageQuery extends PageQuery {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "合同主键")
    private String costContractId;

    @NotNull
    @Schema(description = "账期内任意日期")
    private LocalDate date;

    @Schema(description = "是否返回全部历史版本")
    private Boolean history;
}
