package com.joeableframework.ecwms.modules.locin.facade.support;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.basedata.domain.dto.result.SkuPackSnapshot;
import com.joeableframework.ecwms.modules.basedata.domain.entity.Sku;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.ReceiveItemParam;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobActItem;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobTaskItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** 按任务比例折算件数。每行取累计值之差，分批收货也能收尽最后一位尾差。 */
@Component
@RequiredArgsConstructor
public class LocinJobActMeasure {

    private final JsonMapper jsonMapper;

    void calculate(LocinJobTaskItem task, Sku sku, ReceiveItemParam line, int precision) {
        var qty = line.getQty();
        if (qty.stripTrailingZeros().scale() > precision) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "实收数量超出商品主单位精度");
        }
        BigDecimal before = zero(task.getActQty());
        if (task.getTaskPiece() != null && task.getTaskPiece().signum() > 0) {
            line.setPiece(share(task.getTaskPiece(), task.getTaskQty(), before, qty));
        } else {
            var factor = factor(task);
            if (factor != null && factor.signum() > 0) {
                line.setPiece(share(BigDecimal.ONE, factor, before, qty));
            } else if (line.getPiece() == null) {
                throw new BusinessException(ResultCode.INVALID_ARGUMENT, "缺少可靠的包装比例，请填写件数");
            }
        }
        line.setVolume(estimate(line.getVolume(), task.getTaskVolume(), task.getTaskQty(), before, qty,
                Objects.equals(task.getVolumeUnit(), sku.getVolumeUnit()) ? sku.getConvertedVolume() : null));
        line.setNetWeight(estimate(line.getNetWeight(), task.getTaskNetWeight(), task.getTaskQty(), before, qty,
                Objects.equals(task.getWeightUnit(), sku.getWeightUnit()) ? sku.getConvertedNetWeight() : null));
        line.setGrossWeight(estimate(line.getGrossWeight(), task.getTaskGrossWeight(), task.getTaskQty(), before, qty,
                Objects.equals(task.getWeightUnit(), sku.getWeightUnit()) ? sku.getConvertedGrossWeight() : null));
        line.setArea(estimate(line.getArea(), null, task.getTaskQty(), before, qty, sku.getConvertedArea()));
        if (line.getNetWeight() != null && line.getGrossWeight() != null && line.getGrossWeight().compareTo(line.getNetWeight()) < 0) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "实收毛重不能低于净重");
        }
        if (line.getArea() != null && sku.getAreaUnit() == null
                || line.getVolume() != null && task.getVolumeUnit() == null
                || (line.getGrossWeight() != null || line.getNetWeight() != null) && task.getWeightUnit() == null) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "实测值缺少对应计量单位");
        }
    }

    BigDecimal factor(LocinJobTaskItem task) {
        var unit = task.getPieceUnit();
        if (unit == null || task.getPackSnapshot() == null) {
            return null;
        }
        var pack = jsonMapper.readValue(task.getPackSnapshot(), SkuPackSnapshot.class);
        if (unit.equals(pack.getMainUnit())) {
            return BigDecimal.ONE;
        }
        if (unit.equals(pack.getOuterUnit())) {
            return pack.getOuterQty();
        }
        if (unit.equals(pack.getInnerUnit())) {
            return pack.getInnerQty();
        }
        return unit.equals(pack.getPalletUnit()) ? pack.getPalletQty() : null;
    }

    private static BigDecimal share(BigDecimal measure, BigDecimal total, BigDecimal before, BigDecimal qty) {
        return before.add(qty).multiply(measure).divide(total, 6, RoundingMode.HALF_UP)
                .subtract(before.multiply(measure).divide(total, 6, RoundingMode.HALF_UP));
    }

    private static BigDecimal estimate(BigDecimal actual, BigDecimal planned, BigDecimal total, BigDecimal before,
                                       BigDecimal qty, BigDecimal converted) {
        if (actual != null) {
            return actual;
        }
        if (planned != null) {
            return share(planned, total, before, qty);
        }
        return converted == null ? null : qty.multiply(converted).setScale(6, RoundingMode.HALF_UP);
    }

    private static BigDecimal zero(BigDecimal value) {
        return Objects.requireNonNullElse(value, BigDecimal.ZERO);
    }

    private static BigDecimal add(BigDecimal before, BigDecimal amount) {
        return amount == null ? before : zero(before).add(amount);
    }

    static void accumulate(LocinJobActItem act, LocinJobTaskItem task, StockItem item, ReceiveItemParam line) {
        item.setStockPiece(add(item.getStockPiece(), line.getPiece()));
        act.setActPiece(add(act.getActPiece(), line.getPiece()));
        task.setActPiece(add(task.getActPiece(), line.getPiece()));
        item.setStockQty(add(item.getStockQty(), line.getQty()));
        act.setActQty(add(act.getActQty(), line.getQty()));
        task.setActQty(add(task.getActQty(), line.getQty()));
        item.setStockVolume(add(item.getStockVolume(), line.getVolume()));
        act.setActVolume(add(act.getActVolume(), line.getVolume()));
        task.setActVolume(add(task.getActVolume(), line.getVolume()));
        item.setStockNetWeight(add(item.getStockNetWeight(), line.getNetWeight()));
        act.setActNetWeight(add(act.getActNetWeight(), line.getNetWeight()));
        task.setActNetWeight(add(task.getActNetWeight(), line.getNetWeight()));
        item.setStockGrossWeight(add(item.getStockGrossWeight(), line.getGrossWeight()));
        act.setActGrossWeight(add(act.getActGrossWeight(), line.getGrossWeight()));
        task.setActGrossWeight(add(task.getActGrossWeight(), line.getGrossWeight()));
        item.setStockArea(add(item.getStockArea(), line.getArea()));
        act.setActArea(add(act.getActArea(), line.getArea()));
    }

    public static void undo(LocinJobTaskItem task, LocinJobActItem act) {
        if (act.getActPiece() != null) {
            task.setActPiece(task.getActPiece().subtract(act.getActPiece()));
        }
        if (act.getActQty() != null) {
            task.setActQty(task.getActQty().subtract(act.getActQty()));
        }
        if (act.getActVolume() != null) {
            task.setActVolume(task.getActVolume().subtract(act.getActVolume()));
        }
        if (act.getActNetWeight() != null) {
            task.setActNetWeight(task.getActNetWeight().subtract(act.getActNetWeight()));
        }
        if (act.getActGrossWeight() != null) {
            task.setActGrossWeight(task.getActGrossWeight().subtract(act.getActGrossWeight()));
        }
    }
}
