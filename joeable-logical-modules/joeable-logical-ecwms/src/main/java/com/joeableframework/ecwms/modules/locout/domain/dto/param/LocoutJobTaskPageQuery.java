package com.joeableframework.ecwms.modules.locout.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "作业任务分页查询")
public class LocoutJobTaskPageQuery extends PageQuery {

    @jakarta.validation.constraints.Pattern(regexp = "ALLOCATE")
    private String pending;

    @Size(max = 32)
    @Schema(description = "仓库主键")
    private String warehouseId;

    @Size(max = 32)
    @Schema(description = "作业单主键")
    private String locoutJobId;

    @Size(max = 80)
    @Schema(description = "作业单号")
    private String locoutJobNo;

    @Size(max = 32)
    @Schema(description = "委托人")
    private String entrusterId;

    @Size(max = 32)
    @Schema(description = "货主")
    private String shipperId;

    @Schema(description = "任务状态")
    private Integer locoutStatus;

    @Size(max = 50)
    @Schema(description = "批次号")
    private String batchNo;

    @Size(max = 50)
    @Schema(description = "托盘号")
    private String palletNo;

    @Size(max = 255)
    @Schema(description = "商品代码或名称")
    private String skuKeyword;
}
