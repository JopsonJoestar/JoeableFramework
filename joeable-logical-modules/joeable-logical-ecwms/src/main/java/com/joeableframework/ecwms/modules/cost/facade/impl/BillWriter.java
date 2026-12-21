package com.joeableframework.ecwms.modules.cost.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CostGenerationEnum;
import com.joeableframework.ecwms.common.enums.CostStatusEnum;
import com.joeableframework.ecwms.common.enums.CostTypeEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Warehouse;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.cost.convert.CostConvert;
import com.joeableframework.ecwms.modules.cost.convert.CostItemConvert;
import com.joeableframework.ecwms.modules.cost.convert.CostItemRateConvert;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.BillActionParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.BillRecord;
import com.joeableframework.ecwms.modules.cost.domain.entity.Cost;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostItem;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostItemRate;
import com.joeableframework.ecwms.modules.cost.engine.CostContext;
import com.joeableframework.ecwms.modules.cost.engine.CostLine;
import com.joeableframework.ecwms.modules.cost.engine.CostPeriod;
import com.joeableframework.ecwms.modules.cost.engine.CostProgress;
import com.joeableframework.ecwms.modules.cost.service.ICostContractService;
import com.joeableframework.ecwms.modules.cost.service.ICostItemRateService;
import com.joeableframework.ecwms.modules.cost.service.ICostItemService;
import com.joeableframework.ecwms.modules.cost.service.ICostService;
import com.joeableframework.ecwms.modules.stock.service.StockCapacity;
import com.joeableframework.security.util.SecurityUtil;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 所有写操作先持有仓库行锁。单据变更、费用明细、历史记录及快照由同一外层事务提交。 */
@Component
@RequiredArgsConstructor
class BillWriter {

    private final StockCapacity stockCapacity;
    private final BaseAccess access;
    private final ICostContractService costContractService;
    private final ICostService costService;
    private final ICostItemService costItemService;
    private final ICostItemRateService costItemRateService;
    private final ICustomerService customerService;
    private final CostConvert costConvert;
    private final CostItemConvert costItemConvert;
    private final CostItemRateConvert costItemRateConvert;
    private final JsonMapper jsonMapper;

    @Getter
    @Setter
    private static class History {
        private List<BillRecord> records = new ArrayList<>();
        private List<Map<String, String>> requests = new ArrayList<>();
    }

