package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "独立维护合作关系")
public class CustomerRelationSaveParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "客户主键")
    private String customerId;

    @NotNull
    @PositiveOrZero
    @Schema(description = "版本号")
    private Long version;

    @Schema(description = "合作关系明细")
    private List<@NotNull @Valid CustomerRelationParam> relations;

    @Schema(description = "显式移除的合作关系主键")
    private List<@NotBlank @Size(max = 32) String> deletedRelationIds;
}
