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
fun PickScreen(terminal: Terminal, active: Session, back: () -> Unit) {
    val site = terminal.warehouse ?: return
    val work = viewModel<PickWork>()
    val doc = work.document
    val pending = work.submission.pending
    var history by remember { mutableStateOf(false) }
    var discard by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    fun leave() {
        when {
            history -> history = false
            work.dirty -> discard = true
            work.source.isNotEmpty() -> work.reset(false)
            doc != null -> work.reset(true)
            else -> back()
        }
    }
    fun submit() {
        confirm = false
        val exception = work.exception != null
        terminal.run(scan = true) {
            work.submit(active.api, site.warehouseId)
            terminal.notify(if (exception) "异常已反馈，请联系 Web 调整来源" else "拣货成功")
            if (doc != null) work.open(active.api, site.warehouseId, doc.number)
        }
    }
    BackHandler { leave() }
    Column(Modifier.fillMaxSize()) {
        Header("拣货作业", ::leave, subtitle = doc?.number?.takeIf { work.selected != null && !history }) {
            if (doc != null && !pending) TextButton({ history = !history }) { Text(if (history) "返回" else "记录") }
        }
        key(doc, history, work.selected, work.exception) {
            Contents(Modifier.weight(1f)) {
                if (work.selected == null) Hint("当前仓库  ·  ${site.warehouseName}")
                when {
                    pending -> RetryCard()
                    doc == null -> {
                        Modes("按单拣货", "波次合拣", work.wave, enabled = !terminal.busy) { work.wave = it }
                        ScanField(if (work.wave) "扫描拣货波次号" else "扫描出库作业单号", 0, terminal.busy, true) {
                            terminal.run(scan = true) { work.open(active.api, site.warehouseId, it) }
                        }
                        Hint(if (work.wave) "仅支持已审核波次。相同货物的多张计划合并展示。"
                            else "已入波的作业请切换至波次合拣。")
                    }
                    history -> Records(doc)
                    work.exception != null -> Sheet {
                        val row = checkNotNull(work.exception)
                        SectionTitle("反馈拣货异常")
                        Product(row)
                        Fact("作业单", row.jobNo)
                        Fact("待拣数量", row.remaining.display())
                        Field("异常说明", work.reason, { work.reason = it })
                        Hint("请先确认已实际拣取的部分。异常反馈只登记未拣明细，库存来源由 Web 调整。", color = Orange)
                    }
                    work.selected != null -> {
                        val group = checkNotNull(work.selected)
                        ScanField("扫描目标复核库位", 0, terminal.busy, false) { work.target = it }
                        if (work.target.isNotBlank()) BinLabel("复核库位", work.target)
                        Sheet {
                            BinLabel("来源库位", group.first.binCode)
                            Product(group.first, showBin = false)
                            BatchAmounts("待拣", group.remaining, work.qty, group.first.qtyUnit)
                            if (work.wave) Fact("涉及明细", "${group.lines.size} 条")
                            Field("实拣数量", work.qty, { work.qty = it }, numeric = true)
                        }
                        Sheet {
                            Field("目标托盘", work.pallet, { work.pallet = it }, placeholder = "留空散放")
                            Hint("整托转移时填入托盘号。拆托请使用新的托盘号或散放。")
                        }
                    }
                    else -> {
                        Summary(doc, "拣货")
                        if (work.groups.isNotEmpty()) {
                            if (work.source.isEmpty()) {
                                ScanField("扫描来源库位", 0, terminal.busy, true) {
                                    terminal.run(scan = true) { work.scanSource(it) }
                                }
                            } else {
                                BinLabel("来源库位", work.source)
                                ScanField("扫描商品或实物托盘", 0, terminal.busy || work.choices.isNotEmpty(), true) {
                                    terminal.run(scan = true) { work.scanProduct(it) }
                                }
                            }
                            SectionTitle("待拣任务 · ${work.groups.size}")
                            Pages(work.groups) { group ->
                                Sheet {
                                    val line = group.first
                                    BinLabel("来源库位", line.binCode)
                                    Product(line, showBin = false)
                                    Fact("待拣数量", "${group.remaining.display()} ${line.qtyUnit.orEmpty()}")
                                    if (work.wave) Hint("合并 ${group.lines.size} 条明细")
                                    if (active.context.allows("Pick", "Exception")) {
                                        var reporting by remember(group) { mutableStateOf(false) }
                                        TextButton({
                                            if (group.lines.size == 1) work.exception = line else reporting = true
                                        }) { Text("反馈异常") }
                                        if (reporting) Choose("选择异常明细", group.lines, { reporting = false },
                                            { it.jobNo }, { "待拣 ${it.remaining.display()} · ${it.description()}" }) {
                                            reporting = false
                                            work.exception = it
                                        }
                                    }
                                }
                            }
                        }
                        doc.unfinished.filter { it.exceptionReason != null }.forEach {
                            Hint("${it.skuCode} · ${it.jobNo} · ${it.exceptionReason}，等待 Web 调整来源", color = Orange)
                        }
                        if (doc.unfinished.isEmpty()) Primary("扫描下一单") { work.reset(true) }
                        else OutlinedButton({ terminal.run { work.open(active.api, site.warehouseId, doc.number) } },
                            Modifier.fillMaxWidth()) { Text("刷新计划") }
                    }
                }
            }
        }
        if (!history && work.dirty) BottomAction {
            when {
                pending -> Primary("重试原提交", !terminal.busy, ::submit)
                work.exception != null -> Primary("确认反馈", work.reason.isNotBlank()) { confirm = true }
                else -> Primary("确认拣货", work.target.isNotBlank() && work.qty.isNotBlank()) { confirm = true }
            }
        }
    }
    if (work.choices.isNotEmpty()) Choose("核对货主、批次或托盘", work.choices, { work.choices = emptyList() },
        { "${it.first.skuCode} · 待拣 ${it.remaining.display()}" },
        { it.first.description() + " · " + it.first.jobNo }, choose = work::choose)
    if (discard) Discard(pending, { discard = false }) {
        discard = false
        if (pending) back() else work.reset(false)
    }
    if (confirm) Confirm(if (work.exception == null) "核对实际拣货" else "反馈异常",
        if (work.exception != null) work.reason else "${work.selected?.first?.skuCode} · ${work.qty}，从 ${work.source} 转入 ${work.target}",
        "确认", { confirm = false }, ::submit)
}
