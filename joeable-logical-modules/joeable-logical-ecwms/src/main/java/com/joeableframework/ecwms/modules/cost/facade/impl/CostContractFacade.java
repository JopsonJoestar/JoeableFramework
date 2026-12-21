package com.joeableframework.ecwms.modules.cost.facade.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.R;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.CostDirectionEnum;
import com.joeableframework.ecwms.common.enums.CostNodeEnum;
import com.joeableframework.ecwms.common.enums.CustomerTypeEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.basedata.catalog.PartnerCatalog;
import com.joeableframework.ecwms.modules.basedata.catalog.StandardDataValidator;
import com.joeableframework.ecwms.modules.basedata.directory.AuditNameResolver;
import com.joeableframework.ecwms.modules.basedata.domain.dto.param.BaseOptionQuery;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.BaseOption;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Customer;
import com.joeableframework.ecwms.modules.basedata.service.ICustomerService;
import com.joeableframework.ecwms.modules.basedata.service.IWarehouseService;
import com.joeableframework.ecwms.modules.cost.convert.CostContractConvert;
import com.joeableframework.ecwms.modules.cost.convert.CostContractRateConvert;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostContractActionParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostContractAuditParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostContractCreateParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostContractEnabledParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostContractPageQuery;
import com.joeableframework.ecwms.modules.cost.domain.dto.param.CostContractUpdateParam;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CostContractDetail;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CostContractOption;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CostContractPeriod;
import com.joeableframework.ecwms.modules.cost.domain.entity.Cost;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContract;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContractRate;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRate;
import com.joeableframework.ecwms.modules.cost.engine.CostPeriod;
import com.joeableframework.ecwms.modules.cost.engine.CostTariff;
import com.joeableframework.ecwms.modules.cost.facade.ICostContractFacade;
import com.joeableframework.ecwms.modules.cost.facade.support.CostUniqueKey;
import com.joeableframework.ecwms.modules.cost.service.ICostContractRateService;
import com.joeableframework.ecwms.modules.cost.service.ICostContractService;
import com.joeableframework.ecwms.modules.cost.service.ICostRateService;
import com.joeableframework.ecwms.modules.cost.service.ICostService;
import com.joeableframework.ecwms.modules.stock.capacity.StockCapacity;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class CostContractFacade implements ICostContractFacade {

    private final DataAccessScope dataAccessScope;
    private final StandardDataValidator standardDataValidator;
    private final AuditNameResolver auditNameResolver;
    private final PartnerCatalog partnerCatalog;
    private final StockCapacity stockCapacity;
    private final IWarehouseService warehouseService;
    private final ICustomerService customerService;
    private final ICostContractService costContractService;
    private final ICostContractRateService costContractRateService;
    private final ICostRateService costRateService;
    private final ICostService costService;
    private final CostContractConvert costContractConvert;
    private final CostContractRateConvert costContractRateConvert;

    @Override
    public R<PageResult<CostContractDetail>> doPageGrid(CostContractPageQuery query) {
        var page = costContractService.listPage(query);
        return R.ok(new PageResult<>(rows(page.getItems()), page.getTotal()));
    }

    private List<CostContractDetail> rows(List<CostContract> contracts) {
        var warehouseNames = warehouseService.listNamesByIds(contracts.stream().map(CostContract::getWarehouseId).distinct().toList());
        var customerIds = contracts.stream().flatMap(row ->
                Stream.of(row.getEntrusterId(), row.getShipperId(), row.getCostCustomerId()))
                .filter(Objects::nonNull).distinct().toList();
        var customers = customerService.listIdentitiesByIds(customerIds).stream()
                .collect(Collectors.toMap(Customer::getCustomerId, Customer::getCustomerName));
        var rows = contracts.stream().map(contract -> {
            var row = costContractConvert.toDetail(contract);
            row.setWarehouseName(warehouseNames.get(contract.getWarehouseId()));
            row.setEntrusterName(customers.get(contract.getEntrusterId()));
            row.setShipperName(customers.get(contract.getShipperId()));
            row.setCostCustomerName(customers.get(contract.getCostCustomerId()));
            return row;
        }).toList();
        auditNameResolver.fillAudit(rows);
        return rows;
    }

    @Override
    public R<CostContractDetail> doGetById(String costContractId) {
        var contract = visible(costContractId);
        var detail = rows(List.of(contract)).getFirst();
        var links = links(costContractId);
        var rates = rateMap(links);
        detail.setRates(links.stream().map(link -> {
            var row = costContractRateConvert.toRow(link);
            var rate = rates.get(link.getCostRateId());
            if (rate != null) {
                row.setRateNo(rate.getRateNo());
                row.setRateName(rate.getRateName());
                row.setCostRateCode(rate.getCostRateCode());
            }
            return row;
        }).toList());
        detail.setRevisions(costContractService.listRevisions(contract.getContractNo()).stream()
                .map(costContractConvert::toOption).toList());
        return R.ok(detail);
    }

    @Override
    public R<List<CostContractOption>> doOptions(String warehouseId) {
        dataAccessScope.requireWarehouse(warehouseId);
        return R.ok(costContractService.listOptions(warehouseId).stream().map(costContractConvert::toOption).toList());
    }

    @Override
    public R<PageResult<BaseOption>> doPartners(BaseOptionQuery query) {
        return R.ok(partnerCatalog.partners(query));
    }

    @Override
    public R<CostContractPeriod> doPeriods(String costContractId, LocalDate date) {
        var contract = visible(costContractId);
        var warehouse = dataAccessScope.visibleWarehouse(contract.getWarehouseId());
        var period = CostPeriod.of(contract, date);
        var result = new CostContractPeriod();
        result.setStart(period.start());
        result.setEnd(period.end());
        result.setClosed(!LocalDate.now(ZoneId.of(warehouse.getTimeZone())).isBefore(period.end()));
        return R.ok(result);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doCreate(CostContractCreateParam param) {
        var warehouse = stockCapacity.lockWarehouse(param.getWarehouseId());
        if (costContractService.getLastRevision(param.getContractNo()) != null) {
            throw new BusinessException(ResultCode.DUPLICATE_RECORD, "合同编号已占用，请从已有合同建立新版本");
        }
        var contract = costContractConvert.toEntity(param);
        contract.setSysOrgCode(warehouse.getSysOrgCode());
        contract.setRevisionNo(1);
        var links = param.getRates().stream().map(costContractRateConvert::toEntity).toList();
        check(contract, links);
        CostUniqueKey.saveUnique("uk_cost_contract_revision", () -> costContractService.save(contract));
        saveLinks(contract, links);
        return R.ok(contract.getCostContractId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doUpdateById(CostContractUpdateParam param) {
        var contract = lock(param.getCostContractId(), param.getVersion());
        if (contract.getAuditTime() != null || !contract.getContractNo().equals(param.getContractNo())
                || !contract.getWarehouseId().equals(param.getWarehouseId())
                || !contract.getEnabled().equals(param.getEnabled())) {
            throw new BusinessException(ResultCode.IMMUTABLE_FIELD, "仅可修改暂存合同的条款，启停请单独操作");
        }
        costContractConvert.toEntity(param, contract);
        var links = param.getRates().stream().map(costContractRateConvert::toEntity).toList();
        check(contract, links);
        if (!costContractService.updateById(contract)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        costContractRateService.delete(Wrappers.<CostContractRate>lambdaQuery()
                .eq(CostContractRate::getCostContractId, contract.getCostContractId()));
        saveLinks(contract, links);
        return R.ok(contract.getCostContractId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<String> doRevise(CostContractActionParam param) {
        var source = lock(param.getCostContractId(), param.getVersion());
        if (source.getAuditTime() == null || costContractService.exists(Wrappers.<CostContract>lambdaQuery()
                .eq(CostContract::getContractNo, source.getContractNo()).gt(CostContract::getRevisionNo, source.getRevisionNo()))) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "请从最新已审核版本建立新版本");
        }
        var contract = costContractConvert.toRevision(source);
        contract.setRevisionNo(costContractService.getLastRevision(source.getContractNo()) + 1);
        CostUniqueKey.saveUnique("uk_cost_contract_revision", () -> costContractService.save(contract));
        saveLinks(contract, links(source.getCostContractId()).stream().map(costContractRateConvert::toRevision).toList());
        return R.ok(contract.getCostContractId());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doEnabledById(CostContractEnabledParam param) {
        var contract = lock(param.getCostContractId(), param.getVersion());
        if (param.getEnabled()) {
            check(contract, links(contract.getCostContractId()));
        }
        if (!costContractService.updateEnabledById(contract, param.getEnabled())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doAuditById(CostContractAuditParam param) {
        var contract = lock(param.getCostContractId(), param.getVersion());
        boolean audit = param.getAudit();
        if (audit == (contract.getAuditTime() != null)) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "审核状态已变更");
        }
        if (audit) {
            check(contract, links(contract.getCostContractId()));
            checkRevisions(contract);
        } else if (costService.exists(Wrappers.<Cost>lambdaQuery().eq(Cost::getCostContractId, contract.getCostContractId()))
                || costContractService.exists(Wrappers.<CostContract>lambdaQuery()
                .eq(CostContract::getContractNo, contract.getContractNo()).gt(CostContract::getRevisionNo, contract.getRevisionNo()))) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "合同已生成费用或存在后续版本，不可撤审");
        }
        if (!costContractService.updateAuditById(contract, audit ? SecurityUtil.requireLoginUser().getSysUserId() : null,
                audit ? LocalDateTime.now() : null)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok();
    }

    /** 只有审核新版才可提前结束前版。锁定前版后复查费用，防止并发出单改变账期。 */
    private void checkRevisions(CostContract contract) {
        if (contract.getRevisionNo() == 1) {
            return;
        }
        var prior = costContractService.getPreviousForUpdate(contract.getContractNo(), contract.getRevisionNo());
        dataAccessScope.requireVisible(prior.getSysOrgCode(), prior.getCreateId());
        var start = contract.getEffectiveStartTime();
        if (!start.isAfter(prior.getEffectiveStartTime())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "新版生效日须晚于前版生效日");
        }
        if (prior.getEffectiveEndTime() == null || prior.getEffectiveEndTime().isAfter(start)) {
            if (costService.exists(Wrappers.<Cost>lambdaQuery().eq(Cost::getCostContractId, prior.getCostContractId())
                    .gt(Cost::getCostEndTime, start))) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "新版生效日与前版已出单账期重叠");
            }
            if (!costContractService.updateEndById(prior, start)) {
                throw new BusinessException(ResultCode.VERSION_CONFLICT);
            }
        }
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public R<Void> doDeleteById(CostContractActionParam param) {
        var contract = lock(param.getCostContractId(), param.getVersion());
        if (contract.getAuditTime() != null) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仅可删除暂存合同");
        }
        costContractRateService.delete(Wrappers.<CostContractRate>lambdaQuery()
                .eq(CostContractRate::getCostContractId, contract.getCostContractId()));
        if (!costContractService.deleteById(contract.getCostContractId())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return R.ok();
    }

    private void check(CostContract contract, List<CostContractRate> links) {
        if (contract.getEffectiveEndTime() != null && !contract.getEffectiveEndTime().isAfter(contract.getEffectiveStartTime())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "截止日必须晚于生效日，且不包含截止日");
        }
        dataAccessScope.requireService(contract.getWarehouseId(), contract.getEntrusterId());
        standardDataValidator.requireCurrency(contract.getCurrencyCode());
        partnerCatalog.requirePartner(contract.getEntrusterId(), contract.getShipperId(), CustomerTypeEnum.SHIPPER);
        if (contract.getIeTag() == CostDirectionEnum.EXPENSE) {
            if (contract.getServiceRole() == null) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "支出合同须指定服务角色");
            }
            partnerCatalog.requirePartner(contract.getEntrusterId(), contract.getCostCustomerId(),
                    "CARRIER".equals(contract.getServiceRole()) ? CustomerTypeEnum.CARRIER : CustomerTypeEnum.PROVIDER);
        } else {
            if (contract.getServiceRole() != null) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "收入合同无需填写服务角色");
            }
            if (!contract.getCostCustomerId().equals(contract.getEntrusterId())
                    && !contract.getCostCustomerId().equals(contract.getShipperId())) {
                var customer = customerService.getOptById(contract.getCostCustomerId())
                        .filter(row -> Boolean.TRUE.equals(row.getEnabled()))
                        .orElseThrow(() -> new BusinessException(ResultCode.INVALID_ARGUMENT, "结算客户不可用"));
                dataAccessScope.requireVisible(customer.getSysOrgCode(), customer.getCreateId());
            }
        }
        var rates = rateMap(links);
        if (rates.size() != links.size()) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "合同费率重复或不存在");
        }
        for (var link : links) {
            var rate = rates.get(link.getCostRateId());
            dataAccessScope.requireVisible(rate.getSysOrgCode(), rate.getCreateId());
            checkRate(contract, link, rate);
        }
    }

    static void checkRate(CostContract contract, CostContractRate link, CostRate rate) {
        if (rate.getAuditTime() == null || !Boolean.TRUE.equals(rate.getEnabled())
                || !contract.getWarehouseId().equals(rate.getWarehouseId())
                || !contract.getSysOrgCode().equals(rate.getSysOrgCode())
                || contract.getIeTag() != rate.getIeTag()
                || !contract.getCurrencyCode().equals(rate.getCurrencyCode())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择相同仓库、组织、方向、币别的已审核启用费率");
        }
        if (contract.getEffectiveEndTime() != null && !rate.getEffectiveStartTime().isBefore(contract.getEffectiveEndTime())
                || rate.getEffectiveEndTime() != null && !contract.getEffectiveStartTime().isBefore(rate.getEffectiveEndTime())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "费率生效期与合同无交集");
        }
        if (link.getJobMode() != null
                && new CostTariff(contract, link, rate, List.of()).supports(CostNodeEnum.STORAGE)) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "仓储费率不能绑定作业方式，请清空作业方式条件");
        }
        if (link.getSkuCostType() != null && rate.getSkuCostType() != null && !link.getSkuCostType().equals(rate.getSkuCostType())
                || link.getJobMode() != null && rate.getJobMode() != null && link.getJobMode() != rate.getJobMode()
                || link.getBonded() != null && rate.getBonded() != null && !link.getBonded().equals(rate.getBonded())) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "合同适用条件与费率限制冲突");
        }
    }

    private CostContract visible(String id) {
        var contract = costContractService.getOptById(id).orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND));
        dataAccessScope.requireVisible(contract.getSysOrgCode(), contract.getCreateId());
        return contract;
    }

    private CostContract lock(String id, Long version) {
        var warehouse = stockCapacity.lockWarehouse(visible(id).getWarehouseId());
        var contract = costContractService.lock(id);
        if (!warehouse.getSysOrgCode().equals(contract.getSysOrgCode())) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "仓库所属组织已变更");
        }
        if (!version.equals(contract.getVersion())) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return contract;
    }

    private List<CostContractRate> links(String id) {
        return costContractRateService.list(Wrappers.<CostContractRate>lambdaQuery()
                .eq(CostContractRate::getCostContractId, id)
                .orderByAsc(CostContractRate::getRatePriority, CostContractRate::getCostContractRateId));
    }

    private Map<String, CostRate> rateMap(List<CostContractRate> links) {
        return costRateService.listByIds(links.stream().map(CostContractRate::getCostRateId).toList()).stream()
                .collect(Collectors.toMap(CostRate::getCostRateId, Function.identity()));
    }

    private void saveLinks(CostContract contract, List<CostContractRate> links) {
        for (var link : links) {
            link.setCostContractId(contract.getCostContractId());
            if (!costContractRateService.save(link)) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
            }
        }
    }
}
