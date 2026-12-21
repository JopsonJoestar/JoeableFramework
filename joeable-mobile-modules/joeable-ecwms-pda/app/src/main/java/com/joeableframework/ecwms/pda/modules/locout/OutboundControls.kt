package com.joeableframework.ecwms.pda.modules.locout

import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.joeableframework.ecwms.pda.common.ui.*
import com.joeableframework.ecwms.pda.modules.locin.display

@Composable
internal fun Summary(doc: Outbound, action: String) {
    Sheet {
        SectionTitle(doc.number)
        Hint(listOfNotNull(doc.entrusterName, doc.expressCode, doc.expressNo, doc.expressSortingCode)
            .joinToString(" · "))
        doc.items.groupBy { it.qtyUnit }.forEach { (unit, items) ->
            val total = items.sumOf { it.qty }
            val done = items.sumOf { it.doneQty }
            QuantityProgress("已$action", done, total, unit)
        }
        if (doc.unfinished.isEmpty()) Pill("${action}完成", Green)
    }
}

internal fun OutboundLine.description(showBin: Boolean = true) = listOfNotNull(shipperName,
    if (showBin) "库位 $binCode" else null,
    batchNo?.let { "批次 $it" }, palletNo?.let { "托盘 $it" }, productionDate?.let { "生产 $it" },
    expiryDate?.let { "到期 $it" }).joinToString(" · ")

@Composable
internal fun Product(row: OutboundLine, showBin: Boolean = true) {
    SectionTitle(row.skuName)
    Hint(row.skuCode + "  ·  " + row.description(showBin))
}

@Composable
internal fun <T> Pages(items: List<T>, content: @Composable (T) -> Unit) {
    var page by remember(items.size) { mutableIntStateOf(1) }
    Pager(items.size.toLong(), page, 8) { page = it }
    for (item in items.drop((page - 1) * 8).take(8)) content(item)
}

@Composable
internal fun Records(doc: Outbound) {
    var mine by remember { mutableStateOf(false) }
    SectionTitle("${doc.number} · 已执行记录")
    Modes("全部记录", "我的记录", mine) { mine = it }
    val records = remember(doc, mine) {
        doc.records.filter { !mine || it.mine }.sortedByDescending { it.time }
    }
    if (records.isEmpty()) EmptyResult(if (mine) "当前作业还没有本人记录" else "当前作业还没有执行记录")
    Pages(records) { record ->
        Sheet {
            SectionTitle(record.skuCode)
            Hint(record.jobNo)
            Fact("实际数量", "${record.qty.display()} ${record.qtyUnit.orEmpty()}")
            Fact("执行信息", record.detail)
            Fact("操作时间", record.time.orEmpty())
        }
    }
}

@Composable
internal fun Discard(pending: Boolean, dismiss: () -> Unit, action: () -> Unit) {
    Confirm("放弃当前操作？", if (pending) "提交结果尚未确认，请先核对记录，避免重复操作。"
        else "本次未提交的扫码和录入数据将清空。已确认记录保留。", "确认放弃", dismiss, action)
}
