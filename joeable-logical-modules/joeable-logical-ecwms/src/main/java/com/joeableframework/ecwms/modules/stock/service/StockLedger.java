package com.joeableframework.ecwms.modules.stock.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.common.enums.StockChangeEnum;
import com.joeableframework.ecwms.common.enums.StockStageEnum;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJob;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEvent;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEventItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockUsed;
import com.joeableframework.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 调用方在事务中持有仓库和作业锁，每次确认共用一张事件头。 */
@Service
@RequiredArgsConstructor
public class StockLedger {

    private final IStockEventService stockEventService;
    private final IStockEventItemService stockEventItemService;
    private final IStockItemService stockItemService;
    private final IStockUsedService stockUsedService;
    private final JsonMapper jsonMapper;

    public StockEvent find(LocinJob job, StockChangeEnum type, String eventKey, Object param) {
        String key = type.getCode() + "/" + job.getLocinJobId() + "/" + eventKey;
        return find(key, param);
    }

    public StockEvent find(String key, Object param) {
        if (key == null || key.isBlank() || key.length() > 160) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "业务执行标识无效");
        }
        var previous = stockEventService.getOneOpt(Wrappers.<StockEvent>lambdaQuery()
                .eq(StockEvent::getEventKey, key)).orElse(null);
        if (previous != null && !hash(param).equals(previous.getRequestHash())) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "同一操作标识不能提交不同内容");
        }
        return previous;
    }

    public String hash(Object param) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(jsonMapper.writeValueAsBytes(param)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public StockEvent begin(LocinJob job, StockChangeEnum type, String eventKey, Object param) {
        return begin(type.getCode() + "/" + job.getLocinJobId() + "/" + eventKey, param, job.getWarehouseId(),
                job.getSysOrgCode(), "w_locin_job", job.getLocinJobId(), job.getLocinJobNo());
    }

    public StockEvent begin(String key, Object param, String warehouseId, String orgCode, String table, String id, String no) {
        var event = header(warehouseId, orgCode, table, id, no);
        event.setEventKey(key);
        event.setRequestHash(hash(param));
        if (!stockEventService.save(event)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
        return event;
    }

    private StockEvent header(String warehouseId, String orgCode, String table, String id, String no) {
        var event = new StockEvent();
        event.setWarehouseId(warehouseId);
        event.setSysOrgCode(orgCode);
        event.setBizTable(table);
        event.setBizId(id);
        event.setBizNo(no);
        event.setEventTime(LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS));
        event.setOperatorId(SecurityUtil.requireLoginUser().getSysUserId());
        event.setCreateTime(event.getEventTime());
        event.setCreateId(event.getOperatorId());
        return event;
    }

    public void receive(StockEvent event, int lineNo, StockItem item, String actItemId) {
        var delta = movement(event, lineNo, null, StockChangeEnum.RECEIVE, item, actItemId);
        insert(event, item, delta);
    }

    public void transfer(StockEvent event, int pairNo, StockItem source, StockItem target, String bizItemId) {
        transfer(event, pairNo, source, target, bizItemId, false, false);
    }

    public void move(StockEvent event, int pairNo, StockItem source, StockItem target, String moveItemId, boolean planned) {
        transfer(event, pairNo, source, target, moveItemId, true, planned);
    }

    private void transfer(StockEvent event, int pairNo, StockItem source, StockItem target, String bizItemId,
                          boolean move, boolean planned) {
        if (source.getStockStage() != (move ? StockStageEnum.STORED : StockStageEnum.RECEIVING)
                || target.getStockStage() != StockStageEnum.STORED || target.getStockQty().signum() <= 0
                || !source.getWarehouseId().equals(event.getWarehouseId())
                || !source.getStockOriginId().equals(target.getStockOriginId())
                || source.getQcStatus() != target.getQcStatus()
                || !source.getWarehouseId().equals(target.getWarehouseId())
                || !source.getEntrusterId().equals(target.getEntrusterId())
                || !source.getShipperId().equals(target.getShipperId()) || !source.getSkuId().equals(target.getSkuId())) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "上架来源、货权或品质不一致");
        }
        var out = movement(event, pairNo * 2 - 1, pairNo, move ? StockChangeEnum.REMOVE : StockChangeEnum.PUTAWAY,
                target, bizItemId);
        if (planned) {
            var hold = reservation(source, bizItemId);
            reduce(hold, target.getStockQty(), false);
            out.setStockUsedId(hold.getStockUsedId());
            out.setDeltaUsedQty(target.getStockQty().negate());
        }
        negate(out);
        apply(source, out);
        var in = movement(event, pairNo * 2, pairNo, move ? StockChangeEnum.PLACE : StockChangeEnum.PUTAWAY, target, bizItemId);
        insert(event, target, in);
    }

    public void gain(StockEvent event, int lineNo, StockItem item, String bizItemId) {
        requireStored(event, item, item.getStockQty());
        insert(event, item, movement(event, lineNo, null, StockChangeEnum.GAIN, item, bizItemId));
    }

    public void loss(StockEvent event, int lineNo, StockItem item, BigDecimal qty, String bizItemId) {
        requireStored(event, item, qty);
        var portion = StockMeasure.remaining(item).take(qty);
        var delta = movement(event, lineNo, null, StockChangeEnum.LOSS, item, bizItemId);
        delta.setDeltaQty(qty);
        delta.setDeltaPiece(portion.getPiece());
        delta.setDeltaArea(portion.getArea());
        delta.setDeltaVolume(portion.getVolume());
        delta.setDeltaNetWeight(portion.getNet());
        delta.setDeltaGrossWeight(portion.getGross());
        negate(delta);
        apply(item, delta);
    }

    public void freeze(StockEvent event, int lineNo, StockItem item, BigDecimal signedQty, String bizItemId) {
        requireStored(event, item, signedQty.abs());
        var type = signedQty.signum() > 0 ? StockChangeEnum.FREEZE : StockChangeEnum.UNFREEZE;
        var delta = constraint(event, lineNo, item, type, bizItemId);
        delta.setDeltaFrozenQty(signedQty);
        apply(item, delta);
    }

    public StockUsed lock(StockEvent event, int lineNo, StockItem item, BigDecimal qty, String moveItemId) {
        requireStored(event, item, qty);
        var hold = new StockUsed();
        hold.setStockItemId(item.getStockItemId());
        hold.setLocnerMoveItemId(moveItemId);
        hold.setUsedTime(event.getEventTime());
        hold.setSysOrgCode(event.getSysOrgCode());
        hold.setInQty(qty);
        hold.setUsedQty(qty);
        hold.setOutQty(BigDecimal.ZERO);
        hold.setLoadQty(BigDecimal.ZERO);
        hold.setReleaseQty(BigDecimal.ZERO);
        if (!stockUsedService.save(hold)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
        var delta = constraint(event, lineNo, item, StockChangeEnum.LOCK, moveItemId);
        delta.setStockUsedId(hold.getStockUsedId());
        delta.setDeltaUsedQty(qty);
        apply(item, delta);
        return hold;
    }

    public void unlock(StockEvent event, int lineNo, StockItem item, String moveItemId) {
        var hold = reservation(item, moveItemId);
        var qty = hold.getUsedQty();
        requireStored(event, item, qty);
        reduce(hold, qty, true);
        var delta = constraint(event, lineNo, item, StockChangeEnum.UNLOCK, moveItemId);
        delta.setStockUsedId(hold.getStockUsedId());
        delta.setDeltaUsedQty(qty.negate());
        apply(item, delta);
    }

    /** 任务可能重复使用同一笔来源，累计量在原占用行上继续记账。 */
    public StockUsed reserve(StockEvent event, int lineNo, StockItem item, BigDecimal qty, String taskId, String pickId) {
        requireStored(event, item, qty);
        if (item.getQcStatus() != QcStatusEnum.NORMAL
                || qty.compareTo(item.getStockQty().subtract(item.getUsedQty()).subtract(item.getFrozenQty())) > 0) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "可分配正品库存不足");
        }
        var hold = increase(event, item, qty, taskId);
        var line = constraint(event, lineNo, item, StockChangeEnum.RESERVE, pickId);
        line.setStockUsedId(hold.getStockUsedId());
        line.setDeltaUsedQty(qty);
        apply(item, line);
        return hold;
    }

    public void release(StockEvent event, int lineNo, StockItem item, BigDecimal qty, String taskId, String pickId) {
        requireStored(event, item, qty);
        var hold = decrease(item, taskId, qty, StockChangeEnum.RELEASE);
        var line = constraint(event, lineNo, item, StockChangeEnum.RELEASE, pickId);
        line.setStockUsedId(hold.getStockUsedId());
        line.setDeltaUsedQty(qty.negate());
        apply(item, line);
    }

    /** 一次实拣建立一笔独立的复核区库存，实物和任务占用同时转移。 */
    public StockUsed pick(StockEvent event, int pairNo, StockItem source, StockItem target, String taskId, String pickId) {
        checkPair(event, source, target);
        if (target.getStockItemId() != null) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "拣货必须建立独立的复核区库存");
        }
        var qty = target.getStockQty();
        var out = movement(event, pairNo * 2 - 1, pairNo, StockChangeEnum.PICK, target, pickId);
        out.setStockUsedId(decrease(source, taskId, qty, StockChangeEnum.PICK).getStockUsedId());
        negate(out);
        out.setDeltaUsedQty(qty.negate());
        apply(source, out);

        target.setUsedQty(qty);
        target.setFrozenQty(BigDecimal.ZERO);
        if (!stockItemService.save(target)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
        var hold = increase(event, target, qty, taskId);
        var in = movement(event, pairNo * 2, pairNo, StockChangeEnum.STAGE, target, pickId);
        in.setStockUsedId(hold.getStockUsedId());
        in.setDeltaUsedQty(qty);
        in.setBeforeQty(BigDecimal.ZERO);
        in.setBeforeUsedQty(BigDecimal.ZERO);
        in.setBeforeFrozenQty(BigDecimal.ZERO);
        append(target, in);
        return hold;
    }

    /** 退回原库位及原任务占用，保留复核区零余额行与双向流水。 */
    public void rollbackPick(StockEvent event, int pairNo, StockItem source, StockItem target,
                             String taskId, String pickId) {
        checkPair(event, source, target);
        var qty = target.getStockQty();
        if (qty.compareTo(target.getUsedQty()) != 0 || target.getFrozenQty().signum() != 0) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "对应复核库存无法完整回库");
        }
        var out = movement(event, pairNo * 2 - 1, pairNo, StockChangeEnum.ROLLBACK, target, pickId);
        var in = movement(event, pairNo * 2, pairNo, StockChangeEnum.ROLLBACK, target, pickId);
        out.setStockUsedId(decrease(target, taskId, qty, StockChangeEnum.ROLLBACK).getStockUsedId());
        negate(out);
        out.setDeltaUsedQty(qty.negate());
        apply(target, out);
        in.setStockUsedId(increase(event, source, qty, taskId).getStockUsedId());
        in.setDeltaUsedQty(qty);
        apply(source, in);
    }

    public void load(StockEvent event, int lineNo, StockItem item, StockMeasure portion,
                     String taskId, String loadItemId) {
        if (!event.getWarehouseId().equals(item.getWarehouseId()) || item.getStockStage() != StockStageEnum.REVIEW
                || item.getQcStatus() != QcStatusEnum.NORMAL || item.getFrozenQty().signum() != 0
                || portion.getQty().signum() <= 0 || portion.getQty().compareTo(item.getStockQty()) > 0) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "复核库存不足或不允许出库");
        }
        var hold = decrease(item, taskId, portion.getQty(), StockChangeEnum.LOAD);
        var delta = movement(event, lineNo, null, StockChangeEnum.LOAD, item, loadItemId);
        delta.setStockUsedId(hold.getStockUsedId());
        delta.setDeltaUsedQty(portion.getQty().negate());
        delta.setDeltaQty(portion.getQty());
        delta.setDeltaPiece(portion.getPiece());
        delta.setDeltaArea(portion.getArea());
        delta.setDeltaVolume(portion.getVolume());
        delta.setDeltaGrossWeight(portion.getGross());
        delta.setDeltaNetWeight(portion.getNet());
        negate(delta);
        apply(item, delta);
    }

    private void checkPair(StockEvent event, StockItem source, StockItem target) {
        requireStored(event, source, target.getStockQty());
        if (target.getStockStage() != StockStageEnum.REVIEW || source.getQcStatus() != QcStatusEnum.NORMAL
                || source.getQcStatus() != target.getQcStatus() || !source.getWarehouseId().equals(target.getWarehouseId())
                || !source.getStockOriginId().equals(target.getStockOriginId())
                || !source.getEntrusterId().equals(target.getEntrusterId())
                || !source.getShipperId().equals(target.getShipperId()) || !source.getSkuId().equals(target.getSkuId())
                || !Objects.equals(source.getQtyUnit(), target.getQtyUnit())
                || !Objects.equals(source.getPieceUnit(), target.getPieceUnit())
                || !Objects.equals(source.getWeightUnit(), target.getWeightUnit())
                || !Objects.equals(source.getVolumeUnit(), target.getVolumeUnit())
                || !Objects.equals(source.getAreaUnit(), target.getAreaUnit())) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "拣货来源、货权、品质或计量单位不符");
        }
    }

    private StockUsed taskHold(StockItem item, String taskId) {
        if (taskId == null || item.getStockItemId() == null) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE, "缺少出库任务或实际库存");
        }
        return stockUsedService.getOneOpt(Wrappers.<StockUsed>lambdaQuery()
                .eq(StockUsed::getLocoutJobTaskItemId, taskId).eq(StockUsed::getStockItemId, item.getStockItemId())
                .last("FOR UPDATE")).orElse(null);
    }

    private StockUsed increase(StockEvent event, StockItem item, BigDecimal qty, String taskId) {
        var hold = taskHold(item, taskId);
        if (hold == null) {
            hold = new StockUsed();
            hold.setStockItemId(item.getStockItemId());
            hold.setLocoutJobTaskItemId(taskId);
            hold.setSysOrgCode(event.getSysOrgCode());
            hold.setInQty(BigDecimal.ZERO);
            hold.setUsedQty(BigDecimal.ZERO);
            hold.setOutQty(BigDecimal.ZERO);
            hold.setLoadQty(BigDecimal.ZERO);
            hold.setReleaseQty(BigDecimal.ZERO);
        }
        hold.setUsedTime(event.getEventTime());
        hold.setInQty(hold.getInQty().add(qty));
        hold.setUsedQty(hold.getUsedQty().add(qty));
        if (hold.getStockUsedId() == null) {
            if (!stockUsedService.save(hold)) {
                throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
            }
        } else if (!stockUsedService.updateById(hold)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return hold;
    }

    private StockUsed decrease(StockItem item, String taskId, BigDecimal qty, StockChangeEnum action) {
        var hold = taskHold(item, taskId);
        if (hold == null || qty.signum() <= 0 || qty.compareTo(hold.getUsedQty()) > 0) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "没有足够的当前任务占用");
        }
        hold.setUsedQty(hold.getUsedQty().subtract(qty));
        switch (action) {
            case RELEASE -> hold.setReleaseQty(hold.getReleaseQty().add(qty));
            case PICK, ROLLBACK -> hold.setOutQty(hold.getOutQty().add(qty));
            case LOAD -> hold.setLoadQty(hold.getLoadQty().add(qty));
            default -> throw new BusinessException(ResultCode.INVALID_ARGUMENT, "出库占用变动类型错误");
        }
        if (!stockUsedService.updateById(hold)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        return hold;
    }

    private StockUsed reservation(StockItem item, String moveItemId) {
        return stockUsedService.getOneOpt(Wrappers.<StockUsed>lambdaQuery()
                .eq(StockUsed::getLocnerMoveItemId, moveItemId).eq(StockUsed::getStockItemId, item.getStockItemId())
                .last("FOR UPDATE")).orElseThrow(() -> new BusinessException(ResultCode.INVALID_REFERENCE, "移仓占用已失效"));
    }

    private void reduce(StockUsed hold, BigDecimal qty, boolean cancel) {
        if (qty.signum() <= 0 || qty.compareTo(hold.getUsedQty()) > 0) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "移仓数量超过本行占用");
        }
        hold.setUsedQty(hold.getUsedQty().subtract(qty));
        if (cancel) {
            hold.setReleaseQty(hold.getReleaseQty().add(qty));
        } else {
            hold.setOutQty(hold.getOutQty().add(qty));
        }
        if (!stockUsedService.updateById(hold)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
    }

    private void requireStored(StockEvent event, StockItem item, BigDecimal qty) {
        if (item.getStockStage() != StockStageEnum.STORED || !event.getWarehouseId().equals(item.getWarehouseId())
                || qty == null || qty.signum() <= 0) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "请选择当前仓库的已上架库存并填写正数数量");
        }
    }

    private StockEventItem constraint(StockEvent event, int index, StockItem item, StockChangeEnum type, String bizItemId) {
        var delta = movement(event, index, null, type, item, bizItemId);
        delta.setDeltaQty(BigDecimal.ZERO);
        delta.setDeltaPiece(BigDecimal.ZERO);
        delta.setDeltaArea(BigDecimal.ZERO);
        delta.setDeltaVolume(BigDecimal.ZERO);
        delta.setDeltaNetWeight(BigDecimal.ZERO);
        delta.setDeltaGrossWeight(BigDecimal.ZERO);
        return delta;
    }

    private void insert(StockEvent event, StockItem item, StockEventItem line) {
        if (!event.getWarehouseId().equals(item.getWarehouseId()) || item.getStockQty().signum() <= 0
                || item.getStockItemId() != null || item.getQcStatus() == null) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "库存入账信息不完整");
        }
        item.setUsedQty(BigDecimal.ZERO);
        item.setFrozenQty(BigDecimal.ZERO);
        if (!stockItemService.save(item)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
        line.setBeforeQty(BigDecimal.ZERO);
        line.setBeforeUsedQty(BigDecimal.ZERO);
        line.setBeforeFrozenQty(BigDecimal.ZERO);
        append(item, line);
    }

    private StockEventItem movement(StockEvent event, int index, Integer pair, StockChangeEnum type,
                                    StockItem quantity, String bizItemId) {
        var line = new StockEventItem();
        line.setStockEventId(event.getStockEventId());
        line.setSysOrgCode(event.getSysOrgCode());
        line.setLineNo(index);
        line.setPairNo(pair);
        line.setChangeType(type);
        line.setBizItemId(bizItemId);
        line.setCreateId(event.getOperatorId());
        line.setCreateTime(event.getEventTime());
        line.setDeltaUsedQty(BigDecimal.ZERO);
        line.setDeltaFrozenQty(BigDecimal.ZERO);
        line.setDeltaQty(quantity.getStockQty());
        line.setDeltaPiece(quantity.getStockPiece());
        line.setDeltaNetWeight(quantity.getStockNetWeight());
        line.setDeltaGrossWeight(quantity.getStockGrossWeight());
        line.setDeltaVolume(quantity.getStockVolume());
        line.setDeltaArea(quantity.getStockArea());
        return line;
    }

    private void negate(StockEventItem line) {
        line.setDeltaQty(line.getDeltaQty().negate());
        line.setDeltaPiece(negative(line.getDeltaPiece()));
        line.setDeltaVolume(negative(line.getDeltaVolume()));
        line.setDeltaGrossWeight(negative(line.getDeltaGrossWeight()));
        line.setDeltaNetWeight(negative(line.getDeltaNetWeight()));
        line.setDeltaArea(negative(line.getDeltaArea()));
    }

    private BigDecimal negative(BigDecimal value) {
        return value == null ? null : value.negate();
    }

    private void apply(StockItem item, StockEventItem line) {
        line.setBeforeQty(item.getStockQty());
        line.setBeforeUsedQty(item.getUsedQty());
        line.setBeforeFrozenQty(item.getFrozenQty());
        item.setUsedQty(item.getUsedQty().add(line.getDeltaUsedQty()));
        item.setFrozenQty(item.getFrozenQty().add(line.getDeltaFrozenQty()));
        item.setStockQty(item.getStockQty().add(line.getDeltaQty()));
        if (item.getUsedQty().signum() < 0 || item.getFrozenQty().signum() < 0
                || item.getStockQty().compareTo(item.getUsedQty().add(item.getFrozenQty())) < 0) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "库存不足或已被占用、冻结");
        }
        if (line.getDeltaQty().signum() != 0) {
            boolean empty = item.getStockQty().signum() == 0;
            item.setStockPiece(balance(item.getStockPiece(), line.getDeltaPiece(), empty));
            item.setStockVolume(balance(item.getStockVolume(), line.getDeltaVolume(), empty));
            item.setStockNetWeight(balance(item.getStockNetWeight(), line.getDeltaNetWeight(), empty));
            item.setStockGrossWeight(balance(item.getStockGrossWeight(), line.getDeltaGrossWeight(), empty));
            item.setStockArea(balance(item.getStockArea(), line.getDeltaArea(), empty));
        }
        if (!stockItemService.updateById(item)) {
            throw new BusinessException(ResultCode.VERSION_CONFLICT);
        }
        append(item, line);
    }

    private BigDecimal balance(BigDecimal value, BigDecimal delta, boolean empty) {
        if (value == null && delta == null) {
            return null;
        }
        if (value == null || delta == null) {
            throw new BusinessException(ResultCode.INVALID_ARGUMENT, "转移前后缺少对应的实测计量数据");
        }
        var next = value.add(delta);
        if (next.signum() < 0 || empty && next.signum() != 0) {
            throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "件数、重量、体积或面积未能守恒");
        }
        return next;
    }

    private void append(StockItem item, StockEventItem line) {
        line.setStockOriginId(item.getStockOriginId());
        line.setStockItemId(item.getStockItemId());
        line.setWareBinId(item.getWareBinId());
        line.setPalletNo(item.getPalletNo());
        line.setStockStage(item.getStockStage());
        line.setQcStatus(item.getQcStatus());
        line.setAfterQty(item.getStockQty());
        line.setAfterUsedQty(item.getUsedQty());
        line.setAfterFrozenQty(item.getFrozenQty());
        if (!stockEventItemService.save(line)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
    }

    public List<StockEventItem> reverse(LocinJob job, StockChangeEnum type, String stockEventId) {
        var original = stockEventService.getOptById(stockEventId)
                .filter(e -> job.getLocinJobId().equals(e.getBizId()) && "w_locin_job".equals(e.getBizTable())
                        && job.getWarehouseId().equals(e.getWarehouseId()) && e.getReversedEventId() == null)
                .orElseThrow(() -> new BusinessException(ResultCode.INVALID_REFERENCE));
        if (stockEventService.exists(Wrappers.<StockEvent>lambdaQuery().eq(StockEvent::getReversedEventId, stockEventId))) {
            throw new BusinessException(ResultCode.DUPLICATE_SUBMISSION, "该笔业务已经冲销");
        }
        var entries = stockEventItemService.list(Wrappers.<StockEventItem>lambdaQuery()
                .eq(StockEventItem::getStockEventId, original.getStockEventId()).orderByDesc(StockEventItem::getLineNo));
        if (entries.isEmpty() || entries.stream().anyMatch(line -> line.getChangeType() != type)) {
            throw new BusinessException(ResultCode.INVALID_REFERENCE);
        }
        var event = header(job.getWarehouseId(), job.getSysOrgCode(), "w_locin_job", job.getLocinJobId(), job.getLocinJobNo());
        event.setReversedEventId(stockEventId);
        event.setEventKey("REVERSE/" + stockEventId);
        if (!stockEventService.save(event)) {
            throw new BusinessException(ResultCode.DATA_WRITE_FAILED);
        }
        var ids = entries.stream().map(StockEventItem::getStockItemId).distinct().sorted().toList();
        var rows = stockItemService.list(Wrappers.<StockItem>lambdaQuery().in(StockItem::getStockItemId, ids)
                .orderByAsc(StockItem::getStockItemId).last("FOR UPDATE")).stream()
                .collect(Collectors.toMap(StockItem::getStockItemId, Function.identity()));
        int index = 0;
        for (var originalLine : entries) {
            var item = rows.get(originalLine.getStockItemId());
            if (item == null || !job.getWarehouseId().equals(item.getWarehouseId())
                    || !originalLine.getStockOriginId().equals(item.getStockOriginId())
                    || !originalLine.getWareBinId().equals(item.getWareBinId())
                    || originalLine.getStockStage() != item.getStockStage()
                    || !Objects.equals(originalLine.getPalletNo(), item.getPalletNo())
                    || item.getQcStatus() != originalLine.getQcStatus()
                    || originalLine.getDeltaQty().signum() > 0 && item.getStockQty().compareTo(originalLine.getDeltaQty()) != 0) {
                throw new BusinessException(ResultCode.RESOURCE_CONFLICT, "原库存已发生后续业务，不能冲销");
            }
            var inverse = movement(event, ++index, originalLine.getPairNo(), type, item, originalLine.getBizItemId());
            inverse.setDeltaQty(originalLine.getDeltaQty().negate());
            inverse.setDeltaPiece(negative(originalLine.getDeltaPiece()));
            inverse.setDeltaVolume(negative(originalLine.getDeltaVolume()));
            inverse.setDeltaNetWeight(negative(originalLine.getDeltaNetWeight()));
            inverse.setDeltaGrossWeight(negative(originalLine.getDeltaGrossWeight()));
            inverse.setDeltaArea(negative(originalLine.getDeltaArea()));
            apply(item, inverse);
        }
        return entries;
    }
}
