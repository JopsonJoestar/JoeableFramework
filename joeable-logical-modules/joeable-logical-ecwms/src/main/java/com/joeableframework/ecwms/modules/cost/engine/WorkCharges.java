package com.joeableframework.ecwms.modules.cost.engine;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.ChargeScopeEnum;
import com.joeableframework.ecwms.common.enums.CostBasisEnum;
import com.joeableframework.ecwms.common.enums.CostDirectionEnum;
import com.joeableframework.ecwms.common.enums.CostModeEnum;
import com.joeableframework.ecwms.common.enums.CostNodeEnum;
import com.joeableframework.ecwms.common.enums.CostRateCodeEnum;
import com.joeableframework.ecwms.common.enums.LocinStatusEnum;
import com.joeableframework.ecwms.common.enums.LocnerMoveStatusEnum;
import com.joeableframework.ecwms.common.enums.LocoutStatusEnum;
import com.joeableframework.ecwms.modules.cost.domain.dto.result.CalculateSource;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostContract;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostItem;
import com.joeableframework.ecwms.modules.cost.domain.entity.CostRate;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobReviewItemService;
import com.joeableframework.ecwms.modules.stock.domain.dto.result.StockChargeActivity;
import com.joeableframework.ecwms.modules.stock.service.IStockEventItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Component
@RequiredArgsConstructor
class WorkCharges {

    private final IStockEventItemService eventService;
    private final ILocoutJobReviewItemService reviewService;
    private final CostMeasure measure;
    private final ChargeLineFactory factory;

    private record NodeJob(CostNodeEnum node, String jobId) {
    }

    private record Group(CostTariff tariff, CostNodeEnum node, String object) {
    }

    private record Measured(StockChargeActivity source, BigDecimal value) {
    }

    List<CalculateSource> calculate(CostContext context, CostPeriod period, List<CostLine> lines, List<String> errors) {
        var contract = context.contract();
        var rows = new ArrayList<>(eventService.listChargeActivities(contract.getWarehouseId(), contract.getEntrusterId()));
        rows.addAll(reviewService.listChargeReviews(contract.getWarehouseId(), contract.getEntrusterId()));
        var zone = ZoneId.of(context.warehouse().getTimeZone());
        var finish = new HashMap<NodeJob, LocalDateTime>();
        for (var row : rows) {
            if (row.getBusinessTime() == null) {
                if ((contract.getShipperId() == null || contract.getShipperId().equals(row.getShipperId()))
                        && context.tariffs().stream().anyMatch(it -> it.supports(row.getNode()))) {
                    errors.add(row.getJobNo() + " 缺少" + row.getNode().getLabel() + "时间");
                }
                continue;
            }
            if (row.getNode() != CostNodeEnum.LOADING) {
                row.setBusinessTime(row.getBusinessTime().atZone(ZoneId.systemDefault()).withZoneSameInstant(zone).toLocalDateTime());
            }
            if (complete(row)) {
                finish.merge(new NodeJob(row.getNode(), row.getJobId()), row.getBusinessTime(),
                        (a, b) -> a.isAfter(b) ? a : b);
            }
        }
        var groups = new LinkedHashMap<Group, List<StockChargeActivity>>();
        var basis = new ArrayList<CalculateSource>();
        for (var row : rows) {
            if (row.getBusinessTime() == null || contract.getShipperId() != null
                    && !contract.getShipperId().equals(row.getShipperId())) {
                continue;
            }
            var end = finish.get(new NodeJob(row.getNode(), row.getJobId()));
            boolean inPeriod = period.contains(row.getBusinessTime().toLocalDate());
            boolean completed = end != null && period.contains(end.toLocalDate());
            if (!inPeriod && !completed) {
                continue;
            }
            var source = new CalculateSource();
            source.setBusinessNode(row.getNode());
            source.setBusinessTime(row.getBusinessTime());
            source.setLocJobNo(row.getJobNo());
            source.setLocoutLoadNo(row.getLoadNo());
            source.setEventId(row.getEventId());
            source.setSkuCode(row.getSkuCode());
            source.setQty(row.getQty());
            source.setQtyUnit(row.getQtyUnit());
            var matched = new ArrayList<CostRateCodeEnum>();
            source.setMatched(matched);
            try {
                if (inPeriod) {
                    var tariffs = select(context, row, row.getBusinessTime());
                    source.setPending(!completed && tariffs.stream()
                            .anyMatch(t -> t.rate().getChargeScope() == ChargeScopeEnum.JOB));
                    collect(context, period, groups, row, tariffs, false, matched);
                }
                if (completed) {
                    collect(context, period, groups, row, select(context, row, end), true, matched);
                }
            } catch (BusinessException ex) {
                source.setError(ex.getMessage());
                errors.add(row.getJobNo() + " " + row.getNode().getLabel() + " " + ex.getMessage());
            }
            // 跨期完成的整单只带入确实命中整单费率的历史明细。
            if (inPeriod || !matched.isEmpty() || source.getError() != null) {
                basis.add(source);
            }
        }
        var tickets = new HashSet<List<?>>();
        groups.forEach((group, sources) -> {
            var rate = group.tariff().rate();
            if ((rate.getCostBasis() == CostBasisEnum.ORDER || rate.getCostBasis() == CostBasisEnum.JOB
                    || rate.getCostMode() == CostModeEnum.ORDER)
                    && !tickets.add(List.of(rate.getCostRateCode(), group.node(), group.object()))) {
                errors.add(sources.getFirst().getJobNo() + " 同张作业的单票费率不唯一，请核对计费分类");
                return;
            }
            try {
                lines.add(charge(context, period, group, sources));
            } catch (BusinessException ex) {
                errors.add(sources.getFirst().getJobNo() + " " + group.tariff().rate().getRateName() + " " + ex.getMessage());
            }
        });
        return basis;
    }

