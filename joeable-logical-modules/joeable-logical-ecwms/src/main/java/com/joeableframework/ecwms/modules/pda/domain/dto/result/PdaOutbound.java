package com.joeableframework.ecwms.modules.pda.domain.dto.result;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Value;

@Value
@Schema(description = "手持出库作业或波次的执行数据")
public class PdaOutbound {

    @Schema(description = "作业或波次主键")
    String id;

    @Schema(description = "作业号或波次号")
    String number;

    @Schema(description = "当前版本")
    Long version;

    @Schema(description = "仓库业务时区")
    String timeZone;

    @Schema(description = "委托人")
    String entrusterName;

    @Schema(description = "快递公司")
    String expressCode;

    @Schema(description = "快递单号")
    String expressNo;

    @Schema(description = "快递三段码")
    String expressSortingCode;

    @Schema(description = "执行明细")
    List<PdaOutboundLine> items;

    @Schema(description = "当前环节已执行记录")
    List<PdaOutboundRecord> records;
}
