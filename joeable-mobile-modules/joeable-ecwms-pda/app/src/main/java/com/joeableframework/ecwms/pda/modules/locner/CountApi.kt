package com.joeableframework.ecwms.pda.modules.locner

import com.joeableframework.ecwms.pda.common.network.ResultBody
import retrofit2.http.*
import java.math.BigDecimal

class Count(
    val locnerCountId: String, val locnerCountNo: String, val version: Long, val warehouseId: String,
    val locnerCountType: String, val locnerCountMethod: String, val locnerCountStatus: Int,
    val freezeScope: Boolean, val claimed: Boolean, val occupied: Boolean, val remark: String?,
    val supplierId: String?, val groups: List<CountGroup>?
) {
    val blind get() = locnerCountMethod == "BLIND"
    val pending get() = groups.orEmpty().count { it.groupQty == null }
}

class CountGroup(
    val countGroupId: String, val wareBinId: String, val wareBinCode: String, val skuId: String?,
    val skuCode: String?, val skuName: String?, val shipperName: String?, val entrusterName: String?,
    val packName: String?, val palletNo: String?, val batchNo: String?, val productionDate: String?,
    val expiryDate: String?, val qcStatus: String?, val qtyUnit: String?, val stockQty: BigDecimal?,
    val groupQty: BigDecimal?, val roundNo: Int, val scanQty: BigDecimal?
)

class CountOption(
    val skuId: String, val skuCode: String, val skuName: String, val packId: String,
    val packName: String?, val shipperId: String, val shipperName: String, val qtyUnit: String?
)

class Claim(val locnerCountId: String, val version: Long)
class Reading(
    val countGroupId: String?, val qty: BigDecimal, val wareBinId: String? = null,
    val skuId: String? = null, val packId: String? = null, val shipperId: String? = null,
    val supplierId: String? = null, val batchNo: String? = null, val palletNo: String? = null,
    val qcStatus: String? = null, val productionDate: String? = null, val expiryDate: String? = null
)
class CountRequest(val locnerCountId: String, val version: Long, val requestKey: String, val items: List<Reading>)

interface CountApi {
    @GET("pda/count/tasks")
    suspend fun counts(@Query("warehouseId") warehouseId: String): ResultBody<List<Count>>

    @POST("pda/count/claim")
    suspend fun claim(@Body action: Claim): ResultBody<Count>

    @GET("pda/count/detail")
    suspend fun countDetail(
        @Query("locnerCountId") id: String, @Query("barcode") barcode: String? = null
    ): ResultBody<Count>

    @GET("pda/count/options")
    suspend fun gainOptions(
        @Query("locnerCountId") id: String, @Query("barcode") barcode: String
    ): ResultBody<List<CountOption>>

    @POST("pda/count/record")
    suspend fun recordCount(@Body request: CountRequest): ResultBody<Count>
}
