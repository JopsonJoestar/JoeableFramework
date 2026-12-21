package com.joeableframework.ecwms.modules.analysis.domain.dto.param;

import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.common.enums.WareZoneTypeEnum;
import com.joeableframework.ecwms.modules.stock.domain.dto.param.StockReportQuery.Metric;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
public class AnalysisQuery {
    public enum Period { TODAY, YESTERDAY, WEEK, MONTH, RECENT, PREVIOUS, CUSTOM }
    public enum Group { WAREHOUSE, CLIENT, PRODUCT, CUSTOMER, RATE, STATUS, DAY, WEEK, MONTH, ZONE, EXPIRY }
    public enum Sort { INBOUND, OUTBOUND, RECEIPTS, SHIPMENTS, AGE, WARNING }
    public enum Occupancy { USED, EMPTY, DISABLED }

    @NotBlank @Size(max = 32)
    private String warehouseId;
    @Positive
    private Long cutoff;
    private LocalDate startDate;
    private LocalDate endDate;
    private Period period;
    private Group group;
    private Sort sort;
    private Metric metric;
    @Size(max = 32)
    private String entrusterId;
    @Size(max = 32)
    private String skuId;
    @Size(max = 32)
    private String shipperId;
    @Size(max = 100)
    private String sku;
    private QcStatusEnum qcStatus;
    @Size(max = 32)
    private String wareZoneId;
    private WareZoneTypeEnum wareZoneType;
    private Occupancy occupancy;
    @Size(max = 3)
    private String currencyCode;
    @Size(max = 3)
    private String unit;
    @Min(0)
    private Integer warningDays;
    @Min(0)
    private Integer ageLimit;
    @Min(1) @Max(30)
    private Integer horizon;
    private Boolean unsold;
    @PositiveOrZero
    private BigDecimal minDays;
    @PositiveOrZero
    private BigDecimal maxDays;
    @Min(1)
    private Integer page = 1;
    @Min(1) @Max(200)
    private Integer pageSize = 20;
}
