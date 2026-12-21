package com.joeableframework.ecwms.pda.modules.query

import com.joeableframework.ecwms.pda.common.network.ResultBody
import retrofit2.http.GET
import retrofit2.http.Query
import java.math.BigDecimal

enum class Lookup(val title: String, val permission: String) {
    STOCK("库存查询", "Stock"),
    SKU("商品查询", "Sku"),
    BIN("库位查询", "Bin"),
    PALLET("托盘查询", "Pallet")
}

class ResultPage<out T>(val items: List<T>, val total: Long)
class Hit(val kind: String, val id: String?, val code: String, val name: String?, val entrusterName: String?)

sealed interface QueryItem

data class Stock(
    val stockItemId: String, val version: Long, val skuCode: String, val skuName: String,
    val stockQty: BigDecimal, val usedQty: BigDecimal, val frozenQty: BigDecimal,
    val stockOriginId: String?, val stockStage: String, val wareBinCode: String?,
    val entrusterName: String?, val shipperName: String?, val qcStatus: String?, val batchNo: String?,
    val palletNo: String?, val qtyUnit: String?, val qtyUnitName: String?, val stockPiece: BigDecimal?,
    val pieceUnitName: String?, val availableQty: BigDecimal?, val packName: String?, val expiryDate: String?,
    val receiveTime: String?, val locinJobNo: String?, val locnerCountNo: String?,
    val moveUsedQty: BigDecimal?, val locoutUsedQty: BigDecimal?, val wareBinId: String?
) : QueryItem {
    val free get() = stockQty - usedQty - frozenQty
}

class Product(
    val skuId: String, val skuCode: String, val skuName: String, val customerSkuCode: String?,
    val skuModel: String?, val skuSpec: String?, val qtyUnit: String?, val entrusterName: String?,
    val packs: List<Pack>?
) : QueryItem

class Pack(
    val packName: String?, val packLevel: String?, val barcode: String?,
    val ratio: BigDecimal?, val unit: String?
)

class Position(
    val wareBinId: String, val wareBinCode: String, val wareBinName: String?, val wareZoneName: String?,
    val wareZoneMode: String?, val wareZoneType: String?, val barcode: String?,
    val enabled: Boolean, val limits: List<Capacity>?
) : QueryItem

class Capacity(
    val dimension: String, val unit: String?, val maximum: BigDecimal?, val actual: BigDecimal?,
    val planned: BigDecimal?, val remaining: BigDecimal?
)

interface QueryApi {
    @GET("pda/query/scan")
    suspend fun identify(@Query("warehouseId") id: String, @Query("keyword") code: String): ResultBody<List<Hit>>

    @GET("pda/query/stock")
    suspend fun stocks(
        @Query("warehouseId") id: String, @Query("page") page: Int, @Query("pageSize") size: Int,
        @Query("keyword") keyword: String?, @Query("skuId") skuId: String?,
        @Query("wareBinId") binId: String?, @Query("palletNo") palletNo: String?
    ): ResultBody<ResultPage<Stock>>

    @GET("pda/query/pallet")
    suspend fun pallets(
        @Query("warehouseId") id: String, @Query("page") page: Int, @Query("pageSize") size: Int,
        @Query("keyword") keyword: String?, @Query("palletNo") palletNo: String?
    ): ResultBody<ResultPage<Stock>>

    @GET("pda/query/sku")
    suspend fun products(
        @Query("warehouseId") id: String, @Query("page") page: Int, @Query("pageSize") size: Int,
        @Query("keyword") keyword: String?, @Query("skuId") skuId: String?
    ): ResultBody<ResultPage<Product>>

    @GET("pda/query/bin")
    suspend fun positions(
        @Query("warehouseId") id: String, @Query("page") page: Int, @Query("pageSize") size: Int,
        @Query("keyword") keyword: String?, @Query("wareBinId") binId: String?
    ): ResultBody<ResultPage<Position>>
}
