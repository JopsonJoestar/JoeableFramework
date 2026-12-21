package com.joeableframework.ecwms.modules.stock.measure;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobPlanItem;
import com.joeableframework.ecwms.modules.locner.domain.entity.LocnerMoveItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import lombok.Value;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** 从可用余量分摊各实测值，最后一笔直接取余量。未知计量不推定为零。 */
@Value
public class StockMeasure {
    BigDecimal qty;
    BigDecimal piece;
    BigDecimal area;
    BigDecimal volume;
    BigDecimal gross;
    BigDecimal net;

    public static StockMeasure remaining(StockItem stock) {
        return new StockMeasure(stock.getStockQty(), stock.getStockPiece(), stock.getStockArea(), stock.getStockVolume(),
                stock.getStockGrossWeight(), stock.getStockNetWeight());
    }

    public static StockMeasure outstanding(LocinJobPlanItem plan) {
        return new StockMeasure(plan.getPlanQty().subtract(plan.getPutQty()),
                difference(plan.getPlanPiece(), plan.getPutPiece()), difference(plan.getPlanArea(), plan.getPutArea()),
                difference(plan.getPlanVolume(), plan.getPutVolume()), difference(plan.getPlanGrossWeight(), plan.getPutGrossWeight()),
                difference(plan.getPlanNetWeight(), plan.getPutNetWeight()));
    }

    public static StockMeasure outstanding(LocnerMoveItem plan) {
        return new StockMeasure(plan.getPlanQty().subtract(plan.getMoveQty()),
                difference(plan.getPlanPiece(), plan.getMovePiece()), difference(plan.getPlanArea(), plan.getMoveArea()),
                difference(plan.getPlanVolume(), plan.getMoveVolume()), difference(plan.getPlanGrossWeight(), plan.getMoveGrossWeight()),
                difference(plan.getPlanNetWeight(), plan.getMoveNetWeight()));
    }

    public StockMeasure take(BigDecimal amount) {
        if (amount.signum() <= 0 || amount.compareTo(qty) > 0) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "超出本次可操作数量");
        }
        if (amount.compareTo(qty) == 0) {
            return this;
        }
        return new StockMeasure(amount, share(piece, amount), share(area, amount), share(volume, amount),
                share(gross, amount), share(net, amount));
    }

    public StockMeasure subtract(StockMeasure part) {
        return new StockMeasure(qty.subtract(part.qty), difference(piece, part.piece), difference(area, part.area),
                difference(volume, part.volume), difference(gross, part.gross), difference(net, part.net));
    }

    private BigDecimal share(BigDecimal value, BigDecimal amount) {
        return value == null ? null : value.multiply(amount).divide(qty, 6, RoundingMode.HALF_UP);
    }

    private static BigDecimal difference(BigDecimal value, BigDecimal part) {
        return value == null || part == null ? value : value.subtract(part);
    }
}
