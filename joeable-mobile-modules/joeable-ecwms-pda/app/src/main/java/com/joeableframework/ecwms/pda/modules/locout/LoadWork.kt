package com.joeableframework.ecwms.pda.modules.locout

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import com.joeableframework.ecwms.pda.modules.locin.amount
import com.joeableframework.ecwms.pda.modules.locin.display
import com.joeableframework.ecwms.pda.modules.locin.proportion
import com.joeableframework.ecwms.pda.modules.locner.Submission
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class LoadWork : ViewModel() {
    var byReview by mutableStateOf(false)
    val documents = mutableStateListOf<Outbound>()
    val selected = mutableStateMapOf<String, String>()
    var vehicle by mutableStateOf<Vehicle?>(null)
        private set
    var plate by mutableStateOf("")
    var preview by mutableStateOf(false)
    var current by mutableStateOf<Outbound?>(null)
    val submission = Submission<String>()
    val dirty get() = documents.isNotEmpty() || submission.pending

    suspend fun open(api: OutboundApi, warehouse: String, number: String) {
        val result = api.scanLoad(warehouse, number).requireData()
        require(documents.none { it.id == result.id }) { "作业已选，请勿重复扫描" }
        current = result
        if (result.unfinished.isNotEmpty()) documents.add(0, result)
    }

    fun remove(doc: Outbound) {
        doc.items.forEach { selected.remove(it.id) }
        if (doc == current) current = null
        documents.remove(doc)
    }

    fun toggle(row: OutboundLine) {
        if (row.id in selected) selected.remove(row.id)
        else selected[row.id] = row.pieces.display()
    }

    suspend fun verify(api: OutboundApi) {
        vehicle = null
        require(plate.isNotBlank()) { "请登记车牌号" }
        val requested = plate
        val result = api.vehicle(requested).requireData()
        require(plate == requested && result.vehicleNo == requested) { "车牌已变更，请重新核对车辆" }
        vehicle = result
    }

    private fun pieces(row: OutboundLine): BigDecimal {
        val value = requireNotNull(selected[row.id]).amount("实装件数")
        require(value.signum() > 0 && value <= row.pieces) { "${row.skuCode} 件数须大于零且不超过 ${row.pieces.display()}" }
        return value
    }

    fun quantities(): Map<String?, BigDecimal> {
        val totals = mutableMapOf<String?, BigDecimal>()
        for (doc in documents) {
            for (item in doc.unfinished) {
                if (byReview && item.id !in selected) continue
                val qty = if (byReview) item.remaining.proportion(pieces(item), item.pieces) else item.remaining
                require(qty.signum() > 0) { "折算后数量为零，请核对件数" }
                totals[item.qtyUnit] = (totals[item.qtyUnit] ?: BigDecimal.ZERO) + qty
            }
        }
        require(totals.isNotEmpty()) { "请选择需装车的作业或复核明细" }
        return totals
    }

    fun reset() {
        documents.clear()
        selected.clear()
        preview = false
        vehicle = null
        plate = ""
        current = null
    }

    suspend fun submit(api: OutboundApi, warehouse: String): String {
        val id = submission.send { key ->
            require(vehicle != null && plate == vehicle?.vehicleNo) { "请先核对车辆" }
            quantities()
            val items = if (byReview) {
                documents.flatMap { doc -> doc.unfinished.filter { it.id in selected }.map {
                    ExecutionLine(it.id, it.version, pieces(it))
                } }
            } else documents.map { ExecutionLine(it.id, it.version) }
            val clock = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT)
            clock.timeZone = TimeZone.getTimeZone(documents.first().timeZone)
            val body = LoadRequest(warehouse, key, plate, clock.format(Date()), if (byReview) "REVIEW" else "JOB", items)
            suspend { api.confirmLoad(body) }
        }
        reset()
        return id
    }
}
