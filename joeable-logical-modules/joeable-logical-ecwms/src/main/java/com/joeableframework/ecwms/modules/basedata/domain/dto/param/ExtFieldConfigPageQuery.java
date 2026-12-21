package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import com.joeableframework.ecwms.common.enums.DataTypeEnum;
import com.joeableframework.ecwms.common.enums.ExtScopeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "扩展字段分页查询")
public class ExtFieldConfigPageQuery extends PageQuery {

    @Schema(description = "委托人主键")
    @Size(max = 32)
    private String entrusterId;

    @Schema(description = "扩展字段作用域（商品 PRODUCT、入库 INBOUND、出库 OUTBOUND、明细 ITEM、装车 LOAD）")
    private ExtScopeEnum extScope;

    @Schema(description = "扩展属性键")
    @Size(max = 50)
    private String fieldName;

    @Schema(description = "显示名称")
    @Size(max = 100)
    private String displayName;

    @Schema(description = "数据类型")
    private DataTypeEnum dataType;

    @Schema(description = "关键属性是否锁定")
    private Boolean locked;

    @Schema(description = "是否启用")
    private Boolean enabled;
}
