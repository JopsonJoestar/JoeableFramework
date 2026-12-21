package com.joeableframework.ecwms.modules.locin.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuCatalogQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.ExtFieldConfigRow;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuCatalogDetail;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderActionParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderAuditParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderCreateParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderPageQuery;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinOrderUpdateParam;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.LocinOrderDetail;

import java.util.List;

public interface ILocinOrderFacade {

    R<PageResult<LocinOrderDetail>> doPageGrid(LocinOrderPageQuery query);

    R<LocinOrderDetail> doGetById(String locinOrderId, boolean edit);

    void doCheckPrint(String locinOrderId);

    LocinOrderDetail doPrint(String locinOrderId);

    R<String> doCreate(LocinOrderCreateParam param);

    R<String> doUpdateById(LocinOrderUpdateParam param);

    R<Void> doAuditById(LocinOrderAuditParam param);

    R<Void> doVoid(LocinOrderActionParam param);

    R<Void> doDeleteById(LocinOrderActionParam param);

    R<LocinOrderDetail> doAvailableItems(String locinOrderId);

    R<PageResult<BaseOption>> doOptions(LocinOrderPageQuery query);

    R<PageResult<BaseOption>> doPartners(BaseOptionQuery query);

    R<List<ExtFieldConfigRow>> doFields(String warehouseId, String entrusterId);

    R<SkuCatalogDetail> doProduct(SkuCatalogQuery query);
}
