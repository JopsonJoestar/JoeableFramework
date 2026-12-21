package com.joeableframework.ecwms.modules.cost.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.ChargeScopeEnum;
import com.joeableframework.ecwms.common.enums.CostBasisEnum;
import com.joeableframework.ecwms.common.enums.CostFormulaEnum;
import com.joeableframework.ecwms.common.enums.CostModeEnum;
import com.joeableframework.ecwms.common.enums.CostNodeEnum;
import com.joeableframework.ecwms.common.enums.MinimumCycleEnum;
import com.joeableframework.ecwms.common.enums.UnitTypeEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.catalog.StandardDataValidator;
import com.joeableframework.ecwms.modules.basedata.directory.AuditNameResolver;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Currency;
import com.joeableframework.ecwms.modules.basedata.service.ICurrencyService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseService;
import com.joeableframework.ecwms.modules.cost.convert.CostRateConvert;
import com.joeableframework.ecwms.modules.cost.convert.CostRateRangeConvert;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRateActionParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRateAuditParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRateCreateParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRateEnabledParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRatePageQuery;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRateSimulateParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostRateUpdateParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CostRateDetail;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CostRateOption;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContractRate;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRate;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRateRange;
import com.joeableframework.ecwms.modules.cost.engine.pricing.CostPriceEngine;
import com.joeableframework.ecwms.modules.cost.facade.ICostRateFacade;
import com.joeableframework.ecwms.modules.cost.facade.support.CostUniqueKey;
import com.joeableframework.ecwms.modules.cost.service.ICostContractRateService;
import com.joeableframework.ecwms.modules.cost.service.ICostRateRangeService;
import com.joeableframework.ecwms.modules.cost.service.ICostRateService;
import com.joeableframework.ecwms.modules.stock.capacity.StockCapacity;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CostRateFacade implements ICostRateFacade {

    private final DataAccessScope dataAccessScope;
    private final StandardDataValidator standardDataValidator;
    private final AuditNameResolver auditNameResolver;
    private final StockCapacity stockCapacity;
    private final IWarehouseService warehouseService;
    private final JsonMapper json;
    private final ICurrencyService currencyService;
    private final ICostRateService costRateService;
    private final ICostRateRangeService costRateRangeService;
    private final ICostContractRateService costContractRateService;
    private final CostRateConvert costRateConvert;
    private final CostRateRangeConvert costRateRangeConvert;

    @Override
    public R<PageResult<CostRateDetail>> doPageGrid(CostRatePageQuery query) {
        var page = costRateService.listPage(query, false);
        var names = warehouseService.listNamesByIds(page.getItems().stream().map(CostRate::getWarehouseId).distinct().toList());
        var rows = page.getItems().stream().map(rate -> {
            var row = detail(rate);
            row.setWarehouseName(names.get(rate.getWarehouseId()));
            return row;
        }).toList();
        auditNameResolver.fillAudit(rows);
        return R.ok(new PageResult<>(rows, page.getTotal()));
    }

    @Override
    public R<CostRateDetail> doGetById(String costRateId) {
        var rate = visible(costRateId);
        var row = detail(rate);
        row.setWarehouseName(dataAccessScope.visibleWarehouse(rate.getWarehouseId()).getWarehouseName());
        row.setRanges(ranges(costRateId).stream().map(costRateRangeConvert::toRow).toList());
        auditNameResolver.fillAudit(List.of(row));
        return R.ok(row);
    }

    private CostRateDetail detail(CostRate rate) {
        var row = costRateConvert.toDetail(rate);
        row.setBusinessNodes(List.of(json.readValue(rate.getBusinessNodes(), CostNodeEnum[].class)));
        return row;
    }

    @Override
    public R<PageResult<CostRateOption>> doOptions(CostRatePageQuery query) {
        if (query.getWarehouseId() == null) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请先选择仓库");
        }
        dataAccessScope.requireWarehouse(query.getWarehouseId());
        var page = costRateService.listPage(query, true);
        return R.ok(new PageResult<>(page.getItems().stream().map(costRateConvert::toOption).toList(), page.getTotal()));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doCreate(CostRateCreateParam param) {
        var warehouse = stockCapacity.lockWarehouse(param.getWarehouseId());
        if (costRateService.existsByRateNo(param.getRateNo())) {
            throw new BusinessException(ResultCode.DUPLICATE_RECORD, "费率编号已占用");
        }
        var rate = costRateConvert.toEntity(param);
        rate.setSysOrgCode(warehouse.getSysOrgCode());
        rate.setBusinessNodes(json.writeValueAsString(param.getBusinessNodes()));
        var ranges = param.getRanges().stream().map(costRateRangeConvert::toEntity).toList();
        check(rate, param.getBusinessNodes(), ranges);
        CostUniqueKey.saveUnique("uk_cost_rate_no", () -> costRateService.save(rate));
        saveRanges(rate.getCostRateId(), ranges);
        return R.ok(rate.getCostRateId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doUpdateById(CostRateUpdateParam param) {
        var rate = lock(param.getCostRateId(), param.getVersion());
        if (rate.getAuditTime() != null || !rate.getRateNo().equals(param.getRateNo())
                || !rate.getWarehouseId().equals(param.getWarehouseId()) || !rate.getEnabled().equals(param.getEnabled())) {
            throw new BusinessException(ResultCode.IMMUTABLE_FIELD, "仅可修改暂存费率的计价资料，启停请单独操作");
        }
        costRateConvert.toEntity(param, rate);
        rate.setBusinessNodes(json.writeValueAsString(param.getBusinessNodes()));
        var ranges = param.getRanges().stream().map(costRateRangeConvert::toEntity).toList();
        check(rate, param.getBusinessNodes(), ranges);
        if (!costRateService.updateById(rate)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        costRateRangeService.delete(Wrappers.<CostRateRange>lambdaQuery().eq(CostRateRange::getCostRateId, rate.getCostRateId()));
        saveRanges(rate.getCostRateId(), ranges);
        return R.ok(rate.getCostRateId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doEnabledById(CostRateEnabledParam param) {
        var rate = lock(param.getCostRateId(), param.getVersion());
        if (param.getEnabled()) {
            check(rate, detail(rate).getBusinessNodes(), ranges(rate.getCostRateId()));
        }
        if (!costRateService.updateEnabledById(rate, param.getEnabled())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doAuditById(CostRateAuditParam param) {
        var rate = lock(param.getCostRateId(), param.getVersion());
        boolean audit = param.getAudit();
        if (audit == (rate.getAuditTime() != null)) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "审核状态已变更");
        }
        if (audit) {
            check(rate, detail(rate).getBusinessNodes(), ranges(rate.getCostRateId()));
        } else {
            requireUnbound(rate.getCostRateId());
        }
        if (!costRateService.updateAuditById(rate, audit ? SecurityUtil.requireLoginUser().getSysUserId() : null,
                audit ? LocalDateTime.now() : null)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doDeleteById(CostRateActionParam param) {
        var rate = lock(param.getCostRateId(), param.getVersion());
        if (rate.getAuditTime() != null) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅可删除暂存费率");
        }
        requireUnbound(rate.getCostRateId());
        costRateRangeService.delete(Wrappers.<CostRateRange>lambdaQuery().eq(CostRateRange::getCostRateId, rate.getCostRateId()));
        if (!costRateService.deleteById(rate.getCostRateId())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok();
    }

    @Override
    public R<CostPriceEngine.Price> doSimulate(CostRateSimulateParam param) {
        var rate = visible(param.getCostRateId());
        if (!param.getVersion().equals(rate.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        var currency = currencyService.getOneOpt(Wrappers.<Currency>lambdaQuery()
                        .eq(Currency::getCurrencyCode, rate.getCurrencyCode()).eq(Currency::getEnabled, true))
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_DISABLED, "币别不可用"));
        return R.ok(CostPriceEngine.price(rate, ranges(rate.getCostRateId()), param.getValue(), currency.getDecimalPlaces()));
    }

    private CostRate visible(String id) {
        var rate = costRateService.getOptById(id).orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        dataAccessScope.requireVisible(rate.getSysOrgCode(), rate.getCreateId());
        return rate;
    }

    private CostRate lock(String id, Long version) {
        var warehouse = stockCapacity.lockWarehouse(visible(id).getWarehouseId());
        var rate = costRateService.lock(id);
        if (!warehouse.getSysOrgCode().equals(rate.getSysOrgCode())) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仓库所属组织已变更");
        }
        if (!version.equals(rate.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return rate;
    }

    private List<CostRateRange> ranges(String id) {
        return costRateRangeService.list(Wrappers.<CostRateRange>lambdaQuery()
                .eq(CostRateRange::getCostRateId, id).orderByAsc(CostRateRange::getRangeOrder));
    }

    private void saveRanges(String id, List<CostRateRange> ranges) {
        int order = 0;
        for (var range : ranges) {
            range.setCostRateId(id);
            order += 10;
            range.setRangeOrder(order);
            if (!costRateRangeService.save(range)) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
            }
        }
    }

    private void requireUnbound(String id) {
        if (costContractRateService.exists(Wrappers.<CostContractRate>lambdaQuery().eq(CostContractRate::getCostRateId, id))) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "合同已引用此费率，请新建费率调整价格");
        }
    }

    private void check(CostRate rate, List<CostNodeEnum> nodes, List<CostRateRange> ranges) {
        if (rate.getEffectiveEndTime() != null && !rate.getEffectiveEndTime().isAfter(rate.getEffectiveStartTime())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "截止日必须晚于生效日，且不包含截止日");
        }
        validateScope(rate, nodes);
        CostPriceEngine.validate(rate, ranges);
        standardDataValidator.requireCurrency(rate.getCurrencyCode());
        var type = switch (rate.getCostBasis()) {
            case NET, GROSS -> UnitTypeEnum.W;
            case VOLUME -> UnitTypeEnum.V;
            case PIECE -> UnitTypeEnum.Q;
            default -> null;
        };
        if (rate.getCostUnit() == null && (type != null || rate.getCostBasis() == CostBasisEnum.QUANTITY)) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择计费单位");
        }
        standardDataValidator.requireUnit(rate.getCostUnit(), type);
    }

    static void validateScope(CostRate rate, List<CostNodeEnum> nodes) {
        var scope = rate.getChargeScope();
        var basis = rate.getCostBasis();
        if (nodes.size() != Set.copyOf(nodes).size()) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "业务节点重复");
        }
        if ((rate.getCostMode() == CostModeEnum.ORDER || basis == CostBasisEnum.ORDER || basis == CostBasisEnum.JOB)
                && scope != ChargeScopeEnum.JOB) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "单票及作业单计费须按整张作业核算");
        }
        if (basis == CostBasisEnum.FIXED && rate.getFormulaCode() != CostFormulaEnum.FIXED) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "固定金额依据须使用固定计价");
        }
        if (nodes.contains(CostNodeEnum.STORAGE)) {
            if (rate.getJobMode() != null) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "仓储依据不含作业方式，请清空作业方式条件");
            }
            if (nodes.size() != 1 || scope == ChargeScopeEnum.JOB || !Set.of(CostBasisEnum.PIECE, CostBasisEnum.QUANTITY,
                    CostBasisEnum.NET, CostBasisEnum.GROSS, CostBasisEnum.VOLUME, CostBasisEnum.PALLET).contains(basis)) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "仓储须单独按日或按账期计量");
            }
            var cycle = scope == ChargeScopeEnum.EVENT ? MinimumCycleEnum.DAILY : MinimumCycleEnum.PERIOD;
            if (rate.getMinimumCycle() != null && rate.getMinimumCycle() != cycle) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "仓租最低收费周期与计费范围不一致");
            }
            rate.setMinimumCycle(cycle);
        } else if (rate.getMinimumCycle() != null) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "仅仓储费率支持最低收费周期");
        }
    }
}
