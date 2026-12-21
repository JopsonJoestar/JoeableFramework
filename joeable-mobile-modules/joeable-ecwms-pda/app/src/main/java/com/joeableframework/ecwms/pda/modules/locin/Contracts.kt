package com.joeableframework.ecwms.pda.modules.locin

import java.math.BigDecimal

class InboundJob(
    val locinJobId: String,
    val locinJobNo: String,
    val warehouseId: String,
    val entrusterName: String,
    val locinStatus: Int,
    val version: Long,
    val taskQty: BigDecimal?,
    val actQty: BigDecimal?,
    val putQty: BigDecimal?,
    val qtyUnit: String?
)

class JobPage(val items: List<InboundJob>, val total: Long)

class Bin(val wareBinId: String, val wareBinCode: String, val wareBinName: String?)

data class ScanTask(
    val locinJobTaskItemId: String,
    val skuId: String,
    val skuName: String,
    val skuCode: String,
    val shipperName: String?,
    val taskQty: BigDecimal,
    val quantity: BigDecimal,
    val decimalPlaces: Int?,
    val taskPiece: BigDecimal? = null,
    val pieceQuantity: BigDecimal? = null,
    val actQty: BigDecimal? = null,
    val actPiece: BigDecimal? = null,
    val batchNo: String? = null,
    val palletNo: String? = null,
    val productionDate: String? = null,
    val expiryDate: String? = null,
    val countryCode: String? = null,
    val pieceUnit: String? = null,
    val qtyUnit: String? = null,
    val taskVolume: BigDecimal? = null,
    val taskGrossWeight: BigDecimal? = null,
    val taskNetWeight: BigDecimal? = null
)

class PendingStock(
    val stockItemId: String, val stockOriginId: String, val skuName: String, val skuCode: String,
    val shipperName: String?, val batchNo: String?, val palletNo: String?, val qcStatus: String,
    val receiveTime: String?, val qty: BigDecimal, val piece: BigDecimal?, val decimalPlaces: Int?,
    val wareBinCode: String?, val planWareBinCode: String?, val qtyUnit: String?, val pieceUnit: String?,
    val originalPalletNo: String?, val planQty: BigDecimal?
)

class RecordRow(
    val skuName: String?, val skuCode: String?, val shipperName: String?, val stockOriginId: String?,
    val qcStatus: String?, val qty: BigDecimal, val piece: BigDecimal?, val wareBinCode: String?,
    val batchNo: String?, val palletNo: String?, val receiveTime: String?, val putTime: String?,
    val cancelled: Boolean, val warning: String?, val locinJobTaskItemId: String?,
    val qtyUnit: String?, val pieceUnit: String?
)

class Receipt(
    val locinJobId: String, val version: Long, val eventKey: String,
    val wareBinId: String, val items: List<ReceiptLine>
)

class ReceiptLine(
    val locinJobTaskItemId: String,
    val qcStatus: String,
    val qty: BigDecimal,
    val piece: BigDecimal?,
    val batchNo: String?,
    val palletNo: String?,
    val productionDate: String?,
    val expiryDate: String?,
    val countryCode: String?,
    val grossWeight: BigDecimal?,
    val netWeight: BigDecimal?,
    val volume: BigDecimal?,
    val area: BigDecimal?
)

class Putaway(val locinJobId: String, val version: Long, val eventKey: String, val items: List<PutLine>)

class PutLine(val stockItemId: String, val wareBinId: String, val qty: BigDecimal, val palletNo: String?)

class ForceComplete(val locinJobId: String, val version: Long, val locinJobTaskItemId: String?)
