package com.joeableframework.ecwms.pda.modules.locout

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.joeableframework.ecwms.pda.common.scanner.ScanField
import com.joeableframework.ecwms.pda.common.session.Session
import com.joeableframework.ecwms.pda.common.session.Terminal
import com.joeableframework.ecwms.pda.common.ui.*
import com.joeableframework.ecwms.pda.modules.locin.display

@Composable
fun ReviewScreen(terminal: Terminal, active: Session, back: () -> Unit) {
    val site = terminal.warehouse ?: return
    val work = viewModel<ReviewWork>()
    val doc = work.document
    val pending = work.submission.pending
    var history by remember { mutableStateOf(false) }
    var discard by remember { mutableStateOf(false) }
    fun leave() {
        when {
            history -> history = false
            work.entries.isNotEmpty() -> discard = true
            doc != null -> work.reset()
            else -> back()
        }
    }
    fun submit() {
        terminal.run(scan = true) {
            work.submit(active.api, site.warehouseId)
            terminal.notify("复核已保存")
            if (doc != null) {
                work.open(active.api, site.warehouseId, doc.number)
                if (work.document?.unfinished?.isEmpty() == true) {
                    work.reset()
                    terminal.notify("${doc.number} 已复核完成，请扫下一单")
                }
            }
        }
    }
    BackHandler { leave() }
    Column(Modifier.fillMaxSize()) {
        val scanning = work.entries.isNotEmpty() && !history && work.completed == 0
        Header("打包复核", ::leave, subtitle = doc?.number?.takeIf { scanning }) {
            if (doc != null && !pending && work.completed == 0) {
                TextButton({ history = !history }) { Text(if (history) "返回" else "记录") }
            }
        }
        key(doc, history) {
            Contents(Modifier.weight(1f)) {
                if (!scanning) Hint("当前仓库  ·  ${site.warehouseName}")
                when {
                    pending -> RetryCard()
                    doc == null -> {
                        ScanField("扫描出库作业单号", 0, terminal.busy, true) {
                            terminal.run(scan = true) { work.open(active.api, site.warehouseId, it) }
                        }
                        Hint("波次合拣后，请按作业单分货并逐件复核。")
                    }
                    history -> Records(doc)
                    else -> {
                        if (!scanning && work.completed == 0) Summary(doc, "复核")
                        if (work.completed > 0) Hint("${doc.number} 已保存 ${work.completed} 行。请处理剩余行，或返回重扫作业单。", color = Orange)
                        if (doc.unfinished.isEmpty()) Primary("扫描下一单") { work.reset() }
                        else {
                            if (work.completed == 0) ScanField("扫描商品或包装条码", 0, terminal.busy || work.matches.isNotEmpty(),
                                terminal.settings?.continuous == true) {
                                terminal.run(scan = true) { work.scan(it) }
                            }
                            if (work.entries.isNotEmpty()) SectionTitle("本次复核 · ${work.entries.size} 行")
                            work.entries.forEachIndexed { index, entry ->
                                key(entry.item.id) {
                                    Sheet {
                                        Product(entry.item)
                                        BatchAmounts("待复核", entry.item.remaining, entry.qty, entry.item.qtyUnit)
                                        if (entry.qty.isEmpty()) Hint("请输入实际复核数量，拆零货物按主单位录入。", color = Orange)
                                        Field("本次数量", entry.qty, { work.entries[index] = entry.copy(qty = it) }, numeric = true)
                                        TextButton({
                                            work.entries.remove(entry)
                                            if (work.completed > 0 && work.entries.isEmpty()) work.reset()
                                        }) { Text("移除此行") }
                                    }
                                }
                            }
                            val remaining = if (work.completed > 0) emptyList() else
                                doc.unfinished.filterNot { line -> work.entries.any { it.item.id == line.id } }
                            if (remaining.isNotEmpty()) SectionTitle("待扫码 · ${remaining.size} 行")
                            Pages(remaining) { line ->
                                Sheet {
                                    Product(line)
                                    Fact("待复核", "${line.remaining.display()} ${line.qtyUnit.orEmpty()}")
                                }
                            }
                        }
                    }
                }
            }
        }
        if (!history && work.entries.isNotEmpty()) BottomAction {
            Primary(if (pending) "重试原提交" else "确认复核 · ${work.entries.size} 行", !terminal.busy, ::submit)
        }
    }
    if (work.matches.isNotEmpty()) Choose("选择复核来源", work.matches, { work.matches = emptyList() },
        { "${it.skuCode} · 待复核 ${it.remaining.display()}" }, { it.description() }, choose = work::add)
    if (discard) Discard(pending, { discard = false }) {
        discard = false
        if (pending) back() else work.reset()
    }
}
