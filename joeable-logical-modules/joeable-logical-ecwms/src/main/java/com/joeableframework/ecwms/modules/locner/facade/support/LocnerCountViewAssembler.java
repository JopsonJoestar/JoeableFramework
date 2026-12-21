package com.joeableframework.ecwms.modules.locner.facade.support;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.ecwms.common.enums.LocnerCountMethodEnum;
import com.joeableframework.ecwms.common.enums.LocnerCountStatusEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.directory.AuditNameResolver;
import com.joeableframework.ecwms.modules.basedata.directory.BusinessDirectory;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Pack;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Sku;
import com.joeableframework.ecwms.modules.basedata.domain.entity.SkuBarcode;
import com.joeableframework.ecwms.modules.basedata.domain.entity.SkuPack;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.IPackService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuBarcodeService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuPackService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuService;
import com.joeableframework.ecwms.modules.basedata.service.IWareBinService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseService;
import com.joeableframework.ecwms.modules.locner.convert.LocnerCountConvert;
import com.joeableframework.ecwms.modules.locner.convert.LocnerCountItemConvert;
import com.joeableframework.ecwms.modules.locner.domain.dto.result.CountGroup;
import com.joeableframework.ecwms.modules.locner.domain.dto.result.CountRound;
import com.joeableframework.ecwms.modules.locner.domain.dto.result.CountSource;
import com.joeableframework.ecwms.modules.locner.domain.dto.result.LocnerCountDetail;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerCount;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerCountItem;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerFrozenItem;
import com.joeableframework.ecwms.modules.locner.guard.LocnerCountGuard;
import com.joeableframework.ecwms.modules.locner.service.ILocnerCountItemService;
import com.joeableframework.ecwms.modules.locner.service.ILocnerCountService;
import com.joeableframework.ecwms.modules.locner.service.ILocnerFrozenItemService;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockOrigin;
import com.joeableframework.ecwms.modules.stock.service.IStockItemService;
import com.joeableframework.ecwms.modules.stock.service.IStockOriginService;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
@RequiredArgsConstructor
public class LocnerCountViewAssembler {

    private final BusinessDirectory directory;
    private final IWarehouseService warehouseService;
    private final IWareBinService binService;
    private final ICustomerService customerService;
    private final ISkuService skuService;
    private final IPackService packService;
    private final ISkuPackService skuPackService;
    private final ISkuBarcodeService barcodeService;
    private final IStockItemService stockService;
    private final IStockOriginService originService;
    private final ILocnerFrozenItemService freezeService;
    private final ILocnerCountService countService;
    private final ILocnerCountItemService lineService;
    private final LocnerCountRoundTracker locnerCountRoundTracker;
    private final LocnerCountConvert locnerCountConvert;
    private final LocnerCountItemConvert locnerCountItemConvert;
    private final DataAccessScope dataAccessScope;
    private final AuditNameResolver auditNameResolver;
    private final LocnerCountGuard locnerCountGuard;

    public List<LocnerCountDetail> summaries(List<LocnerCount> counts) {
        if (counts.isEmpty()) {
            return List.of();
        }
        var user = SecurityUtil.requireLoginUser().getSysUserId();
        var ids = counts.stream().flatMap(row -> Stream.of(row.getCounterId(), row.getAuditId()))
                .filter(Objects::nonNull).distinct().toList();
        var people = ids.isEmpty() ? Map.<String, String>of() : directory.listUserNames(ids);
        var names = warehouseService.listByIds(counts.stream().map(LocnerCount::getWarehouseId).distinct().toList())
                .stream().collect(Collectors.toMap(Warehouse::getWarehouseId, Warehouse::getWarehouseName));
        var result = counts.stream().map(count -> {
            var dto = locnerCountConvert.toDetail(count);
            dto.setWarehouseName(names.get(count.getWarehouseId()));
            dto.setArchived(count.getParentCountId() != null);
            if (count.getCounterId() != null) {
                dto.setCounterName(people.get(count.getCounterId()));
            }
            if (count.getAuditId() != null) {
                dto.setAuditName(people.get(count.getAuditId()));
            }
            dto.setClaimed(user.equals(count.getCounterId()));
            dto.setOccupied(count.getCounterId() != null && !dto.getClaimed());
            return dto;
        }).toList();
        auditNameResolver.fillAudit(result);
        return result;
    }

