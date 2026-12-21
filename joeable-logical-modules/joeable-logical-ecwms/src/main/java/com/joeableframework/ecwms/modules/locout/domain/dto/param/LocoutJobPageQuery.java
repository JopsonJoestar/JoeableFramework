package com.joeableframework.ecwms.modules.locout.domain.dto.param;

import com.joeableframework.core.domain.page.PageQuery;
import com.joeableframework.ecwms.common.enums.LocoutTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Getter
@Setter
@Schema(description = "出库作业分页查询")
public class LocoutJobPageQuery extends PageQuery {

    @jakarta.validation.constraints.Pattern(regexp = "ALLOCATE|PICK|REVIEW|LOAD")
    private String pending;

    @Size(max = 80)
    @Schema(description = "出库作业号")
    private String locoutJobNo;

    @Size(max = 32)
    @Schema(description = "出库订单主键")
    private String locoutOrderId;

    @Size(max = 80)
    @Schema(description = "出库订单号")
    private String locoutOrderNo;

    @Size(max = 32)
    @Schema(description = "仓库主键")
    private String warehouseId;

    @Size(max = 32)
    @Schema(description = "委托人主键")
    private String entrusterId;

    @Schema(description = "出库类型")
    private LocoutTypeEnum locoutType;

    @Schema(description = "出库状态数值编码")
    private Integer locoutStatus;

    @Size(max = 100)
    @Schema(description = "客户订单号")
    private String customerOrderNo;

    @Size(max = 32)
    @Schema(description = "供应商主键")
    private String supplierId;

    @Size(max = 50)
    @Schema(description = "车牌号")
    private String vehicleNo;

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
    @Schema(description = "预计发货时间起")
    private LocalDateTime sendingTimeStart;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "预计发货时间止")
    private LocalDateTime sendingTimeEnd;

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

    @Size(max = 32)
    @Schema(description = "承运商主键")
    private String carrierId;

    @Size(max = 255)
    @Schema(description = "平台代码")
    private String platformCode;

    @Size(max = 255)
    @Schema(description = "平台订单号")
    private String platformOrderNo;

    @Size(max = 255)
    @Schema(description = "快递公司")
    private String expressCode;

    @Size(max = 255)
    @Schema(description = "快递单号")
    private String expressNo;

    @Size(max = 255)
    @Schema(description = "收货人")
    private String consigneeName;

    @Size(max = 255)
    @Schema(description = "收货地址")
    private String consigneeAddress;

    @Size(max = 255)
    @Schema(description = "商品条码")
    private String barcode;
}
