package com.joeableframework.ecwms.pda.modules.locin.receive

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import com.joeableframework.ecwms.pda.common.ui.*
import com.joeableframework.ecwms.pda.modules.locin.display
import java.math.BigDecimal

@Composable
fun ReceiptCard(draft: ReceiptDraft, taskAmount: BigDecimal, change: (ReceiptDraft) -> Unit, remove: () -> Unit) {
    val task = draft.task
    val focus = LocalFocusManager.current
    fun selectQuality(damaged: Boolean) {
        focus.clearFocus()
        change(draft.quality(damaged))
    }
    var expanded by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    Sheet {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle(task.skuName, Modifier.weight(1f))
            IconButton({ deleting = true }) { Icon(Icons.Rounded.DeleteOutline, "移除明细") }
        }
        Hint("${task.skuCode} · ${task.shipperName.orEmpty()} · ${task.qtyUnit ?: "—"}")
        val previous = task.actQty ?: BigDecimal.ZERO
        val remaining = task.taskQty - previous - taskAmount
        Row(Modifier.fillMaxWidth()) {
            Measure("应收", task.taskQty.display())
            Measure("已收", previous.display(), Green)
            Measure("本次", taskAmount.display(), Blue)
            Measure(if (remaining.signum() < 0) "超收" else "剩余", remaining.abs().display(),
                if (remaining.signum() == 0) Green else Orange)
        }
        Modes("正品", "残次品", draft.damaged, secondColor = Orange, change = ::selectQuality)
        Hint("本行扫描 ${draft.scanned.display()} · 正品 ${draft.good.display()} · 残次 ${draft.bad.display()}")
        Hint("任务件数 ${task.taskPiece?.display() ?: "—"} ${task.pieceUnit ?: "件"}")
        Field("实收数量", draft.quantity, { change(draft.editQty(it)) }, numeric = true)
        Field("实收件数", draft.pieces.orEmpty(), { change(draft.editPieces(it)) }, numeric = true,
            placeholder = if (draft.convertible) "自动换算" else "独立填写")
        if (draft.damaged && draft.bad.signum() == 0) {
            TextButton(onClick = {
                change(draft.copy(normal = "0", normalPieces = null, defective = draft.total.display(), defectivePieces = null))
            }) { Text("全部改为残次品") }
        }
        Field("托盘号", draft.pallet, { change(draft.copy(pallet = it)) }, placeholder = "散放可留空")
        Field("批次号", draft.batch, { change(draft.copy(batch = it)) })
        TextButton(onClick = { expanded = !expanded }) {
            Text("日期与实测总量")
            Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
        }
        if (expanded) {
            Field("生产日期", draft.production, { change(draft.copy(production = it)) }, placeholder = "YYYY-MM-DD")
            Field("到期日期", draft.expiry, { change(draft.copy(expiry = it)) }, placeholder = "YYYY-MM-DD")
            Field("毛重", draft.measurement(draft.gross, task.taskGrossWeight),
                { change(draft.copy(gross = it)) }, numeric = true)
            Field("净重", draft.measurement(draft.net, task.taskNetWeight),
                { change(draft.copy(net = it)) }, numeric = true)
            Field("体积", draft.measurement(draft.volume, task.taskVolume),
                { change(draft.copy(volume = it)) }, numeric = true)
            Field("面积", draft.area.orEmpty(), { change(draft.copy(area = it)) }, numeric = true)
            Hint("填写本行两种品质的实测总量，确认时按各自实收数量分摊。")
        }
        HorizontalDivider(color = Edge)
        Fact("正品", "${draft.goodPiece?.display() ?: "—"} ${task.pieceUnit ?: "件"} / ${draft.good.display()}")
        if (draft.defective != null) Fact("残次品", "${draft.badPiece?.display() ?: "—"} ${task.pieceUnit ?: "件"} / ${draft.bad.display()}")
    }
    if (deleting) Confirm("移除收货明细", "确认从本次收货移除 ${task.skuName} 吗？", "移除", { deleting = false }) {
        deleting = false
        remove()
    }
}