    public LocnerCountDetail detail(LocnerCount count, String barcode, boolean web) {
        var data = summaries(List.of(count)).getFirst();
        boolean blind = count.getLocnerCountMethod() == LocnerCountMethodEnum.BLIND;
        boolean reviewer = web && !data.getClaimed() && dataAccessScope.hasPermission("Ecwms:Locner:Count:Settle")
                && (count.getCounterId() != null || count.getLocnerCountStatus() == LocnerCountStatusEnum.COMPLETED);
        if (!blind || reviewer) {
            locnerCountGuard.checkRead(count.getWarehouseId());
        }
        if (blind && !data.getClaimed() && !reviewer) {
            data.setGroups(List.of());
            return data;
        }
        boolean showBook = !blind || reviewer;
        var rows = locnerCountRoundTracker.items(count.getLocnerCountId());
        data.setGroups(groups(rows, barcode, showBook, showBook && web));
        if (web && showBook && count.getParentCountId() == null) {
            var archives = countService.list(Wrappers.<LocnerCount>lambdaQuery()
                    .eq(LocnerCount::getParentCountId, count.getLocnerCountId())
                    .orderByAsc(LocnerCount::getLocnerCountNo));
            if (!archives.isEmpty()) {
                var items = lineService.list(Wrappers.<LocnerCountItem>lambdaQuery()
                        .in(LocnerCountItem::getLocnerCountId, archives.stream().map(LocnerCount::getLocnerCountId).toList()));
                var byGroup = groups(items, null, true, false).stream()
                        .collect(Collectors.toMap(CountGroup::getCountGroupId, Function.identity()));
                var byHeader = items.stream().collect(Collectors.groupingBy(LocnerCountItem::getLocnerCountId));
                data.setHistory(archives.stream().map(archive -> {
                    var round = new CountRound();
                    round.setLocnerCountNo(archive.getLocnerCountNo());
                    round.setGroups(byHeader.getOrDefault(archive.getLocnerCountId(), List.of()).stream()
                            .map(LocnerCountItem::getCountGroupId).distinct().map(byGroup::get).toList());
                    return round;
                }).toList());
            }
        }
        return data;
    }

    private List<CountGroup> groups(List<LocnerCountItem> rows, String barcode, boolean showBook, boolean showSources) {
        if (rows.isEmpty()) {
            return List.of();
        }
        var bins = binService.listByIds(rows.stream().map(LocnerCountItem::getWareBinId).distinct().toList())
                .stream().collect(Collectors.toMap(WareBin::getWareBinId, Function.identity()));
        var skus = skuService.listByIds(rows.stream().map(LocnerCountItem::getSkuId).filter(Objects::nonNull).distinct().toList())
                .stream().collect(Collectors.toMap(Sku::getSkuId, Function.identity()));
        var names = customerService.listByIds(rows.stream().flatMap(row -> Stream.of(row.getShipperId(), row.getEntrusterId()))
                        .filter(Objects::nonNull).distinct().toList())
                .stream().collect(Collectors.toMap(Customer::getCustomerId, Customer::getCustomerName));
        var packs = packService.listByIds(rows.stream().map(LocnerCountItem::getPackId).filter(Objects::nonNull).distinct().toList())
                .stream().collect(Collectors.toMap(Pack::getPackId, Function.identity()));
        var matches = scan(barcode, skus, packs);
        var sources = showSources ? sources(rows) : Map.<String, CountSource>of();
        List<CountGroup> result = new ArrayList<>();
        for (var group : LocnerCountScope.groups(rows).values()) {
            var row = group.getFirst();
            var sku = skus.get(row.getSkuId());
            var bin = bins.get(row.getWareBinId());
            var pack = packs.get(row.getPackId());
            var dto = locnerCountItemConvert.toGroup(row);
            dto.setShipperName(names.get(row.getShipperId()));
            dto.setEntrusterName(names.get(row.getEntrusterId()));
            if (sku != null) {
                dto.setSkuCode(sku.getSkuCode());
                dto.setSkuName(sku.getSkuName());
            }
            if (pack != null) {
                dto.setPackName(pack.getPackName());
            }
            if (StrUtil.isNotBlank(barcode)) {
                var qty = matches.get(row.getSkuId() + "/" + row.getPackId());
                if (qty == null && !barcode.equals(row.getWareBinCode()) && !barcode.equals(row.getPalletNo())
                        && !barcode.equals(dto.getSkuCode()) && (bin == null || !barcode.equals(bin.getWareBinBarcode()))) {
                    continue;
                }
                dto.setScanQty(qty);
            }
            dto.setStockQty(showBook ? LocnerCountScope.total(group) : null);
            if (showSources) {
                dto.setSources(group.stream().map(line -> sources.get(line.getLocnerCountItemId()))
                        .filter(Objects::nonNull).toList());
            }
            result.add(dto);
        }
        return result;
    }

