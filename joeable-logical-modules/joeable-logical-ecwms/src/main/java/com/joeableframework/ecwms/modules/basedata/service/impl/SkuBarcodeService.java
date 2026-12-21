package com.joeableframework.ecwms.modules.basedata.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.ecwms.modules.basedata.domain.entity.SkuBarcode;
import com.joeableframework.ecwms.modules.basedata.mapper.SkuBarcodeMapper;
import com.joeableframework.ecwms.modules.basedata.service.ISkuBarcodeService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Optional;

@Service
public class SkuBarcodeService extends CrudService<SkuBarcodeMapper, SkuBarcode> implements ISkuBarcodeService {

    @Override
    public List<SkuBarcode> listBySkuId(String skuId) {
        return list(Wrappers.<SkuBarcode>lambdaQuery().eq(SkuBarcode::getSkuId, skuId)
                .orderByAsc(SkuBarcode::getCreateTime, SkuBarcode::getSkuBarcodeId));
    }

    @Override
    public List<String> listSkuIdsByBarcode(String entrusterId, String barcode) {
        return list(Wrappers.<SkuBarcode>lambdaQuery().select(SkuBarcode::getSkuId)
                .eq(StringUtils.hasText(entrusterId), SkuBarcode::getEntrusterId, entrusterId)
                .eq(SkuBarcode::getBarcode, barcode)).stream().map(SkuBarcode::getSkuId).toList();
    }

    @Override
    public Optional<SkuBarcode> getEnabledByBarcode(String entrusterId, String barcode) {
        return getOneOpt(Wrappers.<SkuBarcode>lambdaQuery()
                .eq(SkuBarcode::getEntrusterId, entrusterId)
                .eq(SkuBarcode::getBarcode, barcode)
                .eq(SkuBarcode::getEnabled, true));
    }
}
