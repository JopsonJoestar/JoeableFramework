package com.joeableframework.ecwms.modules.basedata.service;

import com.joeableframework.ecwms.modules.basedata.domain.entity.SkuBarcode;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;
import java.util.Optional;

public interface ISkuBarcodeService extends ICrudService<SkuBarcode> {

    List<SkuBarcode> listBySkuId(String skuId);

    List<String> listSkuIdsByBarcode(String entrusterId, String barcode);

    Optional<SkuBarcode> getEnabledByBarcode(String entrusterId, String barcode);
}
