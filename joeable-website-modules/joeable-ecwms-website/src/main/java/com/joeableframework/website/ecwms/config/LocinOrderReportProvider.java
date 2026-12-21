package com.joeableframework.website.ecwms.config;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.modules.designer.data.ReportBuiltinTemplate;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Unit;
import com.joeableframework.ecwms.modules.basedata.service.IUnitService;
import com.joeableframework.admin.modules.designer.data.ReportDataProvider;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.LocinTotals;
import com.joeableframework.ecwms.modules.locin.facade.ILocinOrderFacade;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class LocinOrderReportProvider implements ReportDataProvider {
    private static final String CODE = "ecwms.locinOrder";
    private static final String ORDER_ID = "locinOrderId";
    private final ILocinOrderFacade orders;
    private final IUnitService units;

    public LocinOrderReportProvider(ILocinOrderFacade orders, IUnitService units) {
        this.orders = orders;
        this.units = units;
    }

    @Bean
    static ReportBuiltinTemplate locinOrderTemplate() {
        return new ReportBuiltinTemplate("ECWMS_LOCIN_ORDER", "入库订单", "ECWMS_LOCIN_ORDER.zip", CODE);
    }

    @Override public String code() { return CODE; }
    @Override public String label() { return "入库订单"; }
    @Override public String permission() { return "Ecwms:Locin:Order:Print"; }

    @Override
    public List<ReportDefinition.Field> fields() {
        return List.of(
                field("locinOrderNo", "入库订单号", "STRING"),
                field("customerOrderNo", "客户单号", "STRING"),
                field("warehouseName", "仓库", "STRING"),
                field("entrusterName", "委托人", "STRING"),
                field("supplierName", "供应商", "STRING"),
                field("arrivingTime", "预计到货时间", "DATETIME"),
                field("remark", "备注", "STRING"),
                field("lineNo", "行号", "INTEGER"),
                field("skuCode", "商品编码", "STRING"),
                field("skuName", "商品名称", "STRING"),
                field("skuSpec", "规格", "STRING"),
                field("batchNo", "批次号", "STRING"),
                field("orderQty", "订单数量", "DECIMAL"),
                field("qtyUnit", "单位", "STRING"),
                field("unitTotal", "分单位合计", "DECIMAL"),
                field("qtyUnitName", "单位名称", "STRING")
        );
    }

    private static ReportDefinition.Field field(String code, String name, String type) {
        var field = new ReportDefinition.Field();
        field.setFieldCode(code);
        field.setFieldName(name);
        field.setDataType(type);
        return field;
    }

    @Override
    public List<ReportDefinition.Param> parameters() {
        var orderId = new ReportDefinition.Param();
        orderId.setParamCode(ORDER_ID);
        orderId.setParamName("入库订单主键");
        orderId.setRequired(true);
        orderId.setQueryVisible(true);
        return List.of(orderId);
    }

    @Override
    public void checkSnapshotAccess(Map<String, Object> parameters) {
        orders.doCheckPrint((String) parameters.get(ORDER_ID));
    }

    @Override
    public List<String> businessActions(Map<String, Object> parameters) {
        checkSnapshotAccess(parameters);
        return List.of(Action.PREVIEW.name(), Action.PRINT.name());
    }

    @Override
    public Object query(Map<String, Object> parameters) {
        var order = orders.doPrint((String) parameters.get(ORDER_ID));
        Map<String, BigDecimal> totals = order.getTotals().stream()
                .collect(Collectors.toMap(LocinTotals::getUnit, LocinTotals::getOrderQty));
        if (totals.isEmpty()) return List.of();
        Map<String, String> unitNames = units.list(Wrappers.<Unit>lambdaQuery().in(Unit::getUnitCode, totals.keySet()))
                .stream().collect(Collectors.toMap(Unit::getUnitCode, Unit::getUnitName));
        return order.getItems().stream().map(item -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("locinOrderNo", order.getLocinOrderNo());
            row.put("customerOrderNo", order.getCustomerOrderNo());
            row.put("warehouseName", order.getWarehouseName());
            row.put("entrusterName", order.getEntrusterName());
            row.put("supplierName", order.getSupplierName());
            row.put("arrivingTime", order.getArrivingTime());
            row.put("remark", order.getRemark());
            row.put("lineNo", item.getLineNo());
            row.put("skuCode", item.getSkuCode());
            row.put("skuName", item.getSkuName());
            row.put("skuSpec", item.getSkuSpec());
            row.put("batchNo", item.getBatchNo());
            row.put("orderQty", item.getOrderQty());
            row.put("qtyUnit", item.getQtyUnit());
            row.put("qtyUnitName", unitNames.getOrDefault(item.getQtyUnit(), item.getQtyUnit()));
            row.put("unitTotal", totals.get(item.getQtyUnit()));
            return row;
        }).toList();
    }
}
