package com.joeableframework.ecwms.modules.cost.facade.impl;

import cn.hutool.core.util.StrUtil;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CostGenerationEnum;
import com.joeableframework.ecwms.common.enums.CostStatusEnum;
import com.joeableframework.ecwms.common.enums.CostTypeEnum;
import com.joeableframework.ecwms.modules.basedata.service.BaseAccess;
import com.joeableframework.ecwms.modules.cost.convert.CostConvert;
import com.joeableframework.ecwms.modules.cost.convert.CostItemConvert;
import com.joeableframework.ecwms.modules.cost.convert.CostItemRateConvert;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.BillActionParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.BillAdjustParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.BillManualParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.BillPageQuery;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.BillDetail;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.BillManualOption;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.BillRow;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.BillTrace;
import com.joeableframework.ecwms.modules.cost.engine.CostCatalog;
import com.joeableframework.ecwms.modules.cost.engine.CostPeriod;
import com.joeableframework.ecwms.modules.cost.engine.CostProgress;
import com.joeableframework.ecwms.modules.cost.facade.IBillFacade;
import com.joeableframework.ecwms.modules.cost.service.ICostItemService;
import com.joeableframework.ecwms.modules.cost.service.ICostService;
import com.joeableframework.ecwms.modules.locner.facade.impl.CountGuard;
import com.joeableframework.ecwms.modules.stock.service.StockCapacity;
import com.joeableframework.ecwms.modules.stock.service.StockLedger;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BillFacade implements IBillFacade {

    private final ICostService costService;
    private final ICostItemService costItemService;
    private final CostCatalog costCatalog;
    private final CostItemConvert costItemConvert;
    private final CostItemRateConvert costItemRateConvert;
    private final CostConvert costConvert;
    private final BillWriter writer;
    private final BillManual billManual;
    private final BaseAccess access;
    private final CountGuard countGuard;
    private final StockCapacity stockCapacity;
    private final StockLedger stockLedger;

    @Override
    public PageResult<BillRow> doPageGrid(BillPageQuery param) {
        var page = costService.listPage(param);
        access.fillAudit(page.getItems());
        return page;
    }

    @Override
    @Transactional(readOnly = true)
    public BillDetail doGetById(String costId) {
        var bill = writer.visible(costId);
        countGuard.checkRead(bill.getWarehouseId());
        var detail = new BillDetail();
        var row = costService.getBillById(costId)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        access.fillAudit(List.of(row));
        detail.setBill(row);
        detail.setItems(costItemService.listBillItems(costId, true).stream().map(costItemConvert::toRow).toList());
        detail.setAdjustments(costService.listAdjustments(bill.getOriginalCostId() == null ? costId : bill.getOriginalCostId()));
        detail.setRecords(writer.records(bill));
        return detail;
    }

    @Override
    public BillTrace doTrace(String costItemId) {
        var item = costItemService.getOptById(costItemId)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        var bill = writer.visible(item.getCostId());
        countGuard.checkRead(bill.getWarehouseId());
        return costItemRateConvert.toTrace(writer.snapshot(costItemId), item.getSourceJson());
    }

    @Override
    public List<BillManualOption> doManualOptions(String costContractId, LocalDate date) {
        var context = costCatalog.require(costContractId);
        CostPeriod.of(context.contract(), date);
        return billManual.options(context, date);
    }

    @Override
    @Transactional
    public String doManual(BillManualParam param) {
        String contractId = param.getCostContractId();
        var warehouse = writer.lock(param.getWarehouseId(), contractId);
        var key = "MANUAL/" + contractId + "/" + param.getEventKey();
        var hash = stockLedger.hash(param);
        var replay = writer.replay(contractId, key, hash);
        if (replay != null) {
            return replay.getCostId();
        }
        var context = costCatalog.require(contractId);
        var period = CostPeriod.of(context.contract(), param.getDate());
        if (period.end().isAfter(LocalDate.now(ZoneId.of(warehouse.getTimeZone())))) {
            throw new BusinessException(ResultCode.BUSINESS_RULE_VIOLATION, "账期未结束，不能补录费用单");
        }
        var bill = writer.normal(contractId, period);
        if (bill == null) {
            if (param.getCostId() != null || param.getVersion() != null) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "未找到本合同账期对应的费用单");
            }
            bill = writer.newBill(context, period);
        } else if (bill.getCostStatus() != CostStatusEnum.DRAFT) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "该账期费用单已锁定，请创建差额调整单");
        } else if (param.getCostId() == null) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "本账期已有暂存费用单，请进入该单补录");
        } else if (!bill.getCostId().equals(param.getCostId()) || !bill.getVersion().equals(param.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        var line = billManual.line(context, bill, param, key);
        writer.save(warehouse, bill, key, hash, List.of(line));
        return bill.getCostId();
    }

    @Override
    @Transactional
    public String doAdjust(BillAdjustParam param) {
        var warehouse = stockCapacity.lockWarehouse(param.getWarehouseId());
        var original = writer.visible(param.getCostId());
        if (!param.getWarehouseId().equals(original.getWarehouseId())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "原费用单不属于当前仓库");
        }
        var key = "ADJUST/" + original.getCostContractId() + "/" + param.getEventKey();
        var hash = stockLedger.hash(param);
        var replay = writer.replay(original.getCostContractId(), key, hash);
        if (replay != null) {
            return replay.getCostId();
        }
        if (!param.getVersion().equals(original.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        if (original.getCostType() != CostTypeEnum.NORMAL || original.getCostStatus() == CostStatusEnum.DRAFT
                || original.getCostStatus() == CostStatusEnum.VOID) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "只能调整已审核的有效原始费用单");
        }
        var source = costItemService.getOptById(param.getCostItemId())
                .filter(row -> original.getCostId().equals(row.getCostId()) && row.getCancelTime() == null)
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择本单有效明细"));
        var delta = param.getAdjustAmount().setScale(original.getDecimalPlaces(), RoundingMode.HALF_UP);
        if (delta.signum() == 0) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "按币别精度舍入后调整金额不能为零");
        }
        var adjustment = costConvert.toAdjustment(original);
        adjustment.setAdjustReason(param.getAdjustReason());
        var line = writer.adjustment(source, null, delta, source.getAmount(), param.getAdjustReason());
        if (source.getGenerationType() == CostGenerationEnum.MANUAL) {
            line.item().setGenerationType(CostGenerationEnum.MANUAL);
        }
        writer.save(warehouse, adjustment, key, hash, List.of(line));
        return adjustment.getCostId();
    }

    @Override
    @Transactional
    public void doAuditById(BillActionParam param) {
        stockCapacity.lockWarehouse(param.getWarehouseId());
        var bill = writer.current(param.getWarehouseId(), param.getCostId(), param.getVersion());
        var active = costItemService.listBillItems(bill.getCostId(), false);
        if (active.isEmpty()) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "没有有效费用明细");
        }
        CostProgress.total(bill, active);
        writer.transition(bill, CostStatusEnum.AUDITED, param);
    }

    @Override
    @Transactional
    public void doReconcile(BillActionParam param) {
        stockCapacity.lockWarehouse(param.getWarehouseId());
        var bill = writer.current(param.getWarehouseId(), param.getCostId(), param.getVersion());
        if (bill.getCostStatus() == CostStatusEnum.DISPUTED && StrUtil.isBlank(param.getRemark())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请登记本次异议处理结果");
        }
        writer.transition(bill, CostStatusEnum.PENDING, param);
    }

    @Override
    @Transactional
    public void doDispute(BillActionParam param) {
        if (StrUtil.isBlank(param.getRemark())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请登记客户异议");
        }
        stockCapacity.lockWarehouse(param.getWarehouseId());
        writer.transition(writer.current(param.getWarehouseId(), param.getCostId(), param.getVersion()),
                CostStatusEnum.DISPUTED, param);
    }

    @Override
    @Transactional
    public void doConfirm(BillActionParam param) {
        var warehouse = stockCapacity.lockWarehouse(param.getWarehouseId());
        if (StrUtil.isBlank(param.getContactName()) || param.getConfirmDate() == null
                || param.getConfirmDate().isAfter(LocalDate.now(ZoneId.of(warehouse.getTimeZone())))) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请登记客户联系人及有效的确认日期");
        }
        writer.transition(writer.current(param.getWarehouseId(), param.getCostId(), param.getVersion()),
                CostStatusEnum.CONFIRMED, param);
    }

    @Override
    @Transactional
    public void doCancel(BillActionParam param) {
        if (StrUtil.isBlank(param.getRemark()) || param.getRemark().length() > 255) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请登记不超过 255 字的作废原因");
        }
        stockCapacity.lockWarehouse(param.getWarehouseId());
        writer.transition(writer.current(param.getWarehouseId(), param.getCostId(), param.getVersion()),
                CostStatusEnum.VOID, param);
    }
}
