package com.joeableframework.ecwms.modules.locin.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import com.joeableframework.ecwms.common.enums.LocinTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

@Getter
@Setter
@Schema(description = "入库作业分页查询")
public class LocinJobPageQuery extends PageQuery {

    @jakarta.validation.constraints.Pattern(regexp = "RECEIVE|PUTAWAY")
    private String pending;

    @Size(max = 80)
    @Schema(description = "入库作业号")
    private String locinJobNo;

    @Size(max = 32)
    @Schema(description = "入库订单主键")
    private String locinOrderId;

    @Size(max = 80)
    @Schema(description = "入库订单号")
    private String locinOrderNo;

    @Size(max = 32)
    @Schema(description = "仓库主键")
    private String warehouseId;

    @Size(max = 32)
    @Schema(description = "委托人主键")
    private String entrusterId;

    @Schema(description = "入库类型")
    private LocinTypeEnum locinType;

    @Schema(description = "入库状态数值编码", allowableValues = {"-100", "0", "10", "15", "20", "35", "40", "55", "60"})
    private Integer locinStatus;

    @Size(max = 100)
    @Schema(description = "客户订单号")
    private String customerOrderNo;

    @Size(max = 32)
    @Schema(description = "供应商主键")
    private String supplierId;

    @Size(max = 50)
    @Schema(description = "车牌号")
    private String vehicleNo;

    @Size(max = 100)
    @Schema(description = "提单号")
    private String billNo;

    @Size(max = 100)
    @Schema(description = "集装箱号")
    private String containerNo;

    @Schema(description = "是否保税")
    private Boolean bonded;

    @Size(max = 32)
    @Schema(description = "货主主键")
    private String shipperId;

    @Size(max = 50)
    @Schema(description = "托盘号")
    private String palletNo;

    @Size(max = 50)
    @Schema(description = "批次号")
    private String batchNo;

    @Size(max = 255)
    @Schema(description = "商品编码或名称")
    private String skuKeyword;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "预计到达时间起")
    private LocalDateTime arrivingTimeStart;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "预计到达时间止")
    private LocalDateTime arrivingTimeEnd;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建时间起")
    private LocalDateTime createTimeStart;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建时间止")
    private LocalDateTime createTimeEnd;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "审核时间起")
    private LocalDateTime auditTimeStart;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "审核时间止")
    private LocalDateTime auditTimeEnd;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "实际到货时间起")
    private LocalDateTime arrivedTimeStart;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "实际到货时间止")
    private LocalDateTime arrivedTimeEnd;
}
