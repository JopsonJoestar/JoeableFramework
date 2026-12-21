package com.joeableframework.ecwms.pda.modules.locner

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import com.joeableframework.ecwms.pda.common.network.ResultBody
import com.joeableframework.ecwms.pda.modules.locin.amount
import com.joeableframework.ecwms.pda.modules.locin.display
import com.joeableframework.ecwms.pda.modules.query.*
import java.math.BigDecimal
import java.util.UUID

enum class Mode(val title: String) { PLAN("计划移仓"), INSTANT("即时移仓"), FREEZE("现场冻结"), HISTORY("冻结记录") }

val reasons = mapOf(
    "DAMAGE" to "破损", "MANUAL" to "人工", "INSPECTION" to "质检", "CUSTOMS" to "海关监管",
    "EXPIRY" to "临期或过期", "DISPUTE" to "争议", "OTHER" to "其他"
)

/** 未收到明确答复时原样重发同一个请求，避免按新的库存版本再次过账。 */
class Submission<T> {
    private var request by mutableStateOf<(suspend () -> ResultBody<T>)?>(null)
    val pending get() = request != null

    suspend fun send(prepare: (String) -> (suspend () -> ResultBody<T>)): T {
        val action = request ?: prepare(UUID.randomUUID().toString()).also { request = it }
        val result = action()
        request = null
        return result.requireData()
    }
}

data class Selection(val stock: Stock, val qty: String = stock.free.display(), val pallet: String = stock.palletNo.orEmpty()) {
    fun quantity(): BigDecimal {
        val amount = qty.amount("本次数量")
        require(amount.signum() > 0 && amount <= stock.free) { "${stock.skuCode} 数量应大于零且不超过 ${stock.free.display()}" }
        return amount
    }
}

class OperationWork : ViewModel() {
    var mode by mutableStateOf<Mode?>(null)
    var plan by mutableStateOf<Move?>(null)
    var frozen by mutableStateOf<Frozen?>(null)
    val quantities = mutableStateMapOf<String, String>()
    val selected = mutableStateListOf<Selection>()
    var source by mutableStateOf<ResultPage<Stock>?>(null)
    var code by mutableStateOf<String?>(null)
    var page by mutableIntStateOf(1)
    var editing by mutableStateOf(false)
    var target by mutableStateOf<Position?>(null)
    var options by mutableStateOf(emptyList<Position>())
    var reason by mutableStateOf("DAMAGE")
    var remark by mutableStateOf("")
    val submission = Submission<String>()
    val dirty get() = selected.isNotEmpty() || quantities.isNotEmpty() || submission.pending

    fun reset(next: Mode?) {
        mode = next
        plan = null
        frozen = null
        quantities.clear()
        selected.clear()
        source = null
        code = null
        page = 1
        editing = false
        target = null
        options = emptyList()
        remark = ""
        reason = "DAMAGE"
    }

    suspend fun scanTarget(api: OperationApi, warehouse: String, input: String) {
        target = null
        val positions = api.targets(warehouse, input).requireData().items.filter { it.enabled }
        require(positions.isNotEmpty()) { "未找到启用的目标库位" }
        if (positions.size == 1) choose(positions.single()) else options = positions
    }

    fun choose(bin: Position) {
        val planned = plan?.items.orEmpty().filter { it.locnerMoveItemId in quantities }
        require(planned.all { it.targetWareBinId == bin.wareBinId }) { "实际库位与计划不符，请按相同目标库位分批执行" }
        target = bin
        options = emptyList()
    }

    suspend fun inventory(api: OperationApi, warehouse: String, keyword: String?, number: Int) {
        source = null
        val result = api.stored(warehouse, keyword, number, 10).requireData()
        source = result
        code = keyword
        page = number
    }

    fun add(row: Stock) {
        require(row.stockStage == "STORED" && row.free.signum() > 0) { "此行没有可操作的已上架库存" }
        if (selected.none { it.stock.stockItemId == row.stockItemId }) selected.add(Selection(row))
    }

