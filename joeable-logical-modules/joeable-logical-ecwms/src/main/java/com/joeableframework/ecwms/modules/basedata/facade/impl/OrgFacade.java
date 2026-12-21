package com.joeableframework.ecwms.modules.basedata.facade.impl;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.facade.IOrgFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OrgFacade implements IOrgFacade {

    private final DataAccessScope dataAccessScope;

    @Override
    public R<PageResult<BaseOption>> doOptions(BaseOptionQuery query) {
        var matches = dataAccessScope.listOrganizations().stream()
                .filter(org -> query.getValue() == null ? Boolean.TRUE.equals(org.getEnabled())
                        : org.getSysOrgId().equals(query.getValue()))
                .filter(org -> query.getKeyword() == null || org.getSysOrgName().contains(query.getKeyword())
                        || org.getSysOrgCode().contains(query.getKeyword())).toList();
        var rows = matches.stream().skip((long) (query.getPage() - 1) * query.getPageSize())
                .limit(query.getPageSize()).map(org -> {
                    var option = new BaseOption();
                    option.setValue(org.getSysOrgId());
                    option.setLabel(org.getSysOrgName() + " · " + org.getSysOrgCode());
                    option.setEnabled(org.getEnabled());
                    return option;
                }).toList();
        return R.ok(new PageResult<>(rows, matches.size()));
    }
}
