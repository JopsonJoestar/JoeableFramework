package com.joeableframework.ecwms.modules.rule.controller;

import com.joeableframework.core.constant.RequestPathConstant;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.logging.SysLog;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleCreateParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleDeleteParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleEnabledParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RulePageQuery;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleSimulateParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleUpdateParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleDefinition;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleRow;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleTrial;
import com.joeableframework.ecwms.modules.rule.facade.IWaveRuleFacade;
import com.joeableframework.security.annotation.HasPermission;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/rule/wave-rule")
@RequiredArgsConstructor
public class WaveRuleController {

    private final IWaveRuleFacade waveRuleFacade;

    @GetMapping(RequestPathConstant.PAGE)
    @HasPermission("Ecwms:Rule:WaveRule:Page")
    public R<PageResult<RuleRow>> doPageGrid(@Valid @ModelAttribute RulePageQuery query) {
        return waveRuleFacade.doPageGrid(query);
    }

    @GetMapping(RequestPathConstant.GET_BY_ID)
    @HasPermission("Ecwms:Rule:WaveRule:GetById")
    public R<RuleRow> doGetById(@RequestParam("ruleId") @NotBlank @Size(max = 32) String ruleId) {
        return waveRuleFacade.doGetById(ruleId);
    }

    @GetMapping("/catalog")
    @HasPermission("Ecwms:Rule:WaveRule:Catalog")
    public R<List<RuleDefinition>> doCatalog() {
        return waveRuleFacade.doCatalog();
    }

    @PostMapping(RequestPathConstant.CREATE)
    @HasPermission("Ecwms:Rule:WaveRule:Create")
    @SysLog(value = "新增波次规则", module = "波次规则")
    public R<String> doCreate(@Valid @RequestBody RuleCreateParam param) {
        return waveRuleFacade.doCreate(param);
    }

    @PostMapping(RequestPathConstant.UPDATE_BY_ID)
    @HasPermission("Ecwms:Rule:WaveRule:UpdateById")
    @SysLog(value = "修改波次规则", module = "波次规则")
    public R<String> doUpdateById(@Valid @RequestBody RuleUpdateParam param) {
        return waveRuleFacade.doUpdateById(param);
    }

    @PostMapping(RequestPathConstant.ENABLED)
    @HasPermission("Ecwms:Rule:WaveRule:Enabled")
    @SysLog(value = "启停波次规则", module = "波次规则")
    public R<Boolean> doEnabledById(@Valid @RequestBody RuleEnabledParam param) {
        return waveRuleFacade.doEnabledById(param);
    }

    @PostMapping(RequestPathConstant.DELETE_BY_ID)
    @HasPermission("Ecwms:Rule:WaveRule:DeleteById")
    @SysLog(value = "删除波次规则", module = "波次规则")
    public R<Void> doDeleteById(@Valid @RequestBody RuleDeleteParam param) {
        return waveRuleFacade.doDeleteById(param);
    }

    @PostMapping("/simulate")
    @HasPermission("Ecwms:Rule:WaveRule:Simulate")
    public R<RuleTrial> doSimulate(@Valid @RequestBody RuleSimulateParam param) {
        return waveRuleFacade.doSimulate(param);
    }
}
