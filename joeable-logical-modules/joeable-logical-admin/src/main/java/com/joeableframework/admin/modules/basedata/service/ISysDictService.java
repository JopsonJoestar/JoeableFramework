package com.joeableframework.admin.modules.basedata.service;

import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictPageQuery;
import com.joeableframework.admin.modules.basedata.domain.entity.SysDict;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.mybatisplus.service.ICrudService;

import java.util.Collection;
import java.util.List;

public interface ISysDictService extends ICrudService<SysDict> {

    PageResult<SysDict> listPage(SysDictPageQuery query);

    List<SysDict> listBySysDictCodes(Collection<String> sysDictCodes);

    List<SysDict> listForSync(Collection<String> fixedCodes);

    boolean existsBySysDictCode(String sysDictCode);

    boolean updateEnabledById(SysDict sysDict, Boolean enabled);
}
