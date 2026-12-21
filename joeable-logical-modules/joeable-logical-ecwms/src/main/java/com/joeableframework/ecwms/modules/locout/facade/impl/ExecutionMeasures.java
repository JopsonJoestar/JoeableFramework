package com.joeableframework.ecwms.modules.locout.facade.impl;

import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobPickItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobReviewItem;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutLoadItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.service.StockMeasure;

/** 出库各阶段的实测值保持来源单位，按剩余量分摊。 */
final class ExecutionMeasures {
    private ExecutionMeasures() {
    }

    static StockMeasure plan(LocoutJobPickItem row) {
        return new StockMeasure(row.getPlanQty(), row.getPlanPiece(), row.getPlanArea(),
                row.getPlanVolume(), row.getPlanGrossWeight(), row.getPlanNetWeight());
    }

    static void plan(LocoutJobPickItem row, StockMeasure amount) {
        row.setPlanQty(amount.getQty());
        row.setPlanPiece(amount.getPiece());
        row.setPlanArea(amount.getArea());
        row.setPlanVolume(amount.getVolume());
        row.setPlanGrossWeight(amount.getGross());
        row.setPlanNetWeight(amount.getNet());
    }

    static StockMeasure pick(LocoutJobPickItem row) {
        return new StockMeasure(row.getPickQty(), row.getPickPiece(), row.getPickArea(),
                row.getPickVolume(), row.getPickGrossWeight(), row.getPickNetWeight());
    }

    static void pick(LocoutJobPickItem row, StockMeasure amount) {
        row.setPickQty(amount.getQty());
        row.setPickPiece(amount.getPiece());
        row.setPickArea(amount.getArea());
        row.setPickVolume(amount.getVolume());
        row.setPickGrossWeight(amount.getGross());
        row.setPickNetWeight(amount.getNet());
    }

    static StockMeasure review(LocoutJobPickItem row) {
        return new StockMeasure(row.getReviewQty(), row.getReviewPiece(), row.getReviewArea(),
                row.getReviewVolume(), row.getReviewGrossWeight(), row.getReviewNetWeight());
    }

    static void review(LocoutJobPickItem row, StockMeasure amount) {
        row.setReviewQty(amount.getQty());
        row.setReviewPiece(amount.getPiece());
        row.setReviewArea(amount.getArea());
        row.setReviewVolume(amount.getVolume());
        row.setReviewGrossWeight(amount.getGross());
        row.setReviewNetWeight(amount.getNet());
    }

    static StockMeasure review(LocoutJobReviewItem row) {
        return new StockMeasure(row.getReviewQty(), row.getReviewPiece(), row.getReviewArea(),
                row.getReviewVolume(), row.getReviewGrossWeight(), row.getReviewNetWeight());
    }

    static void review(LocoutJobReviewItem row, StockMeasure amount) {
        row.setReviewQty(amount.getQty());
        row.setReviewPiece(amount.getPiece());
        row.setReviewArea(amount.getArea());
        row.setReviewVolume(amount.getVolume());
        row.setReviewGrossWeight(amount.getGross());
        row.setReviewNetWeight(amount.getNet());
    }

    static StockMeasure load(LocoutJobReviewItem row) {
        return new StockMeasure(row.getLoadQty(), row.getLoadPiece(), row.getLoadArea(),
                row.getLoadVolume(), row.getLoadGrossWeight(), row.getLoadNetWeight());
    }

    static void load(LocoutJobReviewItem row, StockMeasure amount) {
        row.setLoadQty(amount.getQty());
        row.setLoadPiece(amount.getPiece());
        row.setLoadArea(amount.getArea());
        row.setLoadVolume(amount.getVolume());
        row.setLoadGrossWeight(amount.getGross());
        row.setLoadNetWeight(amount.getNet());
    }

    static void load(LocoutLoadItem row, StockMeasure amount) {
        row.setLoadQty(amount.getQty());
        row.setLoadPiece(amount.getPiece());
        row.setLoadArea(amount.getArea());
        row.setLoadVolume(amount.getVolume());
        row.setLoadGrossWeight(amount.getGross());
        row.setLoadNetWeight(amount.getNet());
    }

    static void stock(StockItem row, StockMeasure amount) {
        row.setStockQty(amount.getQty());
        row.setStockPiece(amount.getPiece());
        row.setStockArea(amount.getArea());
        row.setStockVolume(amount.getVolume());
        row.setStockGrossWeight(amount.getGross());
        row.setStockNetWeight(amount.getNet());
    }
}
