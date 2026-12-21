package com.joeableframework.ecwms.modules.rule.facade.support;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Pack;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Sku;
import com.joeableframework.ecwms.modules.basedata.domain.entity.SkuPack;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Unit;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareZone;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.IPackService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuPackService;
import com.joeableframework.ecwms.modules.basedata.service.IUnitService;
import com.joeableframework.ecwms.modules.basedata.service.IWareBinService;
import com.joeableframework.ecwms.modules.basedata.service.IWareZoneService;
import com.joeableframework.ecwms.modules.rule.catalog.RuleCatalog;
import com.joeableframework.ecwms.modules.rule.catalog.RuleKind;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.OrderSample;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleSimulateParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.StockSample;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleRow;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleTrial;
import com.joeableframework.ecwms.modules.rule.engine.RuleMatch;
import com.joeableframework.ecwms.modules.rule.engine.Scenario;
import com.joeableframework.ecwms.modules.rule.engine.pick.PickRuleEngine;
import com.joeableframework.ecwms.modules.rule.engine.put.PutRuleEngine;
import com.joeableframework.ecwms.modules.rule.engine.wave.WaveRuleEngine;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** 只装载当前仓库授权资料。库存、占用、订单全部由本次请求提供。 */
@Component
@RequiredArgsConstructor
public class RuleSimulator {

    private final DataAccessScope dataAccessScope;
    private final RuleCatalogLoader catalogLoader;
    private final IPackService packService;
    private final ISkuPackService skuPackService;
    private final IWareBinService binService;
    private final IWareZoneService zoneService;
    private final IUnitService unitService;
    private final PutRuleEngine put;
    private final PickRuleEngine pick;
    private final WaveRuleEngine wave;

    RuleTrial compute(RuleCatalog catalog, RuleSimulateParam input, List<RuleRow> candidates,
                      Consumer<RuleRow> prepare) {
        String warehouseId = input.getWarehouseId();
        Warehouse warehouse = dataAccessScope.requireWarehouse(warehouseId);
        if (input.getDraft() != null && !warehouseId.equals(input.getDraft().getWarehouseId())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "指定规则与试算仓库不符");
        }
        var now = ZonedDateTime.now(ZoneId.of(warehouse.getTimeZone()));
        if (catalog.kind() == RuleKind.WAVE) {
            var orders = Objects.requireNonNullElse(input.getOrders(), List.<OrderSample>of());
            orders.stream().map(OrderSample::getEntrusterId).distinct().forEach(id -> dataAccessScope.requireService(warehouseId, id));
            orders.stream().map(OrderSample::getCarrierId).distinct().forEach(catalogLoader::requireCarrier);
            var trial = wave.compute(candidates, input, now, prepare);
            var ids = trial.getWaves().stream().flatMap(group -> Stream.of(group.getEntrusterId(), group.getCarrierId()))
                    .collect(Collectors.toSet());
            if (!ids.isEmpty()) {
                trial.setCustomerNames(catalogLoader.customerNames(ids));
            }
            return trial;
        }
        if (StrUtil.hasBlank(input.getEntrusterId(), input.getSkuId(), input.getShipperId()) || input.getQty() == null
                || input.getBonded() == null || input.getQcStatus() == null) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请填写委托人、商品、货主、数量、保税和质检状态");
        }
        dataAccessScope.requireService(warehouseId, input.getEntrusterId());
        var sku = catalogLoader.requireProduct(input.getEntrusterId(), input.getSkuId());
        var rule = RuleMatch.select(candidates, warehouseId, input.getEntrusterId(), input.getSkuId(), null)
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_ARGUMENT, "没有匹配的作业规则"));
        prepare.accept(rule);
        var pack = requirePack(input, sku);
        if (catalog.kind() == RuleKind.PUT && input.getPackId() == null) {
            input.setPackId(pack.getPackId());
        }
        var login = SecurityUtil.requireLoginUser();
        var bins = binService.list(Wrappers.<WareBin>lambdaQuery().eq(WareBin::getWarehouseId, warehouseId)).stream()
                .filter(bin -> DataAccessScope.visible(login, bin.getSysOrgCode(), bin.getCreateId()))
                .collect(Collectors.toMap(WareBin::getWareBinId, Function.identity()));
        var zones = zoneService.list(Wrappers.<WareZone>lambdaQuery().eq(WareZone::getWarehouseId, warehouseId)).stream()
                .filter(zone -> DataAccessScope.visible(login, zone.getSysOrgCode(), zone.getCreateId()))
                .collect(Collectors.toMap(WareZone::getWareZoneId, Function.identity()));
        var units = unitService.list(Wrappers.<Unit>lambdaQuery().eq(Unit::getEnabled, true)).stream()
                .collect(Collectors.toMap(Unit::getUnitCode, Function.identity()));
        var main = units.get(sku.getQtyUnit());
        if (main == null || input.getQty().stripTrailingZeros().scale() > main.getDecimalPlaces()) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请检查商品主单位及数量精度");
        }
        var scenario = new Scenario(rule, input, sku, pack, bins, zones, units, now.toLocalDate());
        return catalog.kind() == RuleKind.PUT ? put.compute(scenario) : pick.compute(scenario);
    }

    private Pack requirePack(RuleSimulateParam input, Sku sku) {
        var packId = Objects.requireNonNullElse(input.getPackId(), sku.getPackId());
        var ids = skuPackService.listBySkuId(sku.getSkuId()).stream().filter(SkuPack::getEnabled)
                .map(SkuPack::getPackId).collect(Collectors.toSet());
        if (!ids.contains(packId)) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "商品未启用所选包装");
        }
        var packs = packService.listByIds(ids).stream().filter(Pack::getEnabled)
                .collect(Collectors.toMap(Pack::getPackId, Function.identity()));
        if (!packs.containsKey(packId)) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "商品包装不可用");
        }
        for (var row : Objects.requireNonNullElse(input.getStocks(), List.<StockSample>of())) {
            if (!sku.getSkuId().equals(row.getSkuId())) {
                continue;
            }
            var pack = packs.get(Objects.requireNonNullElse(row.getPackId(), packId));
            if (pack == null) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "库存来源包装不属于该商品");
            }
            if (row.getPackId() == null) {
                row.setPackId(packId);
            }
            if (row.getCartonQty() == null) {
                row.setCartonQty(pack.getOuterQty());
            }
            if (row.getPalletQty() == null) {
                row.setPalletQty(pack.getPalletQty());
            }
        }
        return packs.get(packId);
    }
}
