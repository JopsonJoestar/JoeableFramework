package com.joeableframework.ecwms.pda.modules.locin

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import com.joeableframework.ecwms.pda.common.network.*
import com.joeableframework.ecwms.pda.modules.locin.putaway.PutDraft
import com.joeableframework.ecwms.pda.modules.locin.receive.ReceiptDraft
import java.math.BigDecimal
import java.util.UUID

/** 每个收货或上架页面独立保留未提交明细，旋转设备时不丢失待确认请求。 */
class InboundWork : ViewModel() {
    var job by mutableStateOf<InboundJob?>(null)
        private set
    var byPallet by mutableStateOf(false)
        private set
    var target by mutableStateOf("")
    var focus by mutableIntStateOf(0)
    val receipts = mutableStateListOf<ReceiptDraft>()
    // 同一任务可因批次或托盘不同而分行，界面的任务余量需合并这些行的正残品。
    val receiptTotals by derivedStateOf {
        receipts.groupingBy { it.task.locinJobTaskItemId }.fold(BigDecimal.ZERO) { sum, row -> sum + row.total }
    }
    val putaways = mutableStateListOf<PutDraft>()
    var matchingTasks by mutableStateOf(emptyList<ScanTask>())
    var matchingStocks by mutableStateOf(emptyList<PendingStock>())
    var records by mutableStateOf<List<RecordRow>?>(null)
    private var posting by mutableStateOf<(suspend () -> ResultBody<*>)?>(null)
    val retry get() = posting != null
    val dirty get() = receipts.isNotEmpty() || putaways.isNotEmpty() || retry

    fun selectJob(next: InboundJob?) {
        clearDraft()
        target = ""
        records = null
        job = next
    }

    fun selectMode(pallet: Boolean) {
        clearDraft()
        byPallet = pallet
    }

    fun clearDraft() {
        posting = null
        receipts.clear()
        putaways.clear()
        matchingTasks = emptyList()
        matchingStocks = emptyList()
        focus++
    }

    suspend fun scanReceipt(api: Website, code: String) {
        val id = checkNotNull(job).locinJobId
        if (byPallet) {
            require(receipts.isEmpty()) { "请先完成当前托盘的收货" }
            val group = api.scanPallet(id, code).requireData()
            require(group.isNotEmpty()) { "此托盘没有待收明细" }
            receipts.addAll(group.map { ReceiptDraft(it) })
        } else {
            val matches = api.scanSku(id, code).requireData()
            require(matches.isNotEmpty()) { "没有匹配的待收任务" }
            if (matches.size == 1) addReceipt(matches.first()) else matchingTasks = matches
        }
    }

    fun addReceipt(task: ScanTask) {
        matchingTasks = emptyList()
        val i = receipts.indexOfFirst { it.matches(task) }
        val item = if (i < 0) ReceiptDraft(task) else receipts.removeAt(i).add(task.quantity)
        receipts.add(0, item)
    }

    suspend fun scanStock(api: Website, code: String?) {
        val id = checkNotNull(job).locinJobId
        val pending = if (byPallet) api.pending(id, pallet = code) else api.pending(id, barcode = code)
        val matches = pending.requireData().filter { stock -> putaways.none { it.stock.stockItemId == stock.stockItemId } }
        require(matches.isNotEmpty()) { "未找到新的待上架库存，请检查条码和已选明细" }
        when {
            code != null && byPallet -> putaways.addAll(0, matches.map { PutDraft(it) })
            code != null && matches.size == 1 -> addStock(matches.first())
            else -> matchingStocks = matches
        }
    }

    fun addStock(stock: PendingStock) {
        matchingStocks = emptyList()
        putaways.add(0, PutDraft(stock))
    }

    /** 网络未返回明确结果时保留原始请求，包括版本、库位和执行键。重试时不重算、不重新扫码。 */
    suspend fun submit(api: Website, receive: Boolean) {
        val current = checkNotNull(job)
        val send = posting ?: prepare(api, current, receive).also { posting = it }
        val response = send()
        posting = null
        response.check()
        clearDraft()
        if (!receive) target = ""
    }

    private suspend fun prepare(api: Website, current: InboundJob, receive: Boolean): suspend () -> ResultBody<*> {
        val bins = mutableMapOf<String, String>()
        suspend fun resolve(code: String): String {
            require(code.isNotBlank()) { "请扫描实际库位" }
            return bins.getOrPut(code) { api.scanBin(current.warehouseId, code).requireData().wareBinId }
        }

        val key = UUID.randomUUID().toString()
        if (receive) {
            val lines = receipts.flatMap { it.lines() }
            require(lines.isNotEmpty()) { "请扫描待收商品" }
            val request = Receipt(current.locinJobId, current.version, key, resolve(target), lines)
            return { api.receive(request) }
        }
        val lines = putaways.map { it.line(resolve(it.bin.ifBlank { target })) }
        require(lines.isNotEmpty()) { "请扫描待上架库存" }
        val request = Putaway(current.locinJobId, current.version, key, lines)
        return { api.putaway(request) }
    }

    suspend fun reload(api: Website) {
        val current = checkNotNull(job)
        job = null
        job = api.scanJob(current.warehouseId, current.locinJobNo).requireData()
    }
}
