package com.joeableframework.ecwms.pda.modules.locout

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import com.joeableframework.ecwms.pda.modules.locin.amount
import com.joeableframework.ecwms.pda.modules.locin.display
import com.joeableframework.ecwms.pda.modules.locner.Submission
import java.math.BigDecimal

data class ReviewEntry(val item: OutboundLine, val barcode: String, val qty: String) {
    fun quantity(): BigDecimal {
        val value = qty.amount("复核数量")
        require(value.signum() > 0 && value <= item.remaining) { "${item.skuCode} 数量须大于零且不超过 ${item.remaining.display()}" }
        return value
    }
}

class ReviewWork : ViewModel() {
    var document by mutableStateOf<Outbound?>(null)
        private set
    val entries = mutableStateListOf<ReviewEntry>()
    var completed by mutableIntStateOf(0)
        private set
    var matches by mutableStateOf(emptyList<OutboundLine>())
    private var barcode = ""
    val submission = Submission<Boolean>()

    suspend fun open(api: OutboundApi, warehouse: String, number: String) {
        require(entries.isEmpty()) { "请先处理当前待复核明细" }
        document = null
        document = api.scanReview(warehouse, number).requireData()
    }

    fun reset() {
        document = null
        entries.clear()
        completed = 0
        matches = emptyList()
    }

    fun scan(input: String) {
        require(completed == 0) { "请先提交剩余明细或重新扫描作业单" }
        val candidates = checkNotNull(document).unfinished.filter { row ->
            val value = row.ratio(input) ?: return@filter false
            val current = entries.firstOrNull { it.item.id == row.id }
            value.signum() > 0 && (current == null || current.quantity() + value <= row.remaining)
        }
        require(candidates.isNotEmpty()) { "商品或包装不匹配，或本次扫描超出待复核量" }
        barcode = input
        if (candidates.size == 1) add(candidates.single()) else matches = candidates
    }

    fun add(row: OutboundLine) {
        matches = emptyList()
        val value = requireNotNull(row.ratio(barcode))
        val existing = entries.firstOrNull { it.item.id == row.id }
        // 拆包或大宗余量不足一个扫码单位时，必须实录数量，不能将一整包直接折成余量。
        if (existing == null && value > row.remaining) {
            entries.add(0, ReviewEntry(row, barcode, ""))
            return
        }
        val next = (existing?.quantity() ?: BigDecimal.ZERO) + value
        require(next <= row.remaining) { "累计扫描超出剩余量" }
        if (existing != null) entries.remove(existing)
        entries.add(0, ReviewEntry(row, barcode, next.display()))
    }

    /** 按来源逐笔提交。遇到失败时仅保留未完成行及尚未收到明确响应的原请求。 */
    suspend fun submit(api: OutboundApi, warehouse: String) {
        val job = checkNotNull(document)
        entries.forEach { it.quantity() }
        while (entries.isNotEmpty()) {
            val entry = entries.first()
            submission.send { key ->
                val body = ReviewRequest(warehouse, key, job.id, entry.item.id, entry.item.version,
                    entry.barcode, entry.quantity())
                suspend { api.confirmReview(body) }
            }
            entries.removeAt(0)
            completed++
        }
        reset()
    }
}
