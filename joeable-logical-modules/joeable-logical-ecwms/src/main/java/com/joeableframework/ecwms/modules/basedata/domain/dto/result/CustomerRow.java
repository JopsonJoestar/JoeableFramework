package com.joeableframework.ecwms.modules.basedata.domain.dto.result;

import com.joeableframework.core.domain.result.AuditResult;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Schema(description = "客户信息")
public class CustomerRow extends AuditResult {

    @Schema(description = "客户主键")
    private String customerId;

    @Schema(description = "版本号")
    private Long version;

    @Schema(description = "客户编码")
    private String customerCode;

    @Schema(description = "客户名称")
    private String customerName;

    @Schema(description = "客户角色")
    private List<CustomerTypeEnum> customerTypes;

    @Schema(description = "国别代码")
    private String countryCode;

    @Schema(description = "内部客户")
    private Boolean internal;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "助记码")
    private String helpCode;
}
