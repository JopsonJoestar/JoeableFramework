package com.joeableframework.ecwms.modules.basedata.service;

import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaPack;
import com.joeableframework.ecwms.modules.basedata.domain.entity.SkuPack;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.List;

public interface ISkuPackService extends ICrudService<SkuPack> {

    List<SkuPack> listBySkuId(String skuId);

    boolean existsByPackId(String packId);

    List<PdaPack> listPacks(List<String> ids);
}