    /** 按实物托盘或库位跨页取齐所有来源，数量或版本有冲突时不改变当前勾选。 */
    suspend fun selectWhole(api: OperationApi, warehouse: String, pallet: String? = null, bin: String? = null) {
        require((pallet != null) != (bin != null)) { "请选择一个实物托盘或库位" }
        val rows = mutableListOf<Stock>()
        var next = 1
        var total = 0L
        do {
            val data = api.stored(warehouse, null, next++, 100, palletNo = pallet, binId = bin).requireData()
            require(data.total in 1..1000 && data.items.isNotEmpty()) { "整组选取须有 1 至 1000 条实物库存" }
            if (rows.isEmpty()) total = data.total
            require(total == data.total && rows.size + data.items.size <= total) { "库存明细已变化，请重新查询" }
            rows.addAll(data.items)
        } while (rows.size < total)
        val byId = rows.associateBy { it.stockItemId }
        require(byId.size == rows.size && rows.all {
            it.stockStage == "STORED" && it.free.signum() > 0 && it.free.compareTo(it.stockQty) == 0 &&
                (pallet == null || it.palletNo == pallet) && (bin == null || it.wareBinId == bin)
        }) { "整组含占用、冻结或已变更的库存，请逐条核对" }
        val existing = selected.associateBy { it.stock.stockItemId }
        val extra = rows.filter { it.stockItemId !in existing }
        require(extra.size + selected.size <= 1000) { "一次最多处理 1000 条" }
        require(selected.all { entry ->
            val current = byId[entry.stock.stockItemId]
            current == null || current.version == entry.stock.version && entry.quantity().compareTo(current.stockQty) == 0
        }) { "已选的库存有变化或仅选部分数量，请先核对" }
        selected.addAll(extra.map { Selection(it) })
    }

    suspend fun submit(api: OperationApi, warehouse: String, action: Mode): String {
        val no = submission.send { key ->
            require(dirty) { "请选择库存或计划明细" }
            require(quantities.size <= 1000 && selected.size <= 1000) { "一次最多处理 1000 条" }
            val text = remark.ifBlank { null }
            when (action) {
                Mode.PLAN -> {
                    val work = checkNotNull(plan)
                    require(work.warehouseId == warehouse) { "移仓单与当前仓库不符" }
                    val bin = requireNotNull(target) { "请扫描目标库位" }
                    val items = work.items.orEmpty().mapNotNull { line ->
                        val qty = quantities[line.locnerMoveItemId]?.amount("移仓数量") ?: return@mapNotNull null
                        require(line.targetWareBinId == bin.wareBinId) { "请按计划目标库位分批执行" }
                        require(qty.signum() > 0 && qty <= line.remaining) { "${line.skuCode} 数量应大于零且不超过待移数量" }
                        ExecuteLine(line.locnerMoveItemId, qty, bin.wareBinId)
                    }
                    require(items.isNotEmpty() && items.size == quantities.size) { "所选计划已失效，请重新加载" }
                    val request = Execute(warehouse, work.locnerMoveId, work.version, key, items)
                    suspend { api.execute(request) }
                }
                Mode.INSTANT -> {
                    val bin = requireNotNull(target) { "请扫描目标库位" }
                    val items = selected.map {
                        MoveLine(it.stock.stockItemId, it.stock.version, it.quantity(), bin.wareBinId, it.pallet.ifBlank { null })
                    }
                    val request = Immediate(warehouse, key, text, items)
                    suspend { api.instant(request) }
                }
                Mode.FREEZE -> {
                    require(reason in reasons) { "请选择冻结类型" }
                    require(!text.isNullOrBlank()) { "请填写冻结原因说明" }
                    val items = selected.map { FreezeLine(it.stock.stockItemId, it.stock.version, it.quantity()) }
                    val request = Freeze(warehouse, key, reason, text, items)
                    suspend { api.freeze(request) }
                }
                Mode.HISTORY -> throw IllegalArgumentException("此处仅允许查看冻结记录")
            }
        }
        reset(action)
        return no
    }
}
