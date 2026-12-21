package com.joeableframework.ecwms.pda.modules.locout

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.joeableframework.ecwms.pda.common.scanner.ScanField
import com.joeableframework.ecwms.pda.common.session.Session
import com.joeableframework.ecwms.pda.common.session.Terminal
import com.joeableframework.ecwms.pda.common.ui.*
import com.joeableframework.ecwms.pda.modules.locin.display

@Composable
fun LoadScreen(terminal: Terminal, active: Session, back: () -> Unit) {
    val site = terminal.warehouse ?: return
    val work = viewModel<LoadWork>()
    val pending = work.submission.pending
    var history by remember { mutableStateOf(false) }
    var discard by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    val doc = work.current
    fun leave() {
        when {
            history -> history = false
            pending -> discard = true
            work.preview -> work.preview = false
            doc != null -> work.current = null
            work.dirty -> discard = true
            else -> back()
        }
    }
    fun submit() {
        confirm = false
        terminal.run(scan = true) {
            work.submit(active.api, site.warehouseId)
            terminal.notify("装车确认成功，已完成本次出库")
        }
    }
    BackHandler { leave() }
    Column(Modifier.fillMaxSize()) {
        Header("装车出库", ::leave) {
            if (doc != null && !work.preview && !pending) TextButton({ history = !history }) {
                Text(if (history) "返回" else "记录")
            }
            if (work.dirty && !history && !pending) TextButton({ discard = true }) { Text("清空") }
        }
        key(doc, history, work.preview) {
            Contents(Modifier.weight(1f)) {
                Hint("当前仓库  ·  ${site.warehouseName}")
                when {
                    pending -> RetryCard()
                    history && doc != null -> Records(doc)
                    work.preview -> {
                        Sheet {
                            SectionTitle("装车核对 · ${work.documents.size} 单")
                            Fact("装车方式", if (work.byReview) "按复核明细" else "按作业单")
                            work.quantities().forEach { (unit, qty) -> Fact("装车数量", "${qty.display()} ${unit.orEmpty()}") }
                            Hint("实装数量由后台按件数比例和库存精度复核。确认后立即扣减库存。", color = Orange)
                        }
                        Sheet {
                            Field("车牌号", work.plate, { work.plate = it }, placeholder = "请输入完整车牌")
                            OutlinedButton({ terminal.run(scan = true) { work.verify(active.api) } },
                                Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("核对车辆") }
                            work.vehicle?.takeIf { it.vehicleNo == work.plate }?.let {
                                Pill("已核对 · ${it.vehicleNo}", Green)
                                Fact("司机姓名", it.driverName.orEmpty())
                            }
                        }
                        for (job in work.documents) {
                            val items = job.unfinished.filter { !work.byReview || it.id in work.selected }
                            if (items.isNotEmpty()) Sheet {
                                SectionTitle(job.number)
                                items.forEach { line ->
                                    val text = if (work.byReview) "${work.selected[line.id]} 件" else
                                        "${line.remaining.display()} ${line.qtyUnit.orEmpty()}"
                                    Hint("${line.skuCode} · ${line.batchNo ?: "无批次"} · $text")
                                }
                            }
                        }
                    }
                    doc != null -> {
                        Summary(doc, "装车")
                        Pages(doc.unfinished) { line ->
                            Sheet {
                                Product(line)
                                Fact("待装数量", "${line.remaining.display()} ${line.qtyUnit.orEmpty()}")
                                Fact("待装件数", line.pieces.display())
                                if (work.byReview && line.pieces.signum() <= 0) {
                                    Hint("缺少剩余件数，请改用按作业单装车。", color = Orange)
                                } else if (work.byReview) {
                                    val amount = work.selected[line.id]
                                    FilterChip(amount != null, { work.toggle(line) },
                                        label = { Text(if (amount == null) "选择此行" else "已选 · 取消选择") })
                                    if (amount != null) {
                                        Field("实装件数", amount, { work.selected[line.id] = it }, numeric = true)
                                    }
                                }
                            }
                        }
                        OutlinedButton({ work.current = null }, Modifier.fillMaxWidth()) { Text("继续扫描其他作业") }
                    }
                    else -> {
                        if (work.documents.isEmpty()) {
                            Modes("按作业单", "按复核明细", work.byReview, enabled = !terminal.busy) { work.byReview = it }
                        } else Pill(if (work.byReview) "按复核明细" else "按作业单")
                        ScanField("扫描出库作业单号", 0, terminal.busy, true) {
                            terminal.run(scan = true) { work.open(active.api, site.warehouseId, it) }
                        }
                        Hint(if (work.byReview) "逐行勾选复核明细，按实际装车件数分批确认。" else "所选作业的全部剩余数量一次装完。")
                        for (job in work.documents) Sheet {
                            SectionTitle(job.number)
                            Hint(listOfNotNull(job.entrusterName, job.expressNo).joinToString(" · "))
                            Row {
                                TextButton({ work.current = job }) { Text("查看明细") }
                                TextButton({ work.remove(job) }) { Text("移除作业") }
                            }
                        }
                    }
                }
            }
        }
        if (work.dirty && !history) BottomAction {
            when {
                pending -> Primary("重试原提交", !terminal.busy, ::submit)
                work.preview -> Primary("确认装车出库", work.vehicle?.vehicleNo == work.plate && !terminal.busy) { confirm = true }
                else -> Primary(if (work.byReview) "核对装车 · ${work.selected.size} 行" else "核对装车 · ${work.documents.size} 单") {
                    terminal.run {
                        work.quantities()
                        work.preview = true
                    }
                }
            }
        }
    }
    if (confirm) Confirm("确认装车出库？", "车牌 ${work.plate}，确认后立即扣减本次实装库存。", "确认出库",
        { confirm = false }, ::submit)
    if (discard) Discard(pending, { discard = false }) {
        discard = false
        if (pending) back() else work.reset()
    }
}
