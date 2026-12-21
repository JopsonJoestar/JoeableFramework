package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import com.joeableframework.core.domain.result.AuditResult;
import com.joeableframework.ecwms.common.enums.DataTypeEnum;
import com.joeableframework.ecwms.common.enums.ExtControlEnum;
import com.joeableframework.ecwms.common.enums.ExtScopeEnum;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.ExtFieldOption;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "扩展字段数据")
public class ExtFieldConfigRow extends AuditResult {

    @Schema(description = "扩展字段配置主键")
    private String extFieldConfigId;

    @Schema(description = "委托人主键")
    private String entrusterId;

    @Schema(description = "扩展字段作用域（商品 PRODUCT、入库 INBOUND、出库 OUTBOUND、明细 ITEM、装车 LOAD）")
    private ExtScopeEnum extScope;

    @Schema(description = "扩展属性键")
    private String fieldName;

    @Schema(description = "显示名称")
    private String displayName;

    @Schema(description = "数据类型")
    private DataTypeEnum dataType;

    @Schema(description = "控件类型")
    private ExtControlEnum controlType;

    @Schema(description = "是否必填")
    private Boolean required;

    @Schema(description = "表单是否显示")
    private Boolean formVisible;

    @Schema(description = "详情是否显示")
    private Boolean detailVisible;

    @Schema(description = "查询是否显示")
    private Boolean queryVisible;

    @Schema(description = "列表是否显示")
    private Boolean listVisible;

    @Schema(description = "关键属性是否锁定")
    private Boolean locked;

    @Schema(description = "排序号")
    private Integer sortNo;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "乐观锁版本号")
    private Long version;

    @Schema(description = "委托人名称")
    private String entrusterName;

    @Schema(description = "下拉及单选选项")
    private List<@Valid @NotNull ExtFieldOption> options;
}
