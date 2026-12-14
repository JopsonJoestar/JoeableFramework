package com.joeableframework.admin.modules.basedata.facade;

import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictItemCreateParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictItemEnabledParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictItemUpdateParam;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysDictItemRow;
import com.joeableframework.core.domain.result.R;

import java.util.List;

public interface ISysDictItemFacade {

    R<List<SysDictItemRow>> doListBySysDictId(String sysDictId);

    R<String> doCreate(SysDictItemCreateParam param);

    R<String> doUpdateById(SysDictItemUpdateParam param);

    R<Boolean> doEnabledById(SysDictItemEnabledParam param);

    R<Void> doDeleteById(String sysDictItemId);
}
