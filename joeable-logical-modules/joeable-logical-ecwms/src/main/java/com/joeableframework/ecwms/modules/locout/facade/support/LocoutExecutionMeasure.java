package com.joeableframework.ecwms.modules.locout.facade.support;

import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobPickItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobReviewItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutLoadItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.measure.StockMeasure;

/** 出库各阶段的实测值保持来源单位，按剩余量分摊。 */
public final class LocoutExecutionMeasure {
    private LocoutExecutionMeasure() {
    }

    public static StockMeasure plan(LocoutJobPickItem row) {
        return new StockMeasure(row.getPlanQty(), row.getPlanPiece(), row.getPlanArea(),
                row.getPlanVolume(), row.getPlanGrossWeight(), row.getPlanNetWeight());
    }

    public static void plan(LocoutJobPickItem row, StockMeasure amount) {
        row.setPlanQty(amount.getQty());
        row.setPlanPiece(amount.getPiece());
        row.setPlanArea(amount.getArea());
        row.setPlanVolume(amount.getVolume());
        row.setPlanGrossWeight(amount.getGross());
        row.setPlanNetWeight(amount.getNet());
    }

    public static StockMeasure pick(LocoutJobPickItem row) {
        return new StockMeasure(row.getPickQty(), row.getPickPiece(), row.getPickArea(),
                row.getPickVolume(), row.getPickGrossWeight(), row.getPickNetWeight());
    }

    public static void pick(LocoutJobPickItem row, StockMeasure amount) {
        row.setPickQty(amount.getQty());
        row.setPickPiece(amount.getPiece());
        row.setPickArea(amount.getArea());
        row.setPickVolume(amount.getVolume());
        row.setPickGrossWeight(amount.getGross());
        row.setPickNetWeight(amount.getNet());
    }

    public static StockMeasure review(LocoutJobPickItem row) {
        return new StockMeasure(row.getReviewQty(), row.getReviewPiece(), row.getReviewArea(),
                row.getReviewVolume(), row.getReviewGrossWeight(), row.getReviewNetWeight());
    }

    public static void review(LocoutJobPickItem row, StockMeasure amount) {
        row.setReviewQty(amount.getQty());
        row.setReviewPiece(amount.getPiece());
        row.setReviewArea(amount.getArea());
        row.setReviewVolume(amount.getVolume());
        row.setReviewGrossWeight(amount.getGross());
        row.setReviewNetWeight(amount.getNet());
    }

    public static StockMeasure review(LocoutJobReviewItem row) {
        return new StockMeasure(row.getReviewQty(), row.getReviewPiece(), row.getReviewArea(),
                row.getReviewVolume(), row.getReviewGrossWeight(), row.getReviewNetWeight());
    }

    public static void review(LocoutJobReviewItem row, StockMeasure amount) {
        row.setReviewQty(amount.getQty());
        row.setReviewPiece(amount.getPiece());
        row.setReviewArea(amount.getArea());
        row.setReviewVolume(amount.getVolume());
        row.setReviewGrossWeight(amount.getGross());
        row.setReviewNetWeight(amount.getNet());
    }

    public static StockMeasure load(LocoutJobReviewItem row) {
        return new StockMeasure(row.getLoadQty(), row.getLoadPiece(), row.getLoadArea(),
                row.getLoadVolume(), row.getLoadGrossWeight(), row.getLoadNetWeight());
    }

    public static void load(LocoutJobReviewItem row, StockMeasure amount) {
        row.setLoadQty(amount.getQty());
        row.setLoadPiece(amount.getPiece());
        row.setLoadArea(amount.getArea());
        row.setLoadVolume(amount.getVolume());
        row.setLoadGrossWeight(amount.getGross());
        row.setLoadNetWeight(amount.getNet());
    }

    public static void load(LocoutLoadItem row, StockMeasure amount) {
        row.setLoadQty(amount.getQty());
        row.setLoadPiece(amount.getPiece());
        row.setLoadArea(amount.getArea());
        row.setLoadVolume(amount.getVolume());
        row.setLoadGrossWeight(amount.getGross());
        row.setLoadNetWeight(amount.getNet());
    }

    public static void stock(StockItem row, StockMeasure amount) {
        row.setStockQty(amount.getQty());
        row.setStockPiece(amount.getPiece());
        row.setStockArea(amount.getArea());
        row.setStockVolume(amount.getVolume());
        row.setStockGrossWeight(amount.getGross());
        row.setStockNetWeight(amount.getNet());
    }
}
