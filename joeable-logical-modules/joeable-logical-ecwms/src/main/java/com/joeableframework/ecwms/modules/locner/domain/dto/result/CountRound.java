package com.joeableframework.ecwms.modules.locner.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "原始实盘和复盘历史")
public class CountRound {

    @Schema(description = "存档单号")
    private String locnerCountNo;

    @Schema(description = "历史组明细")
    private List<CountGroup> groups;
}
