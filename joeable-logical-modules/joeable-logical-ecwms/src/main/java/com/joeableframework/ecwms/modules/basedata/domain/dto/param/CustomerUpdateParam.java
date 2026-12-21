package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "修改客户")
public class CustomerUpdateParam {

    @NotBlank
    @Size(max = 32)
    @Schema(description = "客户主键")
    private String customerId;

    @NotNull
    @PositiveOrZero
    @Schema(description = "版本号")
    private Long version;

    @NotBlank
    @Size(max = 50)
    @Schema(description = "客户编码")
    private String customerCode;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "客户名称")
    private String customerName;

    @Size(max = 255)
    @Schema(description = "中文全称")
    private String customerNameCn;

    @Size(max = 255)
    @Schema(description = "英文全称")
    private String customerNameEn;

    @Size(max = 255)
    @Schema(description = "助记码")
    private String helpCode;

    @Size(max = 3)
    @Schema(description = "国别代码")
    private String countryCode;

    @Size(max = 20)
    @Schema(description = "邮政编码")
    private String postalCode;

    @Size(max = 500)
    @Schema(description = "地址")
    private String address;

    @Size(max = 32)
    @Schema(description = "上级客户主键")
    private String parentCustomerId;

    @Schema(description = "内部客户")
    private Boolean internal;

    @NotBlank
    @Size(max = 32)
    @Schema(description = "所属组织主键")
    private String sysOrgId;

    @NotEmpty
    @Schema(description = "客户角色")
    private List<@NotNull CustomerTypeEnum> customerTypes;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;

    @Schema(description = "联系人明细")
    private List<@NotNull @Valid CustomerContactParam> contacts;

    @Schema(description = "银行账户明细")
    private List<@NotNull @Valid CustomerBankParam> banks;

    @Schema(description = "合作关系明细")
    private List<@NotNull @Valid CustomerRelationParam> relations;

    @Schema(description = "显式移除的联系人主键")
    private List<@NotBlank @Size(max = 32) String> deletedContactIds;

    @Schema(description = "显式移除的银行账户主键")
    private List<@NotBlank @Size(max = 32) String> deletedBankIds;

    @Schema(description = "显式移除的合作关系主键")
    private List<@NotBlank @Size(max = 32) String> deletedRelationIds;
}
