package com.joeableframework.ecwms.modules.basedata.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Schema(description = "客户分页查询")
public class CustomerPageQuery extends PageQuery {

    @Size(max = 50)
    @Schema(description = "客户编码")
    private String customerCode;

    @Size(max = 100)
    @Schema(description = "客户名称")
    private String customerName;

    @Schema(description = "客户角色")
    private CustomerTypeEnum customerType;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Size(max = 32)
    @Schema(description = "所属组织主键")
    private String sysOrgId;

    @Size(max = 32)
    @Schema(description = "上级客户主键")
    private String parentCustomerId;

    @Size(max = 3)
    @Schema(description = "国别代码")
    private String countryCode;

    @Schema(description = "内部客户")
    private Boolean internal;

    @Size(max = 255)
    @Schema(description = "助记码")
    private String helpCode;

    @Schema(description = "创建日期起")
    private LocalDate createStart;

    @Schema(description = "创建日期止")
    private LocalDate createEnd;
}