    Warehouse lock(String warehouseId, String contractId) {
        var warehouse = stockCapacity.lockWarehouse(warehouseId);
        var contract = costContractService.lock(contractId);
        if (!warehouseId.equals(contract.getWarehouseId())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "合同不属于当前仓库");
        }
        access.requireVisible(contract.getSysOrgCode(), contract.getCreateId());
        return warehouse;
    }

    Cost visible(String costId) {
        var bill = costService.getOptById(costId).orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        access.requireVisible(bill.getSysOrgCode(), bill.getCreateId());
        return bill;
    }

    Cost current(String warehouseId, String costId, Long version) {
        var bill = visible(costId);
        if (!warehouseId.equals(bill.getWarehouseId()) || !Objects.equals(version, bill.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return bill;
    }

    Cost normal(String contractId, CostPeriod period) {
        var bill = costService.getNormalBill(contractId, period.start().atStartOfDay(), period.end().atStartOfDay())
                .orElse(null);
        if (bill != null) {
            access.requireVisible(bill.getSysOrgCode(), bill.getCreateId());
        }
        return bill;
    }

    Cost newBill(CostContext context, CostPeriod period) {
        var bill = costConvert.toEntity(context.contract());
        var customer = customerService.getOptById(bill.getCostCustomerId())
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_ARGUMENT, "结算客户不存在"));
        bill.setCostCustomerName(customer.getCustomerName());
        bill.setDecimalPlaces(context.currency().getDecimalPlaces());
        bill.setCostStartTime(period.start().atStartOfDay());
        bill.setCostEndTime(period.end().atStartOfDay());
        return bill;
    }

    private History history(Cost bill) {
        return bill.getReconcileJson() == null ? new History()
                : jsonMapper.readValue(bill.getReconcileJson(), History.class);
    }

    List<BillRecord> records(Cost bill) {
        return List.copyOf(history(bill).getRecords());
    }

    Cost replay(String contractId, String key, String hash) {
        var previous = costService.getByExecution(contractId, key).orElse(null);
        if (previous == null) {
            return null;
        }
        access.requireVisible(previous.getSysOrgCode(), previous.getCreateId());
        boolean same = key.equals(previous.getEventKey()) ? hash.equals(previous.getRequestHash())
                : history(previous).getRequests().contains(Map.of("eventKey", key, "hash", hash));
        if (!same) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "执行键已使用且请求内容不同");
        }
        return previous;
    }

    void transition(Cost bill, CostStatusEnum next, BillActionParam param) {
        CostProgress.advance(bill, next);
        var history = history(bill);
        var record = new BillRecord();
        record.setOperatorId(SecurityUtil.requireLoginUser().getSysUserId());
        record.setTime(LocalDateTime.now());
        record.setContactName(param.getContactName());
        record.setConfirmDate(param.getConfirmDate());
        record.setRemark(param.getRemark());
        record.setStatus(next);
        history.getRecords().add(record);
        bill.setReconcileJson(jsonMapper.writeValueAsString(history));
        if (next == CostStatusEnum.AUDITED) {
            bill.setAuditId(record.getOperatorId());
            bill.setAuditTime(record.getTime());
        } else if (next == CostStatusEnum.CONFIRMED) {
            bill.setContactName(param.getContactName());
            bill.setConfirmTime(param.getConfirmDate().atStartOfDay());
            bill.setConfirmId(record.getOperatorId());
        } else if (next == CostStatusEnum.VOID) {
            cancelItems(costItemService.listBillItems(bill.getCostId(), false), param.getRemark());
        }
        if (!costService.updateById(bill)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }

    void cancelItems(List<CostItem> items, String reason) {
        var operator = SecurityUtil.requireLoginUser().getSysUserId();
        for (var item : items) {
            if (!costItemService.updateCancelled(item, operator, reason)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
        }
    }

    CostItemRate snapshot(String itemId) {
        return costItemRateService.getOneOpt(Wrappers.<CostItemRate>lambdaQuery()
                        .eq(CostItemRate::getCostItemId, itemId))
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "找不到对应费用快照"));
    }

    CostLine adjustment(CostItem source, CostLine next, BigDecimal change, BigDecimal posted, String reason) {
        var line = next == null
                ? new CostLine(costItemConvert.toAdjustment(source),
                        costItemRateConvert.toAdjustment(snapshot(source.getCostItemId())), List.of()) : next;
        var item = line.item();
        if (source != null) {
            item.setOriginalItemId(source.getCostItemId());
        }
        item.setGenerationType(CostGenerationEnum.RECALCULATED);
        item.setAdjustAmount(change);
        item.setAdjustReason(reason);
        item.setAmount(change);
        var evidence = line.snapshot();
        var price = evidence.getCalculationJson() == null ? jsonMapper.createObjectNode()
                : jsonMapper.readTree(evidence.getCalculationJson());
        evidence.setCalculationJson(jsonMapper.writeValueAsString(Map.of(
                "previous", posted, "difference", change, "revised", posted.add(change),
                "reason", reason, "pricing", price)));
        return line;
    }

    void save(Warehouse warehouse, Cost bill, String key, String hash, List<CostLine> newLines) {
        boolean creating = bill.getCostId() == null;
        var items = new ArrayList<CostItem>();
        if (creating) {
            bill.setCostNo(costService.getNextNumber(warehouse.getWarehouseCode(), warehouse.getTimeZone()));
            bill.setEventKey(key);
            bill.setRequestHash(hash);
        } else {
            items.addAll(costItemService.listBillItems(bill.getCostId(), false));
            var history = history(bill);
            history.getRequests().add(Map.of("eventKey", key, "hash", hash));
            bill.setReconcileJson(jsonMapper.writeValueAsString(history));
        }
        var keys = newLines.stream().map(line -> line.item().getBillingKey()).distinct().toList();
        if (keys.size() != newLines.size() || keys.stream().anyMatch(Objects::isNull)) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "计费键重复或缺失");
        }
        var revisions = costItemService.listLastRevisions(keys).stream()
                .collect(Collectors.toMap(CostItem::getBillingKey, Function.identity()));
        newLines.forEach(line -> items.add(line.item()));
        CostProgress.total(bill, items);
        if (!(creating ? costService.save(bill) : costService.updateById(bill))) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
        for (var line : newLines) {
            var item = line.item();
            var previous = revisions.get(item.getBillingKey());
            if (previous != null) {
                if (bill.getCostType() == CostTypeEnum.NORMAL && previous.getCancelTime() == null) {
                    throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "当前计费事实已生成有效费用");
                }
                item.setPreviousItemId(previous.getCostItemId());
                if (item.getGenerationType() == CostGenerationEnum.AUTOMATIC) {
                    item.setGenerationType(CostGenerationEnum.RECALCULATED);
                }
            }
            item.setRevisionNo(previous == null ? 1 : previous.getRevisionNo() + 1);
            item.setCostId(bill.getCostId());
            item.setSysOrgCode(bill.getSysOrgCode());
            if (line.days().size() == 1) {
                item.setCostRentDayId(line.days().getFirst().getCostRentDayId());
            }
            if (!line.days().isEmpty()) {
                var days = line.days().stream().map(day -> Map.of("costRentDayId", day.getCostRentDayId(),
                        "rentDate", day.getRentDate(), "revisionNo", day.getRevisionNo())).toList();
                var facts = item.getSourceJson() == null ? jsonMapper.createObjectNode() : jsonMapper.readTree(item.getSourceJson());
                item.setSourceJson(jsonMapper.writeValueAsString(Map.of("days", days, "facts", facts)));
            }
            if (!costItemService.save(item)) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
            }
            var snapshot = line.snapshot();
            snapshot.setCostItemId(item.getCostItemId());
            snapshot.setSysOrgCode(bill.getSysOrgCode());
            if (!costItemRateService.save(snapshot)) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
            }
        }
    }
}
