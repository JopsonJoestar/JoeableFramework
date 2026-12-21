package com.joeableframework.ecwms.modules.locout.facade.support;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocoutOrderStatusEnum;
import com.joeableframework.ecwms.modules.basedata.access.DataAccessScope;
import com.joeableframework.ecwms.modules.locout.convert.LocoutJobTaskItemConvert;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutJobTaskItemParam;
import com.joeableframework.ecwms.modules.locout.domain.dto.result.LocoutOrderItemRow;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJob;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobTaskItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutOrder;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutOrderItem;
import com.joeableframework.ecwms.modules.locout.service.ILocoutOrderItemService;
import com.joeableframework.ecwms.modules.locout.service.ILocoutOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class LocoutOrderAssignment {

    private final DataAccessScope dataAccessScope;
    private final LocoutJobTaskItemConvert locoutJobTaskItemConvert;
    private final ILocoutOrderService locoutOrderService;
    private final ILocoutOrderItemService locoutOrderItemService;

    public LocoutOrder lock(String orderId) {
        if (orderId == null) {
            return null;
        }
        var order = locoutOrderService.getByIdForUpdate(orderId)
                .orElseThrow(() -> new BusinessException(ResultCode.RESOURCE_NOT_FOUND, "出库单据不存在"));
        dataAccessScope.requireVisible(order.getSysOrgCode(), order.getCreateId());
        return order;
    }

    /** 同一订单行可拆成不同托盘任务，保存或审核时按行汇总后与最新额度比较。 */
    public void check(LocoutOrder order, LocoutJob job, List<LocoutJobTaskItem> tasks) {
        if (order == null) {
            if (tasks.stream().anyMatch(task -> task.getLocoutOrderItemId() != null)) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE, "直接作业不能引用订单明细");
            }
            return;
        }
        if (order.getLocoutStatus() != LocoutOrderStatusEnum.AUDITED && order.getLocoutStatus() != LocoutOrderStatusEnum.ASSIGNING) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "订单未审核或已无可下达数量");
        }
        if (!order.getWarehouseId().equals(job.getWarehouseId())
                || !order.getEntrusterId().equals(job.getEntrusterId())
                || !Objects.equals(order.getBonded(), job.getBonded()) || order.getLocoutType() != job.getLocoutType()) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "作业仓库、委托人、保税属性及类型必须与订单一致");
        }
        job.setLocoutOrderNo(order.getLocoutOrderNo());
        var items = locoutOrderItemService.list(Wrappers.<LocoutOrderItem>lambdaQuery()
                        .eq(LocoutOrderItem::getLocoutOrderId, order.getLocoutOrderId())).stream()
                .collect(Collectors.toMap(LocoutOrderItem::getLocoutOrderItemId, Function.identity()));
        var requested = new HashMap<String, BigDecimal>();
        for (var task : tasks) {
            var item = items.get(task.getLocoutOrderItemId());
            if (item == null || !item.getShipperId().equals(task.getShipperId())
                    || !item.getSkuId().equals(task.getSkuId()) || !item.getQtyUnit().equals(task.getQtyUnit())
                    || !item.getPackId().equals(task.getPackId())
                    || item.getBatchNo() != null && !item.getBatchNo().equals(task.getBatchNo())
                    || item.getPalletNo() != null && !item.getPalletNo().equals(task.getPalletNo())
                    || item.getCountryCode() != null && !item.getCountryCode().equals(task.getCountryCode())
                    || item.getSupplierId() != null && !item.getSupplierId().equals(task.getSupplierId())
                    || item.getProductionDate() != null && !item.getProductionDate().equals(task.getProductionDate())
                    || item.getExpiryDate() != null && !item.getExpiryDate().equals(task.getExpiryDate())) {
                throw new BusinessException(ResultCode.INVALID_REFERENCE, "作业商品、货主、包装或指定的库存属性与订单不匹配");
            }
            requested.merge(item.getLocoutOrderItemId(), task.getTaskQty(), BigDecimal::add);
        }
        requested.forEach((id, qty) -> {
            var item = items.get(id);
            if (qty.compareTo(item.getOrderQty().subtract(item.getTaskQty())) > 0) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "订单第" + item.getLineNo() + "行已超出可下达数量");
            }
        });
    }

    /** 整行下达取剩余实数，最后一车承接换算尾差。 */
    public LocoutJobTaskItemParam remaining(LocoutOrderItemRow item) {
        var draft = locoutJobTaskItemConvert.toDraft(item);
        if (item.getOrderPiece() != null) {
            draft.setTaskPiece(item.getOrderPiece().subtract(item.getTaskPiece()).max(BigDecimal.ZERO));
        }
        if (item.getOrderVolume() != null) {
            draft.setTaskVolume(item.getOrderVolume().subtract(item.getTaskVolume()).max(BigDecimal.ZERO));
        }
        if (item.getOrderGrossWeight() != null) {
            draft.setTaskGrossWeight(item.getOrderGrossWeight().subtract(item.getTaskGrossWeight()).max(BigDecimal.ZERO));
        }
        if (item.getOrderNetWeight() != null) {
            draft.setTaskNetWeight(item.getOrderNetWeight().subtract(item.getTaskNetWeight()).max(BigDecimal.ZERO));
        }
        return draft;
    }
}
