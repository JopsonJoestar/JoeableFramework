package com.joeableframework.ecwms.modules.basedata.facade;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuBarcodeQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuCreateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuDeleteParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuEnabledParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuPageQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.SkuUpdateParam;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuDetail;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuRow;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuScanResult;

public interface ISkuFacade {

    R<PageResult<SkuRow>> doPageGrid(SkuPageQuery query);

    R<SkuDetail> doGetById(String skuId);

    R<String> doCreate(SkuCreateParam param);

    R<String> doUpdateById(SkuUpdateParam param);

    R<Boolean> doEnabledById(SkuEnabledParam param);

    R<Void> doDeleteById(SkuDeleteParam param);

    R<SkuScanResult> doGetByBarcode(SkuBarcodeQuery query);

    R<PageResult<BaseOption>> doOptions(BaseOptionQuery query);
}
