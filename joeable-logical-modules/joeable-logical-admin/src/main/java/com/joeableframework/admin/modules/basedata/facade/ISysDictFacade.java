package com.joeableframework.admin.modules.basedata.facade;

import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictCreateParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictEnabledParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictOptionsParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictPageQuery;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictUpdateParam;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysDictOption;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysDictRow;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysDictSyncResult;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;

import java.util.List;
import java.util.Map;

public interface ISysDictFacade {

    R<PageResult<SysDictRow>> doPageGrid(SysDictPageQuery query);

    R<String> doCreate(SysDictCreateParam param);

    R<String> doUpdateById(SysDictUpdateParam param);

    R<Boolean> doEnabledById(SysDictEnabledParam param);

    R<Void> doDeleteById(String sysDictId);

    R<SysDictSyncResult> doSync();

    R<Map<String, List<SysDictOption>>> doListOptions(SysDictOptionsParam param);
}
