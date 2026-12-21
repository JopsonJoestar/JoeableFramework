package com.joeableframework.ecwms.pda.modules.locner

import com.joeableframework.ecwms.pda.common.network.ResultBody
import com.joeableframework.ecwms.pda.modules.query.*
import retrofit2.http.*
import java.math.BigDecimal

class Move(
    val warehouseId: String, val locnerMoveId: String, val locnerMoveNo: String, val version: Long,
    val locnerMoveStatus: Int, val remark: String?, val items: List<MoveItem>?
)

class MoveItem(
    val locnerMoveItemId: String, val stockItemId: String, val skuName: String, val skuCode: String,
    val shipperName: String?, val batchNo: String?, val qcStatus: String?, val sourceWareBinCode: String,
    val sourcePalletNo: String?, val targetWareBinId: String, val targetWareBinCode: String,
    val targetPalletNo: String?, val planQty: BigDecimal, val moveQty: BigDecimal?, val cancelQty: BigDecimal?,
    val qtyUnit: String?
) {
    val remaining get() = planQty - (moveQty ?: BigDecimal.ZERO) - (cancelQty ?: BigDecimal.ZERO)
}

class Frozen(
    val locnerFrozenId: String, val locnerFrozenNo: String, val locnerFrozenType: String,
    val locnerFrozenStatus: Int, val remark: String?, val items: List<FrozenItem>?
)

class FrozenItem(
    val skuCode: String, val skuName: String, val shipperName: String?, val batchNo: String?,
    val qcStatus: String?, val wareBinCode: String, val palletNo: String?, val frozenQty: BigDecimal,
    val unfrozenQty: BigDecimal?, val qtyUnit: String?
)

class ExecuteLine(val locnerMoveItemId: String, val moveQty: BigDecimal, val targetWareBinId: String)
class Execute(
    val warehouseId: String, val locnerMoveId: String, val version: Long, val eventKey: String,
    val items: List<ExecuteLine>
)

class MoveLine(
    val stockItemId: String, val version: Long, val planQty: BigDecimal, val targetWareBinId: String,
    val targetPalletNo: String?
)
class Immediate(
    val warehouseId: String, val eventKey: String, val remark: String?, val items: List<MoveLine>,
    val locnerMoveType: String = "MANUAL"
)

class FreezeLine(val stockItemId: String, val version: Long, val frozenQty: BigDecimal)
class Freeze(
    val warehouseId: String, val eventKey: String, val locnerFrozenType: String, val remark: String?,
    val items: List<FreezeLine>
)

interface OperationApi {
    @GET("pda/common/stock")
    suspend fun stored(
        @Query("warehouseId") id: String, @Query("keyword") keyword: String?,
        @Query("page") page: Int, @Query("pageSize") size: Int,
        @Query("exact") exact: Boolean = true, @Query("stockStage") stage: String = "STORED",
        @Query("palletNo") palletNo: String? = null, @Query("wareBinId") binId: String? = null
    ): ResultBody<ResultPage<Stock>>

    @GET("pda/common/bin")
    suspend fun targets(
        @Query("warehouseId") id: String, @Query("keyword") keyword: String,
        @Query("exact") exact: Boolean = true, @Query("page") page: Int = 1, @Query("pageSize") size: Int = 10
    ): ResultBody<ResultPage<Position>>

    @GET("pda/move/page")
    suspend fun plans(
        @Query("warehouseId") id: String, @Query("keyword") keyword: String?,
        @Query("page") page: Int, @Query("pageSize") size: Int, @Query("pending") pending: Boolean = true
    ): ResultBody<ResultPage<Move>>

    @GET("pda/move/get-by-id")
    suspend fun move(@Query("warehouseId") id: String, @Query("locnerMoveId") moveId: String): ResultBody<Move>

    @POST("pda/move/execute")
    suspend fun execute(@Body request: Execute): ResultBody<String>

    @POST("pda/move/instant")
    suspend fun instant(@Body request: Immediate): ResultBody<String>

    @GET("pda/frozen/page")
    suspend fun frozenRecords(
        @Query("warehouseId") id: String, @Query("keyword") keyword: String?,
        @Query("page") page: Int, @Query("pageSize") size: Int
    ): ResultBody<ResultPage<Frozen>>

    @GET("pda/frozen/get-by-id")
    suspend fun frozen(@Query("warehouseId") id: String, @Query("locnerFrozenId") frozenId: String): ResultBody<Frozen>

    @POST("pda/frozen/freeze")
    suspend fun freeze(@Body request: Freeze): ResultBody<String>
}
