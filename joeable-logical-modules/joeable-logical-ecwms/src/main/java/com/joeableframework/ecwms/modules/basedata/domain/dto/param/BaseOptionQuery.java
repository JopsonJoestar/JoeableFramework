package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import com.joeableframework.ecwms.common.enums.UnitTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "基础资料选择器分页条件")
public class BaseOptionQuery extends PageQuery {

    @Size(max = 200)
    @Schema(description = "名称、编码或条码")
    private String keyword;

    @Size(max = 100)
    @Schema(description = "单个已选值，允许回显已停用项")
    private String value;

    @Schema(description = "单位类型")
    private UnitTypeEnum unitType;

    @Schema(description = "客户角色")
    private CustomerTypeEnum customerType;

    @Size(max = 100)
    @Schema(description = "所属组织")
    private String sysOrgId;

    @Size(max = 100)
    @Schema(description = "仓库 ID")
    private String warehouseId;

    @Size(max = 100)
    @Schema(description = "库区 ID")
    private String wareZoneId;

    @Size(max = 100)
    @Schema(description = "委托人 ID")
    private String entrusterId;

    @Size(max = 100)
    @Schema(description = "商品主单位")
    private String mainUnit;

    @Schema(description = "按单位 ID 选择")
    private Boolean byId;

    @Schema(description = "仅列出基准单位")
    private Boolean baseOnly;
}
