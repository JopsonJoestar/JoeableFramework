package com.joeableframework.ecwms.pda.modules.locner

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import com.joeableframework.ecwms.pda.modules.locin.amount
import com.joeableframework.ecwms.pda.modules.locin.display
import java.math.BigDecimal

data class Extra(
    val option: CountOption, val position: CountGroup?, val quantity: String = "",
    val quality: String = "NORMAL", val batch: String = "", val pallet: String = "",
    val produced: String = "", val expiry: String = ""
) {
    fun asReading(supplierId: String?): Reading {
        val amount = quantity.amount("补录数量")
        require(amount.signum() > 0) { "补录数量需大于零" }
        val bin = requireNotNull(position) { "请选择盘点范围内的库位" }
        return Reading(null, amount, bin.wareBinId, option.skuId, option.packId, option.shipperId,
            supplierId, batch.ifBlank { null }, pallet.ifBlank { null }, quality, produced.ifBlank { null },
            expiry.ifBlank { null })
    }
}

class CountWork : ViewModel() {
    var current by mutableStateOf<Count?>(null)
        private set
    var page by mutableIntStateOf(1)
    var scanned by mutableStateOf<Set<String>?>(null)
    var pendingOnly by mutableStateOf(true)
    val edits = mutableStateMapOf<String, String>()
    var choices by mutableStateOf(emptyList<CountGroup>())
    var extra by mutableStateOf<Extra?>(null)
    var options by mutableStateOf(emptyList<CountOption>())
    var adding by mutableStateOf(false)
    val submission = Submission<Count>()
    val dirty get() = edits.isNotEmpty() || extra != null || submission.pending

    fun open(value: Count?) {
        current = value
        edits.clear()
        choices = emptyList()
        scanned = null
        pendingOnly = value != null && value.pending > 0
        page = 1
        extra = null
        adding = false
        options = emptyList()
    }

    suspend fun scan(api: CountApi, code: String) {
        val task = checkNotNull(current)
        val detail = api.countDetail(task.locnerCountId, code).requireData()
        require(detail.version == task.version) { "盘点单有变化，请刷新任务后重新核对" }
        val matches = detail.groups.orEmpty()
        require(matches.isNotEmpty()) { "当前盘点范围无匹配资料，可按权限补录商品" }
        val packRows = matches.filter { it.scanQty != null && it.groupQty == null }
        when {
            packRows.size > 1 -> choices = packRows
            packRows.size == 1 -> accumulate(packRows.single())
            else -> {
                scanned = matches.map { it.countGroupId }.toSet()
                pendingOnly = matches.any { it.groupQty == null }
                page = 1
            }
        }
    }

    fun accumulate(group: CountGroup) {
        val id = group.countGroupId
        val prior = edits[id]?.takeIf { it.isNotBlank() }?.amount("实盘数量") ?: BigDecimal.ZERO
        val delta = requireNotNull(group.scanQty)
        require(delta.signum() > 0) { "商品包装倍率无效" }
        edits[id] = (prior + delta).display()
        choices = emptyList()
        scanned = setOf(id)
        pendingOnly = true
        page = 1
    }

    suspend fun scanExtra(api: CountApi, barcode: String) {
        val task = checkNotNull(current)
        val results = api.gainOptions(task.locnerCountId, barcode).requireData()
        require(results.isNotEmpty()) { "未找到本次盘点可补录的商品、货主和包装" }
        if (results.size == 1) add(results.first()) else options = results
    }

    fun add(option: CountOption) {
        val bins = current?.groups.orEmpty().distinctBy { it.wareBinId }
        val positions = current?.groups.orEmpty().filter { it.countGroupId in scanned.orEmpty() }
        extra = Extra(option, positions.distinctBy { it.wareBinId }.singleOrNull() ?: bins.singleOrNull())
        options = emptyList()
    }

    suspend fun submit(api: CountApi) {
        val task = checkNotNull(current)
        val next = submission.send { key ->
            val readings = edits.map { (group, input) -> Reading(group, input.amount("实盘数量")) }.toMutableList()
            extra?.let { readings.add(it.asReading(task.supplierId)) }
            require(readings.isNotEmpty()) { "请先登记盘点结果" }
            require(readings.size <= 2000) { "单次最多提交 2000 条实盘结果" }
            val request = CountRequest(task.locnerCountId, task.version, key, readings)
            suspend { api.recordCount(request) }
        }
        open(next)
    }
}
