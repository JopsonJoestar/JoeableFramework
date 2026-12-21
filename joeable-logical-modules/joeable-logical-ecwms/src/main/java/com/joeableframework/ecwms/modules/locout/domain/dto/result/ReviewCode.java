package com.joeableframework.ecwms.modules.locout.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Schema(description = "本作业复核可扫描的包装条码")
public class ReviewCode {

    @Schema(description = "拣货行主键")
    private String locoutJobPickItemId;

    @Schema(description = "商品条码")
    private String barcode;

    @Schema(description = "单次扫码折合主数量")
    private BigDecimal qty;
}
