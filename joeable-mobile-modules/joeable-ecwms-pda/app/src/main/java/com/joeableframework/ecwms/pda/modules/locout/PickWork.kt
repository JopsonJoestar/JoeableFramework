package com.joeableframework.ecwms.pda.modules.locout

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import com.joeableframework.ecwms.pda.modules.locin.amount
import com.joeableframework.ecwms.pda.modules.locin.display
import com.joeableframework.ecwms.pda.modules.locner.Submission

/** 波次只合并服务端核定为同组的明细。保留原始顺序、主键和版本交给库存事务分摊。 */
class PickGroup(val lines: List<OutboundLine>) {
    val first = lines.first()
    val remaining = lines.sumOf { it.remaining }
}

class PickWork : ViewModel() {
    var wave by mutableStateOf(false)
    var document by mutableStateOf<Outbound?>(null)
        private set
    var groups by mutableStateOf(emptyList<PickGroup>())
        private set
    var source by mutableStateOf("")
        private set
    var code by mutableStateOf("")
        private set
    var choices by mutableStateOf(emptyList<PickGroup>())
    var selected by mutableStateOf<PickGroup?>(null)
        private set
    var qty by mutableStateOf("")
    var target by mutableStateOf("")
    var pallet by mutableStateOf("")
    var exception by mutableStateOf<OutboundLine?>(null)
    var reason by mutableStateOf("")
    val submission = Submission<Boolean>()
    val dirty get() = exception != null || selected != null || submission.pending

    fun reset(close: Boolean) {
        if (close) {
            document = null
            groups = emptyList()
        }
        source = ""
        code = ""
        selected = null
        choices = emptyList()
        qty = ""
        target = ""
        pallet = ""
        exception = null
        reason = ""
    }

    suspend fun open(api: OutboundApi, warehouse: String, number: String) {
        require(!dirty) { "请先处理当前拣货记录" }
        val result = api.scanPick(warehouse, number, wave).requireData()
        reset(true)
        val available = result.unfinished.filter { it.exceptionReason == null }
        groups = if (wave) available.groupBy { requireNotNull(it.groupNo) }.values.map(::PickGroup)
            else available.map { PickGroup(listOf(it)) }
        document = result
    }

    fun scanSource(input: String) {
        val matches = groups.filter { it.first.binCode == input || it.first.binBarcode == input }
        require(matches.map { it.first.binCode }.distinct().size == 1) { "库位不匹配或编码重复，请核对拣货计划" }
        source = input
    }

    fun scanProduct(input: String) {
        val matches = groups.filter {
            val row = it.first
            (row.binCode == source || row.binBarcode == source) &&
                (row.palletNo == input || row.ratio(input) != null)
        }
        require(matches.isNotEmpty()) { "该库位没有匹配的商品、包装或实物托盘" }
        code = input
        if (matches.size == 1) choose(matches.single()) else choices = matches
    }

    fun choose(group: PickGroup) {
        choices = emptyList()
        selected = group
        qty = group.remaining.display()
    }

    suspend fun submit(api: OutboundApi, warehouse: String) {
        submission.send { key ->
            val issue = exception
            if (issue != null) {
                require(reason.isNotBlank() && reason.length <= 500) { "请填写 1 至 500 字的异常说明" }
                val body = ExceptionRequest(warehouse, issue.id, issue.version, reason)
                suspend { api.reportPick(body) }
            } else {
                val doc = checkNotNull(document)
                val group = checkNotNull(selected)
                val amount = qty.amount("实拣数量")
                require(amount.signum() > 0 && amount <= group.remaining) { "实拣数量应大于零且不超过待拣数量" }
                require(target.isNotBlank()) { "请扫描目标复核库位" }
                val body = PickRequest(warehouse, key, doc.id.takeUnless { wave }, doc.id.takeIf { wave },
                    source, code, target, pallet.ifBlank { null }, amount, group.lines.map { ExecutionLine(it.id, it.version) })
                suspend { api.confirmPick(body) }
            }
        }
        reset(true)
    }
}
