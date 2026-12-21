package com.joeableframework.ecwms.modules.locout.domain;

import com.joeableframework.ecwms.common.enums.QcStatusEnum;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockOrigin;
import lombok.Value;

import java.time.LocalDate;

/** 仅聚合实物特征一致的明细，不改变后台实际的任务和库存来源。 */
@Value
public class LocoutPickGroupKey {
    String warehouseId;
    String wareBinId;
    String entrusterId;
    String shipperId;
    String skuId;
    String palletNo;
    QcStatusEnum qcStatus;
    String batchNo;
    String packId;
    LocalDate productionDate;
    LocalDate expiryDate;
    String supplierId;
    String countryCode;
    Boolean bonded;
    String customsRecordNo;
    String customsEmsNo;
    String qtyUnit;
    String pieceUnit;

    public static LocoutPickGroupKey of(StockItem stock, StockOrigin origin) {
        return new LocoutPickGroupKey(stock.getWarehouseId(), stock.getWareBinId(), stock.getEntrusterId(),
                stock.getShipperId(), stock.getSkuId(), stock.getPalletNo(), stock.getQcStatus(),
                origin.getBatchNo(), origin.getPackId(), origin.getProductionDate(), origin.getExpiryDate(),
                origin.getSupplierId(), origin.getCountryCode(), origin.getBonded(), origin.getCustomsRecordNo(),
                origin.getCustomsEmsNo(), stock.getQtyUnit(), stock.getPieceUnit());
    }
}