    private List<CostTariff> select(CostContext context, StockChargeActivity row, LocalDateTime time) {
        return ContractMatch.select(context, row.getNode(), time, row.getShipperId(), row.getSkuCostType(),
                row.getBonded(), row.getJobMode(), row.getHandlingMode());
    }

    private void collect(CostContext context, CostPeriod period, Map<Group, List<StockChargeActivity>> groups,
                         StockChargeActivity row, List<CostTariff> selected, boolean wholeJob,
                         List<CostRateCodeEnum> matched) {
        for (var tariff : selected) {
            var scope = tariff.rate().getChargeScope();
            if ((scope == ChargeScopeEnum.JOB) != wholeJob || !providerMatches(context.contract(), row)) {
                continue;
            }
            var object = switch (scope) {
                case EVENT -> row.getEventId();
                case JOB -> row.getJobId();
                case PERIOD -> period.start().toString();
            };
            var group = new Group(tariff, row.getNode(), object);
            groups.computeIfAbsent(group, key -> new ArrayList<>()).add(row);
            matched.add(tariff.rate().getCostRateCode());
        }
    }

    private boolean providerMatches(CostContract contract, StockChargeActivity row) {
        if (contract.getIeTag() != CostDirectionEnum.EXPENSE) {
            return true;
        }
        var provider = switch (contract.getServiceRole()) {
            case null -> null;
            case "CARRIER" -> row.getCarrierId();
            case "LOADER" -> row.getLoadingTeamId();
            case "FORKLIFT" -> row.getForkliftTeamId();
            case "CRANE" -> row.getCraneProviderId();
            case "TALLY" -> row.getTallyCompanyId();
            default -> null;
        };
        if (provider == null) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "缺少实际服务商，核实后手工补录");
        }
        return provider.equals(contract.getCostCustomerId());
    }

    private static boolean complete(StockChargeActivity row) {
        int status = row.getJobStatus();
        return switch (row.getNode()) {
            case RECEIVING -> status >= LocinStatusEnum.RECEIVED.getCode();
            case PUTAWAY -> status >= LocinStatusEnum.STORED.getCode();
            case MOVING -> status == LocnerMoveStatusEnum.COMPLETED.getCode();
            case PICKING -> status >= LocoutStatusEnum.PICKED.getCode();
            case REVIEWING -> status >= LocoutStatusEnum.REVIEWED.getCode();
            case LOADING -> status >= LocoutStatusEnum.LOADED.getCode();
            default -> false;
        };
    }

    private CostLine charge(CostContext context, CostPeriod period, Group group, List<StockChargeActivity> rows) {
        var rate = group.tariff().rate();
        var sources = new ArrayList<Measured>();
        var counted = new HashSet<String>();
        BigDecimal total = BigDecimal.ZERO;
        for (var row : rows) {
            var value = quantity(row, rate, counted);
            sources.add(new Measured(row, value));
            total = total.add(value);
        }
        var line = factory.price(context, period, group.tariff(), group.node(), group.object(), total, sources, List.of());
        var item = line.item();
        item.setCostTime(rows.getLast().getBusinessTime());
        if (context.contract().getIeTag() == CostDirectionEnum.EXPENSE) {
            item.setProviderId(context.contract().getCostCustomerId());
        }
        var first = rows.getFirst();
        if (rows.stream().allMatch(row -> row.getJobId().equals(first.getJobId()))) {
            item.setLocJobType(first.getJobType());
            item.setLocJobId(first.getJobId());
            item.setLocJobNo(first.getJobNo());
        }
        if (rows.stream().allMatch(row -> Objects.equals(row.getLoadNo(), first.getLoadNo()))) {
            item.setLocoutLoadNo(first.getLoadNo());
        }
        if (rows.stream().allMatch(row -> row.getSkuId().equals(first.getSkuId()))) {
            item.setSkuId(first.getSkuId());
            item.setSkuCode(first.getSkuCode());
        }
        if (rows.size() == 1) {
            singleSource(item, first);
        }
        return line;
    }

    private void singleSource(CostItem item, StockChargeActivity row) {
        item.setLocJobItemId(row.getBizItemId());
        item.setLocoutLoadItemId(row.getLoadItemId());
        item.setBonded(row.getBonded());
        item.setPackId(row.getPackId());
        item.setBatchNo(row.getBatchNo());
        item.setPalletNo(row.getPalletNo());
        item.setPieceUnit(row.getPieceUnit());
        item.setQtyUnit(row.getQtyUnit());
        item.setVolumeUnit(row.getVolumeUnit());
        item.setWeightUnit(row.getWeightUnit());
        item.setCostPiece(row.getPiece());
        item.setCostQty(row.getQty());
        item.setCostNetWeight(row.getNetWeight());
        item.setCostGrossWeight(row.getGrossWeight());
        item.setCostVolume(row.getVolume());
    }

    private BigDecimal quantity(StockChargeActivity row, CostRate rate, Set<String> counted) {
        var unit = rate.getCostUnit();
        return switch (rate.getCostBasis()) {
            case ORDER, JOB -> once(counted, row.getJobId(), "作业单");
            case FIXED -> once(counted, "FIXED", "收费对象");
            case CONTAINER -> once(counted, row.getContainerNo(), "集装箱号");
            case PALLET -> once(counted, row.getPalletNo(), "实物托盘号");
            case PIECE -> measure.convert(row.getPiece(), row.getPieceUnit(), unit, row.getPackSnapshot());
            case QUANTITY -> measure.convert(row.getQty(), row.getQtyUnit(), unit, row.getPackSnapshot());
            case NET -> measure.convert(row.getNetWeight(), row.getWeightUnit(), unit, null);
            case GROSS -> measure.convert(row.getGrossWeight(), row.getWeightUnit(), unit, null);
            case VOLUME -> measure.convert(row.getVolume(), row.getVolumeUnit(), unit, null);
        };
    }

    private BigDecimal once(Set<String> counted, String id, String label) {
        if (id == null || id.isBlank()) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "无法确认" + label);
        }
        return counted.add(id) ? BigDecimal.ONE : BigDecimal.ZERO;
    }
}
