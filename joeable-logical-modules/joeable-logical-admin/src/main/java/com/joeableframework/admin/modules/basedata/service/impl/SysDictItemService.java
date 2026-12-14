package com.joeableframework.admin.modules.basedata.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.admin.modules.basedata.domain.entity.SysDictItem;
import com.joeableframework.admin.modules.basedata.mapper.SysDictItemMapper;
import com.joeableframework.admin.modules.basedata.service.ISysDictItemService;
import com.joeableframework.mybatisplus.service.CrudService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

@Service
public class SysDictItemService extends CrudService<SysDictItemMapper, SysDictItem> implements ISysDictItemService {

    @Override
    public List<SysDictItem> listBySysDictIds(Collection<String> sysDictIds) {
        if (sysDictIds.isEmpty()) {
            return List.of();
        }
        return list(Wrappers.<SysDictItem>lambdaQuery()
                .in(SysDictItem::getSysDictId, sysDictIds)
                .orderByAsc(SysDictItem::getSortNo, SysDictItem::getSysDictItemId));
    }

    @Override
    public boolean existsByLogicalKey(String sysDictId, String sysDictItemCode) {
        return exists(Wrappers.<SysDictItem>lambdaQuery()
                .eq(SysDictItem::getSysDictId, sysDictId)
                .eq(SysDictItem::getSysDictItemCode, sysDictItemCode));
    }

    @Override
    public boolean existsBySysDictId(String sysDictId) {
        return exists(Wrappers.<SysDictItem>lambdaQuery().eq(SysDictItem::getSysDictId, sysDictId));
    }

    @Override
    public boolean updateEnabledById(SysDictItem sysDictItem, Boolean enabled) {
        return updateFieldsById(sysDictItem, fields -> fields.set(SysDictItem::getEnabled, enabled));
    }
}
