package com.joeableframework.admin.modules.basedata.facade.impl;

import com.joeableframework.admin.common.enums.AdminUniqueKeyEnum;
import com.joeableframework.admin.modules.basedata.convert.SysDictConvert;
import com.joeableframework.admin.modules.basedata.convert.SysDictItemConvert;
import com.joeableframework.admin.modules.basedata.domain.SysDictDefinition;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictCreateParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictEnabledParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictOptionsParam;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictPageQuery;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysDictUpdateParam;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysDictOption;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysDictRow;
import com.joeableframework.admin.modules.basedata.domain.dto.result.SysDictSyncResult;
import com.joeableframework.admin.modules.basedata.domain.entity.SysDict;
import com.joeableframework.admin.modules.basedata.domain.entity.SysDictItem;
import com.joeableframework.admin.modules.basedata.facade.ISysDictFacade;
import com.joeableframework.admin.modules.basedata.facade.support.SysDictEnumRegistry;
import com.joeableframework.admin.modules.basedata.service.ISysDictItemService;
import com.joeableframework.admin.modules.basedata.service.ISysDictService;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SysDictFacade implements ISysDictFacade {

    private final ISysDictService sysDictService;
    private final ISysDictItemService sysDictItemService;
    private final SysDictConvert sysDictConvert;
    private final SysDictItemConvert sysDictItemConvert;
    private final SysDictEnumRegistry sysDictEnumRegistry;

    @Override
    public R<PageResult<SysDictRow>> doPageGrid(SysDictPageQuery query) {
        var page = sysDictService.listPage(query);
        var rows = page.getItems().stream()
                .map(sysDictConvert::toRow)
                .toList();
        return R.ok(new PageResult<>(rows, page.getTotal()));
    }

    @Override
    @Transactional
    public R<String> doCreate(SysDictCreateParam param) {
        if (sysDictEnumRegistry.getDefinitions().containsKey(param.getSysDictCode())
                || sysDictEnumRegistry.getConflictingCodes().contains(param.getSysDictCode())
                || sysDictService.existsBySysDictCode(param.getSysDictCode())) {
            return R.fail(ResultCode.DUPLICATE_RECORD, AdminUniqueKeyEnum.DICT_CODE.getMessage());
        }
        SysDict sysDict = sysDictConvert.toEntity(param);
        return AdminUniqueKeyEnum.DICT_CODE.write(() -> sysDictService.save(sysDict))
                ? R.ok(sysDict.getSysDictId()) : R.fail(ResultCode.DATA_WRITE_FAILED);
    }

    @Override
    @Transactional
    public R<String> doUpdateById(SysDictUpdateParam param) {
        SysDict sysDict = sysDictService.getOptById(param.getSysDictId())
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        if (param.getSysDictCode() != null && !param.getSysDictCode().equals(sysDict.getSysDictCode())) {
            return R.fail(ResultCode.IMMUTABLE_FIELD, "字典编码创建后不可修改");
        }
        sysDictConvert.toEntity(param, sysDict);
        return sysDictService.updateById(sysDict) ? R.ok(sysDict.getSysDictId()) : R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    @Transactional
    public R<Boolean> doEnabledById(SysDictEnabledParam param) {
        SysDict sysDict = sysDictService.getOptById(param.getSysDictId())
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        if (!Boolean.FALSE.equals(sysDict.getFixed())) {
            return R.fail(ResultCode.RESOURCE_PROTECTED, "内置字典不能启停");
        }
        return sysDictService.updateEnabledById(sysDict, param.getEnabled())
                ? R.ok(param.getEnabled()) : R.fail(ResultCode.VERSION_CONFLICT);
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<Void> doDeleteById(String sysDictId) {
        SysDict sysDict = sysDictService.getOptById(sysDictId)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        if (!Boolean.FALSE.equals(sysDict.getFixed())) {
            return R.fail(ResultCode.RESOURCE_PROTECTED, "内置字典不能删除");
        }
        if (sysDictItemService.existsBySysDictId(sysDict.getSysDictId())) {
            return R.fail(ResultCode.RELATED_DATA_EXISTS, "请先删除字典明细");
        }
        return sysDictService.deleteById(sysDict.getSysDictId()) ? R.ok() : R.fail(ResultCode.RESOURCE_NOT_FOUND);
    }

    @Override
    @Transactional(readOnly = true)
    public R<Map<String, List<SysDictOption>>> doListOptions(SysDictOptionsParam param) {
        var codes = new LinkedHashSet<>(param.getDictCodes());
        var dictionaries = sysDictService.listBySysDictCodes(codes).stream()
                .collect(Collectors.toMap(SysDict::getSysDictCode, Function.identity()));
        var byDict = sysDictItemService.listBySysDictIds(dictionaries.values().stream().map(SysDict::getSysDictId).toList())
                .stream().collect(Collectors.groupingBy(SysDictItem::getSysDictId));
        var result = new LinkedHashMap<String, List<SysDictOption>>();
        for (String code : codes) {
            if (sysDictEnumRegistry.getConflictingCodes().contains(code)) {
                result.put(code, List.of());
                continue;
            }
            SysDict dict = dictionaries.get(code);
            SysDictDefinition definition = sysDictEnumRegistry.getDefinitions().get(code);
            List<SysDictItem> items = dict == null ? List.of() : byDict.getOrDefault(dict.getSysDictId(), List.of());
            if (definition != null) {
                // 只有当前枚举项可选。未同步的枚举项使用默认配置，同编码的自定义字典不能覆盖这些配置。
                items = fixedOptions(definition, dict != null && Boolean.TRUE.equals(dict.getFixed()) ? items : List.of());
            } else if (dict == null || !Boolean.FALSE.equals(dict.getFixed())) {
                result.put(code, List.of());
                continue;
            }
            boolean enabled = definition != null || Boolean.TRUE.equals(dict.getEnabled());
            result.put(code, items.stream().map(item -> {
                String key = item.getSysDictItemCode();
                Object value = definition == null ? key : definition.getItems().get(key).getCode();
                return new SysDictOption(value, item.getSysDictItemName(), item.getColor(),
                        enabled && Boolean.TRUE.equals(item.getEnabled()));
            }).toList());
        }
        return R.ok(result);
    }

    private List<SysDictItem> fixedOptions(SysDictDefinition definition, List<SysDictItem> stored) {
        var byCode = stored.stream().collect(Collectors.toMap(SysDictItem::getSysDictItemCode, Function.identity()));
        var options = new ArrayList<SysDictItem>();
        int sortNo = 0;
        for (var entry : definition.getItems().entrySet()) {
            sortNo += 10;
            SysDictItem current = byCode.get(entry.getKey());
            options.add(current == null ? sysDictItemConvert.toEntity(null, entry.getValue(), sortNo) : current);
        }
        options.sort(Comparator.comparing(SysDictItem::getSortNo));
        return options;
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public R<SysDictSyncResult> doSync() {
        try {
            return syncDefinitions();
        } catch (DuplicateKeyException failure) {
            if (AdminUniqueKeyEnum.DICT_CODE.matches(failure) || AdminUniqueKeyEnum.DICT_ITEM_CODE.matches(failure)) {
                throw new BusinessException(ResultCode.CONCURRENT_MODIFICATION, "字典数据已变化，请刷新后重新同步");
            }
            throw failure;
        }
    }

    private R<SysDictSyncResult> syncDefinitions() {
        var definitions = sysDictEnumRegistry.getDefinitions();
        var conflicts = new ArrayList<>(sysDictEnumRegistry.getConflicts());
        var removed = new ArrayList<String>();
        var stored = sysDictService.listForSync(definitions.keySet());
        var byCode = new LinkedHashMap<String, SysDict>();
        for (SysDict dict : stored) {
            String code = dict.getSysDictCode();
            if (!Boolean.TRUE.equals(dict.getFixed())) {
                conflicts.add("自定义字典占用内置字典编码：" + code);
            } else if (sysDictEnumRegistry.getConflictingCodes().contains(code)) {
                continue;
            } else if (!definitions.containsKey(code)) {
                removed.add(code);
            } else if (byCode.putIfAbsent(code, dict) != null) {
                conflicts.add("数据库中存在重复字典：" + code);
            }
        }
        if (!conflicts.isEmpty()) {
            return R.<SysDictSyncResult>fail(ResultCode.CONFIGURATION_ERROR, String.join("；", conflicts))
                    .setData(new SysDictSyncResult(0, 0, 0, 0, removed, conflicts));
        }

        var byDict = sysDictItemService.listBySysDictIds(byCode.values().stream().map(SysDict::getSysDictId).toList())
                .stream().collect(Collectors.groupingBy(SysDictItem::getSysDictId));
        int createdItems = 0;
        int skippedItems = 0;
        int sortNo = 0;
        for (var entry : definitions.entrySet()) {
            String code = entry.getKey();
            SysDictDefinition definition = entry.getValue();
            SysDict dict = byCode.get(code);
            sortNo += 10;
            if (dict == null) {
                dict = sysDictConvert.toEntity(code, definition.getLabel(), sortNo);
                if (!sysDictService.save(dict)) {
                    throw new BusinessException(ResultCode.DATA_WRITE_FAILED, "同步字典失败");
                }
            }
            var existing = byDict.getOrDefault(dict.getSysDictId(), List.of()).stream()
                    .map(SysDictItem::getSysDictItemCode).collect(Collectors.toSet());
            int itemSortNo = 0;
            for (var item : definition.getItems().entrySet()) {
                itemSortNo += 10;
                if (existing.remove(item.getKey())) {
                    skippedItems++;
                    continue;
                }
                var entity = sysDictItemConvert.toEntity(dict.getSysDictId(), item.getValue(), itemSortNo);
                if (!sysDictItemService.save(entity)) {
                    throw new BusinessException(ResultCode.DATA_WRITE_FAILED, "同步字典明细失败");
                }
                createdItems++;
            }
            existing.forEach(itemCode -> removed.add(code + "/" + itemCode));
        }
        return R.ok(new SysDictSyncResult(definitions.size() - byCode.size(), createdItems, byCode.size(),
                skippedItems, removed, List.of()));
    }
}
