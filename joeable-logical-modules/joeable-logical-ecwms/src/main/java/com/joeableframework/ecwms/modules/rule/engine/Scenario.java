package com.joeableframework.ecwms.modules.rule.engine;

import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.common.enums.WareZoneModeEnum;
import com.joeableframework.ecwms.common.enums.WareZoneTypeEnum;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Pack;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Sku;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Unit;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareZone;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleSimulateParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleStepParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleRow;
import lombok.Value;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** 作业模块提供真实资料和当时的候选数据，计算器无数据库依赖。 */
@Value
public class Scenario {
    RuleRow rule;
    RuleSimulateParam request;
    Sku sku;
    Pack pack;
    Map<String, WareBin> bins;
    Map<String, WareZone> zones;
    Map<String, Unit> units;
    LocalDate businessDate;

    public List<RuleStepParam> active() {
        return rule.getItems().stream().filter(RuleStepParam::getEnabled)
                .sorted(Comparator.comparing(RuleStepParam::getRuleOrder)).toList();
    }

    public String excludeLocation(WareBin bin, List<RuleStepParam> steps, boolean receiving) {
        if (bin == null || !request.getWarehouseId().equals(bin.getWarehouseId())) {
            return "WAREHOUSE";
        }
        WareZone zone = zones.get(bin.getWareZoneId());
        if (zone == null || !request.getWarehouseId().equals(zone.getWarehouseId())
                || !Boolean.TRUE.equals(zone.getEnabled()) || !Boolean.TRUE.equals(bin.getEnabled())) {
            return "DISABLED";
        }
        if (zone.getWareZoneMode() != (request.getBonded() ? WareZoneModeEnum.BONDED : WareZoneModeEnum.GENERAL)) {
            return "BONDED";
        }
        var type = zone.getWareZoneType();
        boolean defective = receiving && request.getQcStatus() == QcStatusEnum.DEFECTIVE;
        if (defective ? type != WareZoneTypeEnum.DEFECTIVE && type != WareZoneTypeEnum.QUARANTINE
                : type != WareZoneTypeEnum.STORAGE && type != WareZoneTypeEnum.PICKING) {
            return "PURPOSE";
        }
        for (var step : steps) {
            var params = step.getRuleParams();
            boolean rejected = switch (step.getRuleCode()) {
                case ZONE -> "ONLY".equals(params.get("mode"))
                        && !((List<?>) params.get("wareZoneIds")).contains(bin.getWareZoneId());
                case FUNCTION -> !((List<?>) params.get("functions")).contains(type.name());
                case BIN -> bin.getWareBinType() == null || !((List<?>) params.get("bins")).contains(bin.getWareBinType().name());
                case MODE -> !((List<?>) params.get("modes")).contains(zone.getWareZoneMode().name());
                default -> false;
            };
            if (rejected) {
                return step.getRuleCode().name();
            }
        }
        return null;
    }
}
