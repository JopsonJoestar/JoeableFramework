package com.joeableframework.ecwms.modules.rule.convert;

import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleCreateParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleRow;
import org.mapstruct.MappingTarget;

public interface RuleConvert<T> {
    T toEntity(RuleCreateParam param, String sysOrgCode);

    void toEntity(RuleCreateParam param, @MappingTarget T entity);

    RuleRow toRow(T entity);
}
