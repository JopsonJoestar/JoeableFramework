package com.joeableframework.website.ecwms.config;

import com.joeableframework.admin.modules.designer.application.ReportFiles;
import com.joeableframework.admin.modules.designer.application.ReportFonts;
import com.joeableframework.admin.modules.designer.application.ReportTemplateCatalog;
import com.joeableframework.admin.modules.designer.application.ReportTemplatePackages;
import com.joeableframework.admin.modules.designer.engine.ReportDefinitionValidator;
import com.joeableframework.admin.modules.designer.engine.ReportEngine;
import com.joeableframework.admin.modules.designer.engine.ReportExpressions;
import com.joeableframework.ecwms.modules.locin.facade.ILocinOrderFacade;
import com.joeableframework.ecwms.modules.basedata.service.IUnitService;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class LocinOrderReportTest {
    @Test
    void expandsBundledOrderWithBarcodeAndOneSubtotalPerUnit() {
        var expressions = new ReportExpressions();
        var validator = new ReportDefinitionValidator(expressions);
        var packages = new ReportTemplatePackages(new ReportFiles(null, null, null), new ReportFonts(""), validator);
        var catalog = new ReportTemplateCatalog(packages, new DefaultResourceLoader(),
                List.of(LocinOrderReportProvider.locinOrderTemplate()));
        var definition = catalog.read(catalog.entry("ECWMS_LOCIN_ORDER")).definition();
        var dataset = definition.getDatasets().getFirst();
        var provider = new LocinOrderReportProvider(mock(ILocinOrderFacade.class), mock(IUnitService.class));
        assertThat(dataset.getProviderCode()).isEqualTo(provider.code());
        assertThat(dataset.getFields()).usingRecursiveFieldByFieldElementComparatorIgnoringFields("sysReportDatasetFieldId")
                .containsExactlyElementsOf(provider.fields());
        var data = List.of(item(1, "箱", "2.12", "6.12"), item(2, "件", "3", "3"), item(3, "箱", "4", "6.12"));
        var sheet = new ReportEngine(expressions, validator)
                .expand("run", definition, Map.of(dataset.getSysReportDatasetId(), data), Map.of()).sheets().getFirst();
        assertThat(sheet.getLayers().getFirst().getImage()).startsWith("data:image/png;base64,");
        assertThat(sheet.getCells().stream().map(cell -> cell.getValue().toString()).toList())
                .contains("IN-001", "上海仓", "示例委托人", "商品1", "商品2", "商品3", "6.12")
                .containsOnlyOnce("6.12").containsSubsequence("分单位合计", "6.12", "箱");
    }

    private Map<String, Object> item(int line, String unit, String qty, String total) {
        return Map.of("locinOrderNo", "IN-001", "warehouseName", "上海仓", "entrusterName", "示例委托人",
                "lineNo", line, "skuName", "商品" + line, "orderQty", new BigDecimal(qty),
                "qtyUnit", unit, "qtyUnitName", unit, "unitTotal", new BigDecimal(total));
    }

    @Test
    void businessEntryChecksCurrentVisibilityAndForbidsExport() {
        var orders = mock(ILocinOrderFacade.class);
        var provider = new LocinOrderReportProvider(orders, mock(IUnitService.class));
        assertThat(provider.businessActions(Map.of("locinOrderId", "order"))).containsExactly("PREVIEW", "PRINT");
        verify(orders).doCheckPrint("order");
        verifyNoMoreInteractions(orders);
    }
}
