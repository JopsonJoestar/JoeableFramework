package com.joeableframework.ecwms.modules.cost.domain.dto.result;

import com.joeableframework.core.domain.result.AuditResult;
import com.joeableframework.ecwms.common.enums.CostDirectionEnum;
import com.joeableframework.ecwms.common.enums.RentMethodEnum;
import com.joeableframework.ecwms.common.enums.RentStartEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "合同资料")
public class CostContractDetail extends AuditResult {

    @Schema(description = "合同主键")
    private String costContractId;

    @Schema(description = "乐观锁版本")
    private Long version;

    @Schema(description = "合同编号")
    private String contractNo;

    @Schema(description = "合同名称")
    private String contractName;

    @Schema(description = "仓库主键")
    private String warehouseId;

    @Schema(description = "币别代码")
    private String currencyCode;

    @Schema(description = "收支方向")
    private CostDirectionEnum ieTag;

    @Schema(description = "仓库当地生效首日")
    private LocalDate effectiveStartTime;

    @Schema(description = "仓库当地截止日（不含）")
    private LocalDate effectiveEndTime;

    @Schema(description = "是否启用")
    private Boolean enabled;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "委托人主键")
    private String entrusterId;

    @Schema(description = "货主主键")
    private String shipperId;

    @Schema(description = "结算客户主键")
    private String costCustomerId;

    @Schema(description = "支出服务角色")
    private String serviceRole;

    @Schema(description = "每月账期起始日")
    private Integer settlementDay;

    @Schema(description = "免租天数")
    private Integer freeDays;

    @Schema(description = "仓租日计量方式")
    private RentMethodEnum rentMethod;

    @Schema(description = "免租起算方式")
    private RentStartEnum rentStart;

    @Schema(description = "合同版本号")
    private Integer revisionNo;

    @Schema(description = "委托人名称")
    private String entrusterName;

    @Schema(description = "货主名称")
    private String shipperName;

    @Schema(description = "结算客户名称")
    private String costCustomerName;

    @Schema(description = "版本记录")
    private List<CostContractOption> revisions;

    @Schema(description = "仓库名称")
    private String warehouseName;

    @Schema(description = "审核时间")
    private LocalDateTime auditTime;

    @Schema(description = "审核人")
    private String auditId;

    @Schema(description = "合同明细")
    private List<CostContractRateRow> rates;
}
