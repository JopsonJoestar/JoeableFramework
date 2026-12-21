package com.joeableframework.ecwms.modules.locout.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuCatalogQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.ExtFieldConfigRow;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuCatalogDetail;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderActionParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderAuditParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderBatchParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderCreateParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderPageQuery;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutOrderUpdateParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LocoutOrderDetail;

import java.util.List;

public interface ILocoutOrderFacade {

    R<PageResult<LocoutOrderDetail>> doPageGrid(LocoutOrderPageQuery query);

    R<LocoutOrderDetail> doGetById(String locoutOrderId, boolean edit);

    R<String> doCreate(LocoutOrderCreateParam param);

    R<String> doUpdateById(LocoutOrderUpdateParam param);

    R<Void> doAuditById(LocoutOrderAuditParam param);

    R<Void> doVoid(LocoutOrderActionParam param);

    R<Void> doDeleteById(LocoutOrderActionParam param);

    R<LocoutOrderDetail> doAvailableItems(String locoutOrderId);

    R<PageResult<BaseOption>> doOptions(LocoutOrderPageQuery query);

    R<PageResult<BaseOption>> doPartners(BaseOptionQuery query);

    R<List<ExtFieldConfigRow>> doFields(String warehouseId, String entrusterId);

    R<SkuCatalogDetail> doProduct(SkuCatalogQuery query);

    R<Void> doBatchAudit(LocoutOrderBatchParam param);
}
