package com.joeableframework.ecwms.modules.cost.facade.support;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CostDirectionEnum;
import com.joeableframework.ecwms.common.enums.CostNodeEnum;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerRoleService;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.cost.convert.CostItemConvert;
import com.joeableframework.ecwms.modules.cost.convert.CostItemRateConvert;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.BillManualParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.BillManualOption;
import com.joeableframework.ecwms.modules.cost.domain.entity.Cost;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostItem;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostItemRate;
import com.joeableframework.ecwms.modules.cost.engine.CostContext;
import com.joeableframework.ecwms.modules.cost.engine.CostLine;
import com.joeableframework.ecwms.modules.cost.engine.CostTariff;
import com.joeableframework.ecwms.modules.cost.engine.pricing.CostPriceEngine;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobService;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerMove;
import com.joeableframework.ecwms.modules.locner.service.ILocnerMoveService;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class CostManualBillLineBuilder {

    private final CostItemConvert itemConvert;
    private final CostItemRateConvert rateConvert;
    private final JsonMapper jsonMapper;
    private final DataAccessScope dataAccessScope;
    private final ICustomerService customerService;
    private final ICustomerRoleService customerRoleService;
    private final ILocinJobService locinJobService;
    private final ILocoutJobService locoutJobService;
    private final ILocnerMoveService locnerMoveService;

    private List<CostTariff> tariffs(CostContext context, LocalDate date) {
        var time = date.atStartOfDay();
        return context.tariffs().stream().filter(t -> !time.isBefore(t.rate().getEffectiveStartTime())
                && (t.rate().getEffectiveEndTime() == null || time.isBefore(t.rate().getEffectiveEndTime()))).toList();
    }

    public List<BillManualOption> options(CostContext context, LocalDate date) {
        return tariffs(context, date).stream().map(t -> {
            var option = rateConvert.toManualOption(t.rate());
            option.setCostContractRateId(t.link().getCostContractRateId());
            option.setNodes(Arrays.asList(jsonMapper.readValue(t.rate().getBusinessNodes(), CostNodeEnum[].class)));
            return option;
        }).toList();
    }

    public CostLine line(CostContext context, Cost bill, BillManualParam param, String key) {
        var item = itemConvert.toEntity(param);
        var snapshot = new CostItemRate();
        item.setBillingKey(key);
        item.setBillingObject(key);
        item.setCostTime(param.getDate().atStartOfDay());
        item.setCostStartTime(bill.getCostStartTime());
        item.setCostEndTime(bill.getCostEndTime());
        item.setCurrencyCode(bill.getCurrencyCode());
        item.setIeTag(bill.getIeTag());
        item.setDecimalPlaces(bill.getDecimalPlaces());
        checkProvider(item, bill);
        resolveJob(item, bill);
        item.setSourceJson(jsonMapper.writeValueAsString(param));
        if (param.getCostContractRateId() != null && param.getAmount() == null) {
            var tariff = tariffs(context, param.getDate()).stream()
                    .filter(t -> param.getCostContractRateId().equals(t.link().getCostContractRateId()))
                    .findFirst().orElseThrow(() -> new BusinessException(ResultCode.INVALID_ARGUMENT, "当前合同或业务日期无此有效费率"));
            var rate = tariff.rate();
            if (rate.getCostRateCode() != item.getCostRateCode() || rate.getCostBasis() != item.getCostBasis()
                    || !tariff.supports(item.getBusinessNode())) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "收费项目、节点或依据与合同费率不一致");
            }
            var price = CostPriceEngine.price(rate, tariff.ranges(), item.getCostValue(), bill.getDecimalPlaces());
            item.setAmount(price.amount());
            item.setCostUnit(rate.getCostUnit());
            item.setPrice(rate.getPrice());
            item.setChargeScope(rate.getChargeScope());
            snapshot.setCostRateId(rate.getCostRateId());
            snapshot.setContractSnapshot(jsonMapper.writeValueAsString(Map.of("contract", context.contract(),
                    "link", tariff.link())));
            snapshot.setCostRateJson(jsonMapper.writeValueAsString(rate));
            snapshot.setCostRateRangeJson(jsonMapper.writeValueAsString(tariff.ranges()));
            snapshot.setItemRateRangeJson(jsonMapper.writeValueAsString(price.steps()));
            snapshot.setCalculationJson(jsonMapper.writeValueAsString(price));
        } else if (param.getCostContractRateId() == null && param.getAmount() != null) {
            if (!dataAccessScope.hasPermission("Ecwms:Cost:Bill:ManualAmount")) {
                throw new BusinessException(ResultCode.FORBIDDEN, "没有手工录入约定金额权限");
            }
            item.setAmount(param.getAmount().setScale(bill.getDecimalPlaces(), RoundingMode.HALF_UP));
            snapshot.setContractSnapshot(jsonMapper.writeValueAsString(context.contract()));
            snapshot.setCalculationJson(jsonMapper.writeValueAsString(Map.of("agreedAmount", param.getAmount(),
                    "amount", item.getAmount(), "decimalPlaces", bill.getDecimalPlaces())));
        } else {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "合同费率与约定金额必须且只能选择一项");
        }
        return new CostLine(item, snapshot, List.of());
    }

    private void checkProvider(CostItem item, Cost bill) {
        var id = item.getProviderId();
        if (bill.getIeTag() == CostDirectionEnum.EXPENSE && !bill.getCostCustomerId().equals(id)) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "支出费用应选择合同约定的结算服务商");
        }
        if (id == null) {
            return;
        }
        var provider = customerService.getOptById(id).filter(c -> Boolean.TRUE.equals(c.getEnabled()))
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_ARGUMENT, "服务商不可用"));
        if (!id.equals(bill.getCostCustomerId())) {
            dataAccessScope.requireVisible(provider.getSysOrgCode(), provider.getCreateId());
        }
        if (!customerRoleService.existsByCustomerIdAndCustomerType(id, CustomerTypeEnum.PROVIDER)
                && !customerRoleService.existsByCustomerIdAndCustomerType(id, CustomerTypeEnum.CARRIER)) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "客户没有服务商或承运商角色");
        }
    }

    private void resolveJob(CostItem item, Cost bill) {
        if (item.getLocJobType() == null && item.getLocJobNo() == null) {
            return;
        }
        if (item.getLocJobType() == null || item.getLocJobNo() == null) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择作业类型并填写对应作业单号");
        }
        var invalid = new BusinessException(ResultCode.INVALID_ARGUMENT, "作业单不存在或与当前仓库及委托人不匹配");
        switch (item.getLocJobType()) {
            case INBOUND -> {
                var job = locinJobService.getOneOpt(Wrappers.<LocinJob>lambdaQuery()
                        .eq(LocinJob::getLocinJobNo, item.getLocJobNo())
                        .eq(LocinJob::getWarehouseId, bill.getWarehouseId())
                        .eq(LocinJob::getEntrusterId, bill.getEntrusterId())
                        .isNotNull(LocinJob::getAuditTime)).orElseThrow(() -> invalid);
                dataAccessScope.requireVisible(job.getSysOrgCode(), job.getCreateId());
                item.setLocJobId(job.getLocinJobId());
                item.setBonded(job.getBonded());
            }
            case OUTBOUND -> {
                var job = locoutJobService.getOneOpt(Wrappers.<LocoutJob>lambdaQuery()
                        .eq(LocoutJob::getLocoutJobNo, item.getLocJobNo())
                        .eq(LocoutJob::getWarehouseId, bill.getWarehouseId())
                        .eq(LocoutJob::getEntrusterId, bill.getEntrusterId())
                        .isNotNull(LocoutJob::getAuditTime)).orElseThrow(() -> invalid);
                dataAccessScope.requireVisible(job.getSysOrgCode(), job.getCreateId());
                item.setLocJobId(job.getLocoutJobId());
                item.setBonded(job.getBonded());
            }
            case MOVE -> {
                var job = locnerMoveService.getOneOpt(Wrappers.<LocnerMove>lambdaQuery()
                        .eq(LocnerMove::getLocnerMoveNo, item.getLocJobNo())
                        .eq(LocnerMove::getWarehouseId, bill.getWarehouseId())
                        .eq(LocnerMove::getEntrusterId, bill.getEntrusterId())
                        .isNotNull(LocnerMove::getAuditTime)).orElseThrow(() -> invalid);
                dataAccessScope.requireVisible(job.getSysOrgCode(), job.getCreateId());
                item.setLocJobId(job.getLocnerMoveId());
            }
        }
    }
}
