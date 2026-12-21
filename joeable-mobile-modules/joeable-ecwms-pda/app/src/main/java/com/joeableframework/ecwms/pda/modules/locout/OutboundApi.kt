package com.joeableframework.ecwms.pda.modules.locout

import com.joeableframework.ecwms.pda.common.network.ResultBody
import retrofit2.http.*
import java.math.BigDecimal

class Outbound(
    val id: String, val number: String, val version: Long, val timeZone: String, val entrusterName: String?,
    val expressCode: String?, val expressNo: String?, val expressSortingCode: String?,
    val items: List<OutboundLine>, val records: List<OutboundRecord>
) {
    val unfinished get() = items.filter { it.remaining.signum() > 0 }
}

class OutboundRecord(
    val jobNo: String, val skuCode: String, val detail: String, val qty: BigDecimal, val qtyUnit: String?,
    val time: String?, val mine: Boolean
)

class PackageCode(val barcode: String, val ratio: BigDecimal)

class OutboundLine(
    val id: String, val version: Long, val groupNo: Int?, val jobNo: String,
    val skuCode: String, val skuName: String, val shipperName: String?,
    val batchNo: String?, val productionDate: String?, val expiryDate: String?,
    val binCode: String, val binBarcode: String?, val palletNo: String?,
    val qtyUnit: String?, val pieceUnit: String?, val qty: BigDecimal, val piece: BigDecimal?,
    val doneQty: BigDecimal, val donePiece: BigDecimal, val exceptionReason: String?, val packs: List<PackageCode>
) {
    val remaining get() = qty - doneQty
    val pieces get() = (piece ?: BigDecimal.ZERO) - donePiece
    fun ratio(code: String): BigDecimal? =
        packs.firstOrNull { it.barcode == code }?.ratio ?: BigDecimal.ONE.takeIf { skuCode == code }
}

class Vehicle(val vehicleNo: String, val driverName: String?)
class ExecutionLine(val id: String, val version: Long, val piece: BigDecimal? = null)
class PickRequest(
    val warehouseId: String, val eventKey: String, val locoutJobId: String?, val locoutJobWaveId: String?,
    val sourceBin: String, val barcode: String, val targetBin: String, val targetPalletNo: String?,
    val qty: BigDecimal, val items: List<ExecutionLine>
)
class ExceptionRequest(
    val warehouseId: String, val locoutJobPickItemId: String, val version: Long, val reason: String
)
class ReviewRequest(
    val warehouseId: String, val eventKey: String, val locoutJobId: String, val locoutJobPickItemId: String,
    val version: Long, val barcode: String, val qty: BigDecimal
)
class LoadRequest(
    val warehouseId: String, val eventKey: String, val vehicleNo: String, val loadTime: String,
    val selectionMode: String, val items: List<ExecutionLine>
)

interface OutboundApi {
    @GET("pda/pick/scan")
    suspend fun scanPick(
        @Query("warehouseId") warehouse: String, @Query("number") number: String, @Query("wave") wave: Boolean
    ): ResultBody<Outbound>

    @POST("pda/pick/confirm")
    suspend fun confirmPick(@Body body: PickRequest): ResultBody<Boolean>

    @POST("pda/pick/exception")
    suspend fun reportPick(@Body body: ExceptionRequest): ResultBody<Boolean>

    @GET("pda/review/scan")
    suspend fun scanReview(
        @Query("warehouseId") warehouse: String, @Query("number") number: String
    ): ResultBody<Outbound>

    @POST("pda/review/confirm")
    suspend fun confirmReview(@Body body: ReviewRequest): ResultBody<Boolean>

    @GET("pda/load/scan")
    suspend fun scanLoad(
        @Query("warehouseId") warehouse: String, @Query("number") number: String
    ): ResultBody<Outbound>

    @GET("pda/load/vehicle")
    suspend fun vehicle(@Query("vehicleNo") number: String): ResultBody<Vehicle>

    @POST("pda/load/confirm")
    suspend fun confirmLoad(@Body body: LoadRequest): ResultBody<String>
}
