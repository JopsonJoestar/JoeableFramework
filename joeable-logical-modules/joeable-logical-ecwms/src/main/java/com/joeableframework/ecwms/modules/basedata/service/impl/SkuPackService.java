package com.joeableframework.ecwms.modules.basedata.service.impl;

import com.joeableframework.ecwms.modules.pda.domain.dto.result.PdaPack;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.ecwms.modules.basedata.domain.entity.SkuPack;
import com.joeableframework.ecwms.modules.basedata.mapper.SkuPackMapper;
import com.joeableframework.ecwms.modules.basedata.service.ISkuPackService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SkuPackService extends CrudService<SkuPackMapper, SkuPack> implements ISkuPackService {

    @Override
    public List<SkuPack> listBySkuId(String skuId) {
        return list(Wrappers.<SkuPack>lambdaQuery().eq(SkuPack::getSkuId, skuId)
                .orderByAsc(SkuPack::getCreateTime, SkuPack::getSkuPackId));
    }

    @Override
    public boolean existsByPackId(String packId) {
        return exists(Wrappers.<SkuPack>lambdaQuery().eq(SkuPack::getPackId, packId));
    }

    @Override
    public List<PdaPack> listPacks(List<String> ids) {
        return ids.isEmpty() ? List.of() : getBaseMapper().selectPacks(ids);
    }
}
