package com.joeableframework.ecwms.modules.rule.catalog;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.RuleCodeEnum;
import com.joeableframework.ecwms.common.enums.WareBinTypeEnum;
import com.joeableframework.ecwms.common.enums.WareZoneTypeEnum;
import com.joeableframework.ecwms.modules.rule.domain.dto.param.RuleStepParam;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleDefinition;
import com.joeableframework.ecwms.modules.rule.domain.dto.result.RuleField;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;

/** 目录同时驱动前端字段和服务端白名单。独立列不进入参数 JSON。 */
public abstract class RuleCatalog {

    public abstract RuleKind kind();

    public abstract List<RuleDefinition> definitions();

    protected static RuleDefinition step(RuleCodeEnum code, String description, RulePhase phase, RuleField... fields) {
        List<RuleCodeEnum> excludes = switch (code) {
            case EMPTY -> List.of(RuleCodeEnum.VACANT, RuleCodeEnum.PRODUCT, RuleCodeEnum.BATCH,
                    RuleCodeEnum.PACK, RuleCodeEnum.PRODUCTION);
            case PRODUCT, BATCH, PACK, VACANT -> List.of(RuleCodeEnum.EMPTY);
            case PRODUCTION -> phase == RulePhase.PREFER ? List.of(RuleCodeEnum.EMPTY) : List.of();
            default -> List.of();
        };
        return new RuleDefinition(code, code.getLabel(), description, phase, List.of(fields), excludes);
    }

    protected static RuleField direction() {
        return choice("direction", "ASCENDING", "DESCENDING");
    }

    protected static RuleField choice(String key, String... options) {
        return new RuleField(key, "SELECT", List.of(options), options[0], true);
    }

    protected static List<String> codes(Enum<?>[] values) {
        return Arrays.stream(values).map(Enum::name).toList();
    }

    protected static RuleField multiple(String key, Enum<?>[] options) {
        return new RuleField(key, "MULTIPLE", codes(options), List.of(), true);
    }

    protected static RuleField functions() {
        return multiple("functions", WareZoneTypeEnum.values());
    }

    protected static RuleField bins() {
        return multiple("bins", WareBinTypeEnum.values());
    }

    protected static RuleField zoneMode() {
        return choice("mode", "ONLY", "PREFER");
    }

    protected static RuleField zones() {
        return new RuleField("wareZoneIds", "ZONES", List.of(), List.of(), true);
    }

    public void validate(List<RuleStepParam> items, boolean running) {
        var active = EnumSet.noneOf(RuleCodeEnum.class);
        var seen = EnumSet.noneOf(RuleCodeEnum.class);
        var order = new HashSet<Integer>();
        for (var item : items) {
            var code = item.getRuleCode();
            var def = definitions().stream().filter(it -> it.getRuleCode() == code).findFirst()
                    .orElseThrow(() -> new BusinessException(ResultCode.INVALID_ARGUMENT, "规则项目不适用于本类作业"));
            if (!seen.add(code) || !order.add(item.getRuleOrder())) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "规则项目和顺序均不能重复");
            }
            if (item.getEnabled()) {
                if (def.getExcludes().stream().anyMatch(active::contains)) {
                    throw new BusinessException(ResultCode.INVALID_ARGUMENT, "仅空库位和存放偏好不能同时启用");
                }
                active.add(code);
            }
            validateFields(def, item);
        }
        if (running && active.isEmpty()) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "至少启用一个执行步骤");
        }
    }

    private void validateFields(RuleDefinition definition, RuleStepParam item) {
        var params = item.getRuleParams();
        var unknown = new HashSet<>(params.keySet());
        if ((item.getRuleCode() == RuleCodeEnum.EXACT) != (item.getMeasureDimension() != null)
                || (item.getRuleCode() == RuleCodeEnum.EXPIRY) != (item.getMissingExpiryPolicy() != null)) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "计量维度或缺失效期策略不匹配");
        }
        for (var field : definition.getFields()) {
            var key = field.getKey();
            if (key.equals("measureDimension") || key.equals("missingExpiryPolicy")) {
                continue;
            }
            unknown.remove(key);
            Object value = params.get(key);
            boolean valid = switch (field.getControl()) {
                case "MULTIPLE", "TAGS", "ZONES" -> value instanceof List<?> list && list.size() <= 500
                        && (!field.getRequired() || !list.isEmpty()) && list.size() == new HashSet<>(list).size()
                        && list.stream().allMatch(v -> v instanceof String s && !s.isBlank() && s.length() <= 80
                        && (field.getOptions().isEmpty() || field.getOptions().contains(s)));
                case "SWITCH" -> value instanceof Boolean;
                case "CLOCK" -> value instanceof String time && time.matches("([01][0-9]|2[0-3]):[0-5][0-9]");
                case "SELECT" -> value instanceof String s && field.getOptions().contains(s);
                default -> false;
            };
            if (!valid) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, definition.getLabel() + "参数错误 " + key);
            }
        }
        if (!unknown.isEmpty() || (Boolean.FALSE.equals(params.get("group")) && ((List<?>) params.get("values")).isEmpty())
                || (item.getRuleCode() == RuleCodeEnum.WINDOW && params.get("start").equals(params.get("end")))) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, definition.getLabel() + "存在无效参数或空条件");
        }
    }
}
