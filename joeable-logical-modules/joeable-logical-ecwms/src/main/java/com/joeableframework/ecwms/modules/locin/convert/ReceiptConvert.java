package com.joeableframework.ecwms.modules.locin.convert;

import com.joeableframework.ecwms.modules.basedata.domain.entity.Sku;
import com.joeableframework.ecwms.modules.basedata.domain.entity.WareBin;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.BinScan;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.ReceiptRecord;
import com.joeableframework.ecwms.modules.locin.domain.dto.result.TaskScan;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobActItem;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobTaskItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockEventItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockItem;
import com.joeableframework.ecwms.modules.stock.domain.entity.StockOrigin;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper
public interface ReceiptConvert {

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "locinJobTaskItemId", source = "locinJobTaskItemId")
    @Mapping(target = "skuId", source = "skuId")
    @Mapping(target = "shipperId", source = "shipperId")
    @Mapping(target = "batchNo", source = "batchNo")
    @Mapping(target = "palletNo", source = "palletNo")
    @Mapping(target = "pieceUnit", source = "pieceUnit")
    @Mapping(target = "qtyUnit", source = "qtyUnit")
    @Mapping(target = "productionDate", source = "productionDate")
    @Mapping(target = "expiryDate", source = "expiryDate")
    @Mapping(target = "countryCode", source = "countryCode")
    @Mapping(target = "packId", source = "packId")
    @Mapping(target = "skuName", source = "skuName")
    @Mapping(target = "skuCode", source = "skuCode")
    @Mapping(target = "taskQty", source = "taskQty")
    @Mapping(target = "taskPiece", source = "taskPiece")
    @Mapping(target = "actQty", source = "actQty")
    @Mapping(target = "actPiece", source = "actPiece")
    @Mapping(target = "taskVolume", source = "taskVolume")
    @Mapping(target = "taskGrossWeight", source = "taskGrossWeight")
    @Mapping(target = "taskNetWeight", source = "taskNetWeight")
    TaskScan toScan(LocinJobTaskItem task);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "locinJobTaskItemId", source = "locinJobTaskItemId")
    @Mapping(target = "skuId", source = "skuId")
    @Mapping(target = "shipperId", source = "shipperId")
    @Mapping(target = "batchNo", source = "batchNo")
    @Mapping(target = "palletNo", source = "palletNo")
    @Mapping(target = "pieceUnit", source = "pieceUnit")
    @Mapping(target = "qtyUnit", source = "qtyUnit")
    @Mapping(target = "productionDate", source = "productionDate")
    @Mapping(target = "expiryDate", source = "expiryDate")
    @Mapping(target = "countryCode", source = "countryCode")
    @Mapping(target = "packId", source = "packId")
    @Mapping(target = "sysOrgCode", source = "sysOrgCode")
    @Mapping(target = "entrusterId", source = "entrusterId")
    @Mapping(target = "supplierId", source = "supplierId")
    @Mapping(target = "weightUnit", source = "weightUnit")
    @Mapping(target = "volumeUnit", source = "volumeUnit")
    @Mapping(target = "packSnapshot", source = "packSnapshot")
    @Mapping(target = "price", source = "price")
    @Mapping(target = "currencyCode", source = "currencyCode")
    @Mapping(target = "itemExtJson", source = "itemExtJson")
    @Mapping(target = "locinJobId", source = "locinJobId")
    LocinJobActItem toAct(LocinJobTaskItem task);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "skuId", source = "skuId")
    @Mapping(target = "shipperId", source = "shipperId")
    @Mapping(target = "batchNo", source = "batchNo")
    @Mapping(target = "pieceUnit", source = "pieceUnit")
    @Mapping(target = "qtyUnit", source = "qtyUnit")
    @Mapping(target = "productionDate", source = "productionDate")
    @Mapping(target = "expiryDate", source = "expiryDate")
    @Mapping(target = "countryCode", source = "countryCode")
    @Mapping(target = "packId", source = "packId")
    @Mapping(target = "sysOrgCode", source = "sysOrgCode")
    @Mapping(target = "entrusterId", source = "entrusterId")
    @Mapping(target = "supplierId", source = "supplierId")
    @Mapping(target = "weightUnit", source = "weightUnit")
    @Mapping(target = "volumeUnit", source = "volumeUnit")
    @Mapping(target = "packSnapshot", source = "packSnapshot")
    @Mapping(target = "price", source = "price")
    @Mapping(target = "currencyCode", source = "currencyCode")
    @Mapping(target = "itemExtJson", source = "itemExtJson")
    @Mapping(target = "locinJobActItemId", source = "locinJobActItemId")
    @Mapping(target = "receiveTime", source = "receiveTime")
    @Mapping(target = "areaUnit", source = "areaUnit")
    StockOrigin toOrigin(LocinJobActItem act);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "skuName", source = "skuName")
    @Mapping(target = "skuCode", source = "skuCode")
    @Mapping(target = "customerSkuCode", source = "customerSkuCode")
    @Mapping(target = "skuSpec", source = "skuSpec")
    @Mapping(target = "skuModel", source = "skuModel")
    @Mapping(target = "barcode", source = "barcode")
    @Mapping(target = "customsRecordNo", source = "customsRecordNo")
    @Mapping(target = "hsCode", source = "hsCode")
    @Mapping(target = "skuExtJson", source = "skuExtJson")
    void fillProduct(LocinJobTaskItem task, @MappingTarget StockOrigin origin);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "skuCostType", source = "skuCostType")
    @Mapping(target = "convertedArea", source = "convertedArea")
    @Mapping(target = "convertedVolume", source = "convertedVolume")
    @Mapping(target = "convertedGrossWeight", source = "convertedGrossWeight")
    @Mapping(target = "convertedNetWeight", source = "convertedNetWeight")
    @Mapping(target = "expiryDays", source = "expiryDays")
    @Mapping(target = "expiryType", source = "expiryType")
    @Mapping(target = "areaUnit", source = "areaUnit")
    void fillMeasures(Sku sku, @MappingTarget StockOrigin origin);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "stockOriginId", source = "stockOriginId")
    @Mapping(target = "sysOrgCode", source = "sysOrgCode")
    @Mapping(target = "warehouseId", source = "warehouseId")
    @Mapping(target = "entrusterId", source = "entrusterId")
    @Mapping(target = "shipperId", source = "shipperId")
    @Mapping(target = "skuId", source = "skuId")
    @Mapping(target = "pieceUnit", source = "pieceUnit")
    @Mapping(target = "qtyUnit", source = "qtyUnit")
    @Mapping(target = "weightUnit", source = "weightUnit")
    @Mapping(target = "volumeUnit", source = "volumeUnit")
    @Mapping(target = "areaUnit", source = "areaUnit")
    void fillBalance(StockOrigin origin, @MappingTarget StockItem item);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "locinJobTaskItemId", source = "locinJobTaskItemId")
    @Mapping(target = "skuId", source = "skuId")
    @Mapping(target = "shipperId", source = "shipperId")
    @Mapping(target = "batchNo", source = "batchNo")
    @Mapping(target = "palletNo", source = "palletNo")
    @Mapping(target = "pieceUnit", source = "pieceUnit")
    @Mapping(target = "qtyUnit", source = "qtyUnit")
    @Mapping(target = "locinJobActItemId", source = "locinJobActItemId")
    @Mapping(target = "wareBinCode", source = "wareBinCode")
    @Mapping(target = "receiveTime", source = "receiveTime")
    ReceiptRecord toRecord(LocinJobActItem act);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "stockEventId", source = "stockEventId")
    @Mapping(target = "stockOriginId", source = "stockOriginId")
    @Mapping(target = "qcStatus", source = "qcStatus")
    @Mapping(target = "qty", source = "deltaQty")
    @Mapping(target = "piece", source = "deltaPiece")
    @Mapping(target = "volume", source = "deltaVolume")
    @Mapping(target = "netWeight", source = "deltaNetWeight")
    @Mapping(target = "grossWeight", source = "deltaGrossWeight")
    void fillRecord(StockEventItem line, @MappingTarget ReceiptRecord record);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "wareBinId", source = "wareBinId")
    @Mapping(target = "wareBinCode", source = "wareBinCode")
    @Mapping(target = "wareBinName", source = "wareBinName")
    BinScan toBin(WareBin bin);
}