    private Map<String, BigDecimal> scan(String code, Map<String, Sku> skus, Map<String, Pack> packs) {
        if (StrUtil.isBlank(code) || skus.isEmpty()) {
            return Map.of();
        }
        var codes = barcodeService.list(Wrappers.<SkuBarcode>lambdaQuery().eq(SkuBarcode::getBarcode, code)
                .eq(SkuBarcode::getEnabled, true).in(SkuBarcode::getSkuId, skus.keySet()));
        var links = skuPackService.listByIds(codes.stream().map(SkuBarcode::getSkuPackId).toList()).stream()
                .filter(link -> Boolean.TRUE.equals(link.getEnabled()) && packs.containsKey(link.getPackId()))
                .collect(Collectors.toMap(SkuPack::getSkuPackId, SkuPack::getPackId));
        return codes.stream().filter(item -> links.containsKey(item.getSkuPackId())).collect(Collectors.toMap(
                item -> item.getSkuId() + "/" + links.get(item.getSkuPackId()), item -> {
                    var pack = packs.get(links.get(item.getSkuPackId()));
                    return switch (item.getPackLevel()) {
                        case MAIN -> BigDecimal.ONE;
                        case INNER -> pack.getInnerQty();
                        case OUTER -> pack.getOuterQty();
                        case PALLET -> pack.getPalletQty();
                    };
                }));
    }

    private Map<String, CountSource> sources(List<LocnerCountItem> rows) {
        var stocks = stockService.listByIds(rows.stream().map(LocnerCountItem::getStockItemId)
                        .filter(Objects::nonNull).distinct().toList()).stream()
                .collect(Collectors.toMap(StockItem::getStockItemId, Function.identity()));
        stocks.values().forEach(stock -> dataAccessScope.requireVisible(stock.getSysOrgCode(), stock.getCreateId()));
        var origins = originService.listByIds(stocks.values().stream().map(StockItem::getStockOriginId).distinct().toList())
                .stream().collect(Collectors.toMap(StockOrigin::getStockOriginId, Function.identity()));
        var frozen = freezeService.listByIds(rows.stream().map(LocnerCountItem::getLocnerFrozenItemId)
                        .filter(Objects::nonNull).toList()).stream().collect(Collectors.toMap(
                        LocnerFrozenItem::getLocnerFrozenItemId, line -> line.getFrozenQty().subtract(line.getUnfrozenQty())));
        return rows.stream().filter(line -> stocks.containsKey(line.getStockItemId())).collect(Collectors.toMap(
                LocnerCountItem::getLocnerCountItemId, row -> {
                    var dto = new CountSource();
                    var stock = stocks.get(row.getStockItemId());
                    dto.setLocnerCountItemId(row.getLocnerCountItemId());
                    dto.setStockItemId(row.getStockItemId());
                    dto.setStockOriginId(stock.getStockOriginId());
                    dto.setStockQty(row.getStockQty());
                    dto.setReceiveTime(origins.get(stock.getStockOriginId()).getReceiveTime());
                    dto.setLossQty(row.getLossQty());
                    dto.setMaxLossQty(stock.getStockQty().subtract(stock.getUsedQty()).subtract(stock.getFrozenQty())
                            .add(frozen.getOrDefault(row.getLocnerFrozenItemId(), BigDecimal.ZERO)));
                    return dto;
                }));
    }
}
