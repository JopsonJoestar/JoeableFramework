package com.joeableframework.ecwms.modules.analysis.domain.dto.result;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/** 聚合结果。单位、维度与指标一起返回，缺失计量不作为零值使用。 */
@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AnalysisRow {
    private String label;
    private String node;
    private String unit;
    private String unitName;
    private String unitNameEn;
    @com.fasterxml.jackson.annotation.JsonIgnore
    private Long matchingRows;
    private Long totalJobs;
    private Long totalProducts;
    private String skuId;
    private String skuCode;
    private String skuName;
    private String entrusterId;
    private String entrusterName;
    private String shipperId;
    private String shipperName;
    private String quality;
    private String zoneType;
    private String zoneId;
    private String binCode;
    private String status;
    private Boolean previous;
    private String metric;
    private Long moves;
    private Long reviews;
    private BigDecimal confirmedIncome;
    private Long jobs;
    private Long actions;
    private Long lines;
    private Long products;
    private Long loads;
    private Long clients;
    private Long batches;
    private Long pallets;
    private Long origins;
    private Long bins;
    private Long occupied;
    private Long disabled;
    private Long receipts;
    private Long shipments;
    private BigDecimal amount;
    private BigDecimal inbound;
    private BigDecimal outbound;
    private BigDecimal opening;
    private BigDecimal closing;
    private BigDecimal gain;
    private BigDecimal loss;
    private BigDecimal average;
    private BigDecimal turnover;
    private BigDecimal days;
    private BigDecimal stockQty;
    private BigDecimal availableQty;
    private BigDecimal frozenQty;
    private BigDecimal usedQty;
    private BigDecimal receivingQty;
    private BigDecimal reviewQty;
    private BigDecimal defectiveQty;
    private BigDecimal averageAge;
    private BigDecimal oldQty;
    private BigDecimal bucket0;
    private BigDecimal bucket1;
    private BigDecimal bucket2;
    private BigDecimal bucket3;
    private BigDecimal bucket4;
    private BigDecimal bucket5;
    private BigDecimal share;
    private BigDecimal income;
    private BigDecimal expense;
    private BigDecimal difference;
    private BigDecimal confirmed;
    private BigDecimal pending;
    private BigDecimal disputed;
    private BigDecimal adjustment;
    private Boolean inconsistent;
    private Boolean missingMeasure;
}
