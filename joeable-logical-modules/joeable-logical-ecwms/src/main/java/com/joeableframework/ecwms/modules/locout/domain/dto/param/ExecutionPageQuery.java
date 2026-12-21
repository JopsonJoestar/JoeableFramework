package com.joeableframework.ecwms.modules.locout.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "出库执行查询")
public class ExecutionPageQuery extends PageQuery {

    private Boolean exceptionOnly;

    @Schema(description = "仓库主键")
    @NotBlank @Size(max = 32)
    private String warehouseId;

    @Schema(description = "单号或商品搜索")
    @Size(max = 100)
    private String keyword;

    @Schema(description = "作业单主键")
    private String locoutJobId;

    @Schema(description = "波次主键")
    private String locoutJobWaveId;

    @Schema(description = "状态码")
    private Integer status;

    @Schema(description = "按作业单挑选时批量读取这些作业的完整待装明细")
    @Size(max = 100)
    private List<@NotBlank @Size(max = 32) String> locoutJobIds;
}
