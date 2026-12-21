package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import com.joeableframework.core.domain.result.AuditResult;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "客户资料")
public class CustomerDetail extends AuditResult {

    @Schema(description = "客户主键")
    private String customerId;

    @Schema(description = "版本号")
    private Long version;

    @Schema(description = "客户编码")
    private String customerCode;

    @Schema(description = "客户名称")
    private String customerName;

    @Schema(description = "中文全称")
    private String customerNameCn;

    @Schema(description = "英文全称")
    private String customerNameEn;

    @Schema(description = "助记码")
    private String helpCode;

    @Schema(description = "国别代码")
    private String countryCode;

    @Schema(description = "邮政编码")
    private String postalCode;

    @Schema(description = "地址")
    private String address;

    @Schema(description = "上级客户主键")
    private String parentCustomerId;

    @Schema(description = "内部客户")
    private Boolean internal;

    @Schema(description = "所属组织主键")
    private String sysOrgId;

    @Schema(description = "客户角色")
    private List<CustomerTypeEnum> customerTypes;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "联系人明细")
    private List<CustomerContactRow> contacts;

    @Schema(description = "银行账户明细")
    private List<CustomerBankRow> banks;

    @Schema(description = "合作关系明细")
    private List<CustomerRelationRow> relations;
}
