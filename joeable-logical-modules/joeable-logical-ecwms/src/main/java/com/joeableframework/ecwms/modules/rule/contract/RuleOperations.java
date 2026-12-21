package com.joeableframework.ecwms.modules.rule.contract;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleCreateParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleDeleteParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleEnabledParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RulePageQuery;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleSimulateParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleUpdateParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleDefinition;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleRow;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleTrial;

import java.util.List;

public interface RuleOperations {

    R<PageResult<RuleRow>> doPageGrid(RulePageQuery query);

    R<RuleRow> doGetById(String ruleId);

    R<List<RuleDefinition>> doCatalog();

    R<String> doCreate(RuleCreateParam param);

    R<String> doUpdateById(RuleUpdateParam param);

    R<Boolean> doEnabledById(RuleEnabledParam param);

    R<Void> doDeleteById(RuleDeleteParam param);

    R<RuleTrial> doSimulate(RuleSimulateParam param);
}
