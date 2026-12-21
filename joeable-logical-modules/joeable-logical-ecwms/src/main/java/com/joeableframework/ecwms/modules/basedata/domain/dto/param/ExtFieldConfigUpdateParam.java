package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import com.joeableframework.ecwms.common.enums.DataTypeEnum;
import com.joeableframework.ecwms.common.enums.ExtControlEnum;
import com.joeableframework.ecwms.common.enums.ExtScopeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "修改扩展字段")
public class ExtFieldConfigUpdateParam {

    @Schema(description = "扩展字段配置主键")
    @NotBlank
    @Size(max = 32)
    private String extFieldConfigId;

    @Schema(description = "乐观锁版本号")
    @NotNull
    private Long version;

    @Schema(description = "委托人主键")
    @NotBlank
    @Size(max = 32)
    private String entrusterId;

    @Schema(description = "扩展字段作用域（商品 PRODUCT、入库 INBOUND、出库 OUTBOUND、明细 ITEM、装车 LOAD）")
    @NotNull
    private ExtScopeEnum extScope;

    @Schema(description = "扩展属性键")
    @NotBlank
    @Size(max = 50)
    @Pattern(regexp = "[A-Za-z][A-Za-z0-9_]*", message = "属性键需以字母开头，后续仅可填写字母、数字或下划线")
    private String fieldName;

    @Schema(description = "显示名称")
    @NotBlank
    @Size(max = 100)
    private String displayName;

    @Schema(description = "数据类型")
    @NotNull
    private DataTypeEnum dataType;

    @Schema(description = "控件类型")
    @NotNull
    private ExtControlEnum controlType;

    @Schema(description = "是否必填")
    @NotNull
    private Boolean required;

    @Schema(description = "表单是否显示")
    @NotNull
    private Boolean formVisible;

    @Schema(description = "详情是否显示")
    @NotNull
    private Boolean detailVisible;

    @Schema(description = "查询是否显示")
    @NotNull
    private Boolean queryVisible;

    @Schema(description = "列表是否显示")
    @NotNull
    private Boolean listVisible;

    @Schema(description = "排序号")
    @NotNull
    private Integer sortNo;

    @Schema(description = "备注")
    @Size(max = 500)
    private String remark;

    @Schema(description = "下拉及单选选项")
    private List<@Valid @NotNull ExtFieldOption> options;
}
