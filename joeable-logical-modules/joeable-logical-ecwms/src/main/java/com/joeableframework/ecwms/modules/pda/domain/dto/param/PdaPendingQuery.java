package com.joeableframework.ecwms.modules.pda.domain.dto.param;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "手持端按商品或实物托盘定位待上架库存")
public class PdaPendingQuery {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "作业主键")
    private String locinJobId;

    @Size(max = 100)
    @Schema(description = "商品包装条码")
    private String barcode;

    @Size(max = 50)
    @Schema(description = "实物托盘号")
    private String palletNo;
}
