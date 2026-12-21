package com.joeableframework.ecwms.modules.locner.facade.support;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocnerCountStatusEnum;
import com.joeableframework.ecwms.modules.basedata.catalog.StandardDataValidator;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.locner.convert.LocnerCountConvert;
import com.joeableframework.ecwms.modules.locner.convert.LocnerCountItemConvert;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.CountRecordParam;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerCount;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerCountItem;
import com.joeableframework.ecwms.modules.locner.service.ILocnerCountItemService;
import com.joeableframework.ecwms.modules.locner.service.ILocnerCountService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class LocnerCountRoundTracker {

    private final ILocnerCountService countService;
    private final ILocnerCountItemService itemService;
    private final LocnerCountConvert locnerCountConvert;
    private final LocnerCountItemConvert locnerCountItemConvert;
    private final LocnerCountScope locnerCountScope;
    private final LocnerCountCatalog locnerCountCatalog;
    private final StandardDataValidator standardDataValidator;

    public List<LocnerCountItem> items(String countId) {
        return itemService.list(Wrappers.<LocnerCountItem>lambdaQuery()
                .eq(LocnerCountItem::getLocnerCountId, countId)
                .orderByAsc(LocnerCountItem::getWareBinCode, LocnerCountItem::getCountGroupId,
                        LocnerCountItem::getLocnerCountItemId));
    }

    public void saveLines(List<LocnerCountItem> rows) {
        for (var row : rows) {
            if (!itemService.save(row)) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
            }
        }
    }

    public boolean recorded(LocnerCount count, String key, String hash) {
        var ids = countService.list(Wrappers.<LocnerCount>lambdaQuery().select(LocnerCount::getLocnerCountId)
                .eq(LocnerCount::getParentCountId, count.getLocnerCountId())).stream().map(LocnerCount::getLocnerCountId)
                .collect(Collectors.toSet());
        ids.add(count.getLocnerCountId());
        var prior = itemService.list(Wrappers.<LocnerCountItem>lambdaQuery().select(LocnerCountItem::getRequestHash)
                .in(LocnerCountItem::getLocnerCountId, ids).eq(LocnerCountItem::getRequestKey, key));
        if (prior.stream().anyMatch(row -> !hash.equals(row.getRequestHash()))) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "该盘点执行键已用于其他内容");
        }
        return !prior.isEmpty();
    }

    public void record(LocnerCount count, Warehouse warehouse, CountRecordParam param, String hash) {
        var rows = new ArrayList<>(items(count.getLocnerCountId()));
        var groups = LocnerCountScope.groups(rows);
        var precisions = new HashMap<String, Integer>();
        for (var reading : param.getItems()) {
            var isExtra = reading.getCountGroupId() == null;
            List<LocnerCountItem> target;
            if (isExtra) {
                var line = locnerCountCatalog.supplement(count, rows, reading);
                rows.add(line);
                target = List.of(line);
            } else {
                target = groups.remove(reading.getCountGroupId());
                if (target == null || target.getFirst().getGroupQty() != null) {
                    throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "盘点组不存在或已提交，请刷新");
                }
            }
            var first = target.getFirst();
            if (first.getSkuId() == null && reading.getQty().signum() > 0) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "空库位应明确填零，发现商品请补录");
            }
            if (first.getQtyUnit() != null && reading.getQty().stripTrailingZeros().scale() >
                    precisions.computeIfAbsent(first.getQtyUnit(), code -> standardDataValidator.unit(code).getDecimalPlaces())) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "实盘数量超过主单位精度");
            }
            for (var line : target) {
                line.setLocnerCountStatus(LocnerCountStatusEnum.COUNTED);
                line.setGroupQty(reading.getQty());
                line.setCountTime(LocalDateTime.now());
                line.setCountId(count.getCounterId());
                line.setRequestKey(param.getRequestKey());
                line.setRequestHash(hash);
                if (isExtra ? !itemService.save(line) : !itemService.updateById(line)) {
                    throw new BusinessException(ResultCode.VERSION_CONFLICT);
                }
            }
        }
        if (rows.stream().allMatch(row -> row.getGroupQty() != null)) {
            count.setLocnerCountStatus(LocnerCountStatusEnum.COUNTED);
            refresh(count, warehouse, rows, Set.of());
        }
    }

    /** 按来源主键和版本匹配，既检查原行变化也处理新出现的库存和归零的库存。 */
    public static Set<String> changed(List<LocnerCountItem> previous, List<LocnerCountItem> current) {
        var versions = new HashMap<String, Long>();
        var keys = new HashSet<LocnerCountScope.GroupKey>();
        for (var row : previous) {
            if (row.getStockItemId() != null) {
                versions.put(row.getStockItemId(), row.getStockVersion());
            }
        }
        for (var row : current) {
            if (row.getStockItemId() != null && !Objects.equals(versions.remove(row.getStockItemId()), row.getStockVersion())) {
                keys.add(LocnerCountScope.key(row));
            }
        }
        Set<String> dirty = new HashSet<>();
        for (var row : previous) {
            if (versions.containsKey(row.getStockItemId()) || keys.contains(LocnerCountScope.key(row))) {
                dirty.add(row.getCountGroupId());
            }
        }
        return dirty;
    }

    public static boolean needsRecount(List<LocnerCountItem> group) {
        var line = group.getFirst();
        return line.getRoundNo() == 1 && LocnerCountScope.total(group).compareTo(line.getGroupQty()) != 0;
    }

    /** 复盘只替换受影响分组。历史快照放入关联复盘单，原盘点单是唯一的过账主体。 */
    public boolean refresh(LocnerCount count, Warehouse warehouse, List<LocnerCountItem> rows, Set<String> requested) {
        var groups = LocnerCountScope.groups(rows);
        if (!groups.keySet().containsAll(requested)) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "复盘组不属于该单据");
        }
        var bins = rows.stream().map(LocnerCountItem::getWareBinId).collect(Collectors.toSet());
        var current = locnerCountScope.snapshot(count, warehouse, bins);
        var pending = changed(rows, current);
        var baseline = rows.stream().map(LocnerCountScope::key).collect(Collectors.toSet());
        var added = current.stream().filter(line -> !baseline.contains(LocnerCountScope.key(line))).toList();
        if (Boolean.TRUE.equals(count.getFreezeScope()) && (!pending.isEmpty() || !added.isEmpty())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT, "冻结盘点范围已变更，请取消后重新生成计划");
        }
        pending.addAll(requested);
        groups.forEach((id, group) -> {
            if (needsRecount(group)) {
                pending.add(id);
            }
        });
        if (pending.isEmpty() && added.isEmpty()) {
            return false;
        }
        var archive = locnerCountConvert.toArchive(count);
        archive.setLocnerCountNo(countService.getNextNumber(warehouse));
        if (!countService.save(archive)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
        var newRows = new ArrayList<>(added);
        var live = current.stream().collect(Collectors.groupingBy(LocnerCountScope::key));
        for (var id : pending) {
            var group = groups.get(id);
            var first = group.getFirst();
            var next = live.get(LocnerCountScope.key(first));
            if (next == null) {
                // 已移空的商品需再次盘实物。底账为零，发现实物按盘盈确认。
                var empty = locnerCountItemConvert.archive(first);
                empty.setStockItemId(null);
                empty.setStockVersion(null);
                empty.setStockQty(BigDecimal.ZERO);
                empty.setStockPiece(null);
                empty.setStockVolume(null);
                empty.setStockGrossWeight(null);
                empty.setStockNetWeight(null);
                empty.setStockArea(null);
                next = List.of(empty);
            }
            for (var row : group) {
                var copy = locnerCountItemConvert.archive(row);
                copy.setLocnerCountId(archive.getLocnerCountId());
                if (!itemService.save(copy) || !itemService.deleteById(row.getLocnerCountItemId())) {
                    throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
                }
            }
            var newGroup = IdUtil.fastSimpleUUID();
            for (var line : next) {
                line.setCountGroupId(newGroup);
                line.setRoundNo(first.getRoundNo() + 1);
                line.setGroupQty(null);
                line.setRequestKey(null);
                line.setRequestHash(null);
                line.setCountTime(null);
                line.setCountId(null);
                line.setLocnerCountStatus(LocnerCountStatusEnum.PLANNED);
                if (Boolean.TRUE.equals(count.getFreezeScope())) {
                    var old = group.stream().filter(source -> Objects.equals(source.getStockItemId(), line.getStockItemId()))
                            .findFirst().orElseThrow();
                    line.setFrozen(old.getFrozen());
                    line.setLocnerFrozenItemId(old.getLocnerFrozenItemId());
                }
                newRows.add(line);
            }
        }
        for (var row : newRows) {
            row.setLocnerCountId(count.getLocnerCountId());
            row.setRecountId(archive.getLocnerCountId());
        }
        saveLines(newRows);
        count.setLocnerCountStatus(LocnerCountStatusEnum.PLANNED);
        return true;
    }
}
