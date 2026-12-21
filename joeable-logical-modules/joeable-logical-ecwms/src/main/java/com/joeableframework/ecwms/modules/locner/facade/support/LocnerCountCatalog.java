package com.joeableframework.ecwms.modules.locner.facade.support;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import com.joeableframework.ecwms.common.enums.LocnerCountStatusEnum;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.common.enums.WareZoneModeEnum;
import com.joeableframework.ecwms.common.enums.WareZoneTypeEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.catalog.SkuCatalog;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.domain.entity.CustomerRelation;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Pack;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Sku;
import com.joeableframework.ecwms.modules.basedata.domain.entity.SkuBarcode;
import com.joeableframework.ecwms.modules.basedata.domain.entity.SkuPack;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WarehouseEntruster;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerRelationService;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.IPackService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuBarcodeService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuPackService;
import com.joeableframework.ecwms.modules.basedata.service.ISkuService;
import com.joeableframework.ecwms.modules.basedata.service.IWareBinService;
import com.joeableframework.ecwms.modules.basedata.service.IWareZoneService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseEntrusterService;
import com.joeableframework.ecwms.modules.locner.convert.LocnerCountItemConvert;
import com.joeableframework.ecwms.modules.locner.domain.dto.param.CountReadingParam;
import com.joeableframework.ecwms.modules.locner.domain.dto.result.CountOption;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerCount;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerCountItem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class LocnerCountCatalog {

    private final DataAccessScope dataAccessScope;
    private final SkuCatalog skuCatalog;
    private final IWareBinService binService;
    private final IWareZoneService zoneService;
    private final ISkuService skuService;
    private final ISkuBarcodeService barcodeService;
    private final ISkuPackService skuPackService;
    private final IPackService packService;
    private final ICustomerRelationService relationService;
    private final ICustomerService customerService;
    private final IWarehouseEntrusterService service;
    private final LocnerCountItemConvert locnerCountItemConvert;

    public List<CountOption> options(LocnerCount count, String barcode) {
        if (StrUtil.isBlank(barcode)) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请输入商品编码或包装条码");
        }
        var clients = service.list(Wrappers.<WarehouseEntruster>lambdaQuery()
                .eq(WarehouseEntruster::getWarehouseId, count.getWarehouseId())
                .eq(count.getEntrusterId() != null, WarehouseEntruster::getEntrusterId, count.getEntrusterId())
                .eq(WarehouseEntruster::getEnabled, true)).stream().map(WarehouseEntruster::getEntrusterId).toList();
        if (clients.isEmpty()) {
            return List.of();
        }
        var matches = barcodeService.list(Wrappers.<SkuBarcode>lambdaQuery().in(SkuBarcode::getEntrusterId, clients)
                .eq(SkuBarcode::getBarcode, barcode).eq(SkuBarcode::getEnabled, true));
        var ids = matches.stream().map(SkuBarcode::getSkuId).toList();
        var products = skuService.list(Wrappers.<Sku>lambdaQuery().in(Sku::getEntrusterId, clients)
                        .eq(count.getSkuId() != null, Sku::getSkuId, count.getSkuId()).eq(Sku::getEnabled, true)
                        .and(q -> q.eq(Sku::getSkuCode, barcode).or().eq(Sku::getCustomerSkuCode, barcode)
                                .or(!ids.isEmpty()).in(!ids.isEmpty(), Sku::getSkuId, ids)))
                .stream().collect(Collectors.toMap(Sku::getSkuId, Function.identity()));
        if (products.isEmpty()) {
            return List.of();
        }
        var bindings = skuPackService.list(Wrappers.<SkuPack>lambdaQuery().in(SkuPack::getSkuId, products.keySet())
                .eq(SkuPack::getEnabled, true));
        var packs = packService.listByIds(bindings.stream().map(SkuPack::getPackId).distinct().toList())
                .stream().filter(pack -> Boolean.TRUE.equals(pack.getEnabled()))
                .collect(Collectors.toMap(Pack::getPackId, Pack::getPackName));
        var relations = relationService.list(Wrappers.<CustomerRelation>lambdaQuery()
                .in(CustomerRelation::getEntrusterId, products.values().stream().map(Sku::getEntrusterId).distinct().toList())
                .eq(count.getShipperId() != null, CustomerRelation::getCustomerId, count.getShipperId())
                .eq(CustomerRelation::getCustomerType, CustomerTypeEnum.SHIPPER).eq(CustomerRelation::getEnabled, true));
        var owners = customerService.listByIds(relations.stream().map(CustomerRelation::getCustomerId).distinct().toList())
                .stream().filter(customer -> Boolean.TRUE.equals(customer.getEnabled()))
                .collect(Collectors.toMap(Customer::getCustomerId, Customer::getCustomerName));
        List<CountOption> result = new ArrayList<>();
        for (var binding : bindings) {
            var sku = products.get(binding.getSkuId());
            if (!packs.containsKey(binding.getPackId()) || !barcode.equals(sku.getSkuCode())
                    && !barcode.equals(sku.getCustomerSkuCode()) && matches.stream().noneMatch(
                    match -> binding.getSkuPackId().equals(match.getSkuPackId()))) {
                continue;
            }
            for (var relation : relations) {
                if (sku.getEntrusterId().equals(relation.getEntrusterId()) && owners.containsKey(relation.getCustomerId())) {
                    CountOption option = new CountOption();
                    option.setSkuId(sku.getSkuId());
                    option.setSkuCode(sku.getSkuCode());
                    option.setSkuName(sku.getSkuName());
                    option.setQtyUnit(sku.getQtyUnit());
                    option.setPackId(binding.getPackId());
                    option.setPackName(packs.get(binding.getPackId()));
                    option.setEntrusterId(sku.getEntrusterId());
                    option.setShipperId(relation.getCustomerId());
                    option.setShipperName(owners.get(relation.getCustomerId()));
                    result.add(option);
                }
            }
        }
        return result;
    }

    LocnerCountItem supplement(LocnerCount count, List<LocnerCountItem> rows, CountReadingParam reading) {
        if (reading.getQty().signum() <= 0 || reading.getSkuId() == null || reading.getShipperId() == null
                || reading.getPackId() == null || reading.getQcStatus() == null || reading.getWareBinId() == null
                || rows.stream().noneMatch(row -> reading.getWareBinId().equals(row.getWareBinId()))) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请补齐盘盈商品、包装、货主、品质、范围内库位和正数");
        }
        var sku = skuService.getOptById(reading.getSkuId())
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_REFERENCE, "商品不存在"));
        if (count.getEntrusterId() != null && !count.getEntrusterId().equals(sku.getEntrusterId())
                || count.getSkuId() != null && !count.getSkuId().equals(sku.getSkuId())
                || count.getShipperId() != null && !count.getShipperId().equals(reading.getShipperId())
                || count.getSupplierId() != null && reading.getSupplierId() != null
                && !count.getSupplierId().equals(reading.getSupplierId())
                || count.getPalletNo() != null && !count.getPalletNo().equals(reading.getPalletNo())
                || count.getBatchNo() != null && !count.getBatchNo().equals(reading.getBatchNo())
                || count.getQcStatus() != null && count.getQcStatus() != reading.getQcStatus()) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "盘盈商品超出计划范围");
        }
        if (reading.getExpiryDate() != null && reading.getProductionDate() != null
                && reading.getExpiryDate().isBefore(reading.getProductionDate())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "到期日期不能早于生产日期");
        }
        var line = locnerCountItemConvert.extra(reading, sku);
        if (line.getSupplierId() == null) {
            line.setSupplierId(count.getSupplierId());
        }
        snapshot(count, line, reading.getQty());
        var bin = position(count, line);
        line.setWareBinCode(bin.getWareBinCode());
        line.setStockQty(BigDecimal.ZERO);
        line.setSysOrgCode(count.getSysOrgCode());
        line.setRoundNo(1);
        line.setCountGroupId(IdUtil.fastSimpleUUID());
        line.setLocnerCountId(count.getLocnerCountId());
        line.setLocnerCountStatus(LocnerCountStatusEnum.PLANNED);
        if (rows.stream().anyMatch(other -> LocnerCountScope.key(line).equals(LocnerCountScope.key(other)))) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "该商品已在盘点明细中，请修改原组实盘量");
        }
        return line;
    }

    public SkuCatalog.Snapshot snapshot(LocnerCount count, LocnerCountItem item, BigDecimal quantity) {
        dataAccessScope.requireService(count.getWarehouseId(), item.getEntrusterId());
        var result = skuCatalog.snapshot(item.getEntrusterId(), item.getShipperId(), item.getSupplierId(),
                item.getSkuId(), item.getPackId(), item.getPieceUnit(), null, quantity, null);
        if (!Objects.equals(item.getQtyUnit(), result.getSku().getQtyUnit())) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "商品主单位已经变更");
        }
        return result;
    }

    WareBin position(LocnerCount count, LocnerCountItem item) {
        var bin = binService.getOptById(item.getWareBinId())
                .filter(b -> Boolean.TRUE.equals(b.getEnabled()) && count.getWarehouseId().equals(b.getWarehouseId()))
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_REFERENCE, "盘盈库位无效或已停用"));
        var zone = zoneService.getOptById(bin.getWareZoneId())
                .filter(z -> Boolean.TRUE.equals(z.getEnabled()) && count.getWarehouseId().equals(z.getWarehouseId()))
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_REFERENCE, "盘盈库区无效或已停用"));
        boolean bonded = zone.getWareZoneMode() == WareZoneModeEnum.BONDED;
        var type = zone.getWareZoneType();
        boolean accepted = item.getQcStatus() == QcStatusEnum.NORMAL
                ? type == WareZoneTypeEnum.STORAGE || type == WareZoneTypeEnum.PICKING
                : type == WareZoneTypeEnum.DEFECTIVE || type == WareZoneTypeEnum.QUARANTINE;
        if (!accepted || item.getBonded() != null && bonded != item.getBonded()) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "盘盈库区品质或保税属性不匹配");
        }
        item.setBonded(bonded);
        return bin;
    }
}
