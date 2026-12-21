package com.joeableframework.ecwms.modules.locin.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobPutItem;
import com.joeableframework.ecwms.modules.locin.mapper.LocinJobPutItemMapper;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobPutItemService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LocinJobPutItemService extends CrudService<LocinJobPutItemMapper, LocinJobPutItem> implements ILocinJobPutItemService {

    @Override
    public List<LocinJobPutItem> listByJobId(String locinJobId) {
        return list(Wrappers.<LocinJobPutItem>lambdaQuery().eq(LocinJobPutItem::getLocinJobId, locinJobId)
                .orderByAsc(LocinJobPutItem::getCreateTime, LocinJobPutItem::getLocinJobPutItemId));
    }
}
