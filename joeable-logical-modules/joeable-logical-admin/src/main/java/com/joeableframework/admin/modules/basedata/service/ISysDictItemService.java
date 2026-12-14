package com.joeableframework.admin.modules.basedata.service;

import com.joeableframework.admin.modules.basedata.domain.entity.SysDictItem;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.Collection;
import java.util.List;

public interface ISysDictItemService extends ICrudService<SysDictItem> {

    List<SysDictItem> listBySysDictIds(Collection<String> sysDictIds);

    boolean existsByLogicalKey(String sysDictId, String sysDictItemCode);

    boolean existsBySysDictId(String sysDictId);

    boolean updateEnabledById(SysDictItem sysDictItem, Boolean enabled);
}
