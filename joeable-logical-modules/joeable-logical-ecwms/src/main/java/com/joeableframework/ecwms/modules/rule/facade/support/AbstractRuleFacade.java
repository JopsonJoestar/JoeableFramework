package com.joeableframework.ecwms.modules.rule.facade.support;

import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.rule.catalog.RuleCatalog;
import com.joeableframework.ecwms.modules.rule.catalog.RuleKind;
import com.joeableframework.ecwms.modules.rule.contract.RuleOperations;
import com.joeableframework.ecwms.modules.rule.convert.RuleConvert;
import com.joeableframework.ecwms.modules.rule.convert.RuleItemConvert;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleCreateParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleDeleteParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleEnabledParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RulePageQuery;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleSimulateParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleStepParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleUpdateParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleDefinition;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleRow;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleTrial;
import com.joeableframework.ecwms.modules.rule.domain.entity.RuleItemData;
import com.joeableframework.ecwms.modules.rule.engine.RuleMatch;
import com.joeableframework.ecwms.modules.rule.persistence.RuleHeaderOperations;
import com.joeableframework.ecwms.modules.rule.persistence.RuleItemOperations;
import com.joeableframework.mybatisplus.entity.CrudEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** 规则以一套配置为一个版本。所有写入方锁定同一仓库行后再检查优先级。 */
@RequiredArgsConstructor
public abstract class AbstractRuleFacade<T extends CrudEntity, I extends CrudEntity & RuleItemData> implements RuleOperations {

    private final RuleHeaderOperations<T> ruleHeaderOperations;
    private final RuleItemOperations<I> ruleItemOperations;
    private final RuleConvert<T> ruleConvert;
    private final RuleItemConvert<I> itemConvert;
    private final RuleCatalog catalog;
    private final RuleCatalogLoader catalogLoader;
    private final RuleSimulator simulator;
    private final JsonMapper jsonMapper;

    @Override
    public R<PageResult<RuleRow>> doPageGrid(RulePageQuery query) {
        var page = ruleHeaderOperations.listPage(query);
        var rows = page.getItems().stream().map(ruleConvert::toRow).toList();
        catalogLoader.describe(rows);
        return R.ok(new PageResult<>(rows, page.getTotal()));
    }

    @Override
    public R<List<RuleDefinition>> doCatalog() {
        return R.ok(catalog.definitions());
    }

    @Override
    @Transactional(readOnly = true)
    public R<RuleRow> doGetById(String ruleId) {
        var row = ruleConvert.toRow(requireCurrent(ruleId, null));
        attachItems(row);
        catalogLoader.describe(List.of(row));
        return R.ok(row);
    }

    @Override
    @Transactional
    public R<String> doCreate(RuleCreateParam param) {
        validateScope(param);
        var warehouse = catalogLoader.lock(param.getWarehouseId());
        var entity = ruleConvert.toEntity(param, warehouse.getSysOrgCode());
        var row = ruleConvert.toRow(entity);
        row.setItems(param.getItems());
        catalogLoader.validate(catalog, row, false);
        if (!ruleHeaderOperations.save(entity)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
        String id = ruleConvert.toRow(entity).getRuleId();
        saveItems(id, param.getItems());
        return R.ok(id);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doUpdateById(RuleUpdateParam param) {
        var config = param.getConfig();
        validateScope(config);
        var entity = requireCurrent(param.getRuleId(), param.getVersion());
        if (!config.getWarehouseId().equals(ruleConvert.toRow(entity).getWarehouseId())) {
            throw new BusinessException(ResultCode.IMMUTABLE_FIELD, "修改仓库请复制为新规则");
        }
        catalogLoader.lock(config.getWarehouseId());
        ruleConvert.toEntity(config, entity);
        var row = ruleConvert.toRow(entity);
        row.setItems(config.getItems());
        validateWrite(row);
        if (!ruleHeaderOperations.updateById(entity)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        // 明细没有外部引用，随主表版本整体替换。先逻辑删除旧版本，允许交换顺序。
        ruleItemOperations.deleteByRuleId(param.getRuleId());
        saveItems(param.getRuleId(), config.getItems());
        return R.ok(param.getRuleId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Boolean> doEnabledById(RuleEnabledParam param) {
        var entity = requireCurrent(param.getRuleId(), param.getVersion());
        var row = ruleConvert.toRow(entity);
        catalogLoader.lock(row.getWarehouseId());
        if (param.getEnabled()) {
            attachItems(row);
            row.setEnabled(true);
            validateWrite(row);
        }
        if (!ruleHeaderOperations.updateEnabledById(entity, param.getEnabled())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok(param.getEnabled());
    }

    @Override
    @Transactional
    public R<Void> doDeleteById(RuleDeleteParam param) {
        var entity = requireCurrent(param.getRuleId(), param.getVersion());
        var row = ruleConvert.toRow(entity);
        if (row.getEnabled()) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "请先停用规则");
        }
        if (!ruleHeaderOperations.deleteByIdAndVersion(entity)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        ruleItemOperations.deleteByRuleId(param.getRuleId());
        return R.ok();
    }

    @Override
    @Transactional(readOnly = true)
    public R<RuleTrial> doSimulate(RuleSimulateParam param) {
        var draft = param.getDraft();
        List<RuleRow> candidates;
        if (draft == null) {
            candidates = ruleHeaderOperations.listEnabled(param.getWarehouseId()).stream().map(ruleConvert::toRow).toList();
        } else {
            validateScope(draft);
            var row = ruleConvert.toRow(ruleConvert.toEntity(draft, (String) null));
            row.setItems(draft.getItems());
            candidates = List.of(row);
        }
        return R.ok(simulator.compute(catalog, param, candidates, matched -> {
            if (draft == null) {
                catalogLoader.requireVisible(matched);
                attachItems(matched);
            }
            matched.setItems(matched.getItems().stream().sorted(Comparator.comparing(RuleStepParam::getRuleOrder)).toList());
            catalogLoader.validate(catalog, matched, true);
        }));
    }

    private void validateScope(RuleCreateParam param) {
        if (catalog.kind() == RuleKind.WAVE
                ? param.getSkuId() != null
                : param.getCarrierId() != null || param.getMaxOrderCount() != null || param.getCronExpression() != null) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "适用范围或定时配置不属于该作业类型");
        }
    }

    private T requireCurrent(String id, Long version) {
        T current = ruleHeaderOperations.getOptById(id).orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        catalogLoader.requireVisible(ruleConvert.toRow(current));
        if (version != null && !version.equals(current.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return current;
    }

    private void validateWrite(RuleRow row) {
        catalogLoader.validate(catalog, row, row.getEnabled());
        if (row.getEnabled() && ruleHeaderOperations.listEnabled(row.getWarehouseId()).stream().map(ruleConvert::toRow)
                .anyMatch(other -> !row.getRuleId().equals(other.getRuleId()) && RuleMatch.overlaps(row, other))) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "同优先级启用规则的适用范围重叠");
        }
    }

    private void attachItems(RuleRow row) {
        row.setItems(ruleItemOperations.listByRuleId(row.getRuleId()).stream()
                .map(item -> itemConvert.toStep(item, jsonMapper.readValue(item.getRuleParams(),
                        new TypeReference<Map<String, Object>>() { }))).toList());
    }

    private void saveItems(String id, List<RuleStepParam> items) {
        var rows = items.stream().map(item -> itemConvert.toEntity(item, id,
                jsonMapper.writeValueAsString(item.getRuleParams()))).toList();
        if (!rows.isEmpty() && !ruleItemOperations.saveBatch(rows)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
    }
}
