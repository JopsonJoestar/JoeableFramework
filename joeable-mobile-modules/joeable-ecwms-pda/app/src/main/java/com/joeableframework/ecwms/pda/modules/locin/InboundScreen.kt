package com.joeableframework.ecwms.pda.modules.locin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.joeableframework.ecwms.pda.common.scanner.ScanField
import com.joeableframework.ecwms.pda.common.session.Session
import com.joeableframework.ecwms.pda.common.session.Terminal
import com.joeableframework.ecwms.pda.common.ui.*
import com.joeableframework.ecwms.pda.modules.locin.putaway.PutCard
import com.joeableframework.ecwms.pda.modules.locin.receive.ReceiptCard

@Composable
fun InboundScreen(terminal: Terminal, active: Session, receiving: Boolean, back: () -> Unit) {
    val work = viewModel<InboundWork>()
    val warehouse = terminal.warehouse ?: return
    val job = work.job
    val action = if (receiving) "收货" else "上架"
    val api = active.api
    val focusManager = LocalFocusManager.current
    var confirmLeave by remember { mutableStateOf(false) }
    var confirmForce by remember { mutableStateOf<ForceComplete?>(null) }
    val canForce = receiving && active.context.allows("Locin", "ForceComplete") && !work.dirty &&
        job != null && job.locinStatus in setOf(10, 35)

    fun leave() {
        when {
            work.records != null -> work.records = null
            work.dirty -> confirmLeave = true
            job != null -> work.selectJob(null)
            else -> back()
        }
    }
    BackHandler { leave() }
    Column(Modifier.fillMaxSize()) {
        Header("入库$action" + if (work.records != null) "记录" else "", ::leave,
            subtitle = job?.locinJobNo?.takeIf { work.dirty && work.records == null }) {
            if (job != null && work.records == null) {
                if (active.context.allows("Locin", "Records")) TextButton(onClick = {
                    terminal.run {
                        val type = if (receiving) "RECEIVE" else "PUTAWAY"
                        work.records = api.records(job.locinJobId, type).requireData()
                    }
                }) { Text("记录") }
                if (!work.dirty && active.context.allows("Locin", "ScanJob")) IconButton(onClick = { terminal.run { work.reload(api) } }) {
                    Icon(Icons.Rounded.Refresh, "刷新作业")
                }
            }
        }
        if (job == null) {
            ChooseJob(terminal, active, warehouse, work, receiving)
            return@Column
        }
        val records = work.records
        if (records != null) {
            RecordList(job, records, canForce) {
                confirmForce = ForceComplete(job.locinJobId, job.version, it)
            }
            return@Column
        }
        val closed = if (receiving) job.locinStatus !in setOf(10, 35) else job.locinStatus !in setOf(35, 40, 55)
        Contents(Modifier.weight(1f)) {
            if (!work.dirty) JobInfo(job)
            when {
                work.retry -> RetryCard()
                closed -> Sheet {
                    SectionTitle(if (job.locinStatus >= 40) "${action}已完成" else "当前没有可${action}的任务")
                    Hint("可查看作业记录，或返回选择其他作业。")
                    Primary("切换作业单") { work.selectJob(null) }
                }
                else -> {
                    ScanArea(terminal, active, work, receiving)
                    if (canForce) {
                        OutlinedButton(onClick = {
                            confirmForce = ForceComplete(job.locinJobId, job.version, null)
                        }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("整单强制完成") }
                    }
                }
            }
        }
        if (work.dirty) {
            BottomAction {
                val size = if (receiving) work.receipts.size else work.putaways.size
                val label = if (work.retry) "重试原提交" else "确认" + (if (work.byPallet) "按托" else "") + action
                Primary("$label · ${size} 条", !terminal.busy) {
                    focusManager.clearFocus()
                    terminal.run(scan = true) {
                        work.submit(api, receiving)
                        terminal.notify("${action}成功")
                        if (active.context.allows("Locin", "ScanJob")) work.reload(api) else work.selectJob(null)
                    }
                }
            }
        }
    }

    if (confirmLeave) Confirm("退出当前作业",
        if (work.retry) "提交结果未知。退出后请先核对作业记录，避免重复登记。" else "退出后将丢弃本次未提交明细。",
        "确认退出", { confirmLeave = false }) {
        confirmLeave = false
        work.selectJob(null)
    }
    confirmForce?.let { request ->
        val kind = if (request.locinJobTaskItemId == null) "整张作业单" else "本条任务"
        Confirm("强制完成收货", "将结清${kind}的未收差异，仅实收数量进入库存。确认继续吗？", "强制完成",
            { confirmForce = null }) {
            confirmForce = null
            terminal.run {
                api.forceComplete(request).check()
                work.records = null
                terminal.notify("已结清未收差异")
                if (active.context.allows("Locin", "ScanJob")) work.reload(api) else work.selectJob(null)
            }
        }
    }
    if (work.matchingTasks.isNotEmpty()) Choose("选择收货任务", work.matchingTasks,
        { work.matchingTasks = emptyList() }, { "${it.skuName} · ${it.shipperName.orEmpty()}" },
        { "批次 ${it.batchNo ?: "—"} · 托盘 ${it.palletNo ?: "—"} · 任务量 ${it.taskQty.display()}" }, choose = work::addReceipt)
    if (work.matchingStocks.isNotEmpty()) Choose("选择库存来源", work.matchingStocks,
        { work.matchingStocks = emptyList() }, { "${it.skuName} · ${it.qcStatus.qualityName()}" }, {
            "${it.shipperName.orEmpty()} · 批次 ${it.batchNo ?: "—"} · 余 ${it.qty.display()}\n" +
                "托盘 ${it.originalPalletNo ?: it.palletNo ?: "—"} · ${it.receiveTime.orEmpty()}"
        }, choose = work::addStock)
}

@Composable
private fun ScanArea(terminal: Terminal, active: Session, work: InboundWork, receiving: Boolean) {
    val byPallet = work.byPallet
    val keyboard = LocalSoftwareKeyboardController.current
    val continuous = terminal.settings?.continuous == true
    val api = active.api
    val canScan = active.context.allows("Locin", when {
        !receiving -> "PendingPutaway"
        byPallet -> "ScanPallet"
        else -> "ScanSku"
    })
    if (!work.dirty) Modes("按商品", "按托盘", byPallet, enabled = !terminal.busy) { work.selectMode(it) }
    if (!canScan || !active.context.allows("Locin", "ScanBin")) {
        Hint("当前身份缺少相应的条码或库位查询权限", color = Orange)
        return
    }
    if (!work.dirty || !receiving || !byPallet) {
        ScanField(if (byPallet) "扫描实物托盘号" else "扫描商品条码", work.focus,
            terminal.busy || work.matchingTasks.isNotEmpty() || work.matchingStocks.isNotEmpty(), continuous) {
            terminal.run(scan = true) {
                if (receiving) work.scanReceipt(api, it) else work.scanStock(api, it)
            }
        }
    }
    if (!receiving && !byPallet && !work.dirty) {
        TextButton(onClick = { terminal.run { work.scanStock(api, null) } }) {
            Text("从待上架库存中选择")
        }
    }
    if (!work.dirty) return
    Field(if (receiving) "收货库位" else "实际库位", work.target, { work.target = it },
        placeholder = "扫描库位条码", done = {
            keyboard?.hide()
            work.focus++
        })
    if (work.receipts.size > 1) Hint("同一笔收货使用同一库位")
    work.receipts.forEachIndexed { index, row ->
        key(row.task.locinJobTaskItemId, index) {
            ReceiptCard(row, work.receiptTotals.getValue(row.task.locinJobTaskItemId),
                { work.receipts[index] = it }, { work.receipts.removeAt(index) })
        }
    }
    work.putaways.forEachIndexed { index, row ->
        key(row.stock.stockItemId) {
            PutCard(row, work.target, { work.putaways[index] = it }, { work.putaways.removeAt(index) })
        }
    }
    if (!receiving && !byPallet) {
        TextButton(onClick = { terminal.run { work.scanStock(api, null) } }) {
            Text("继续选择待上架库存")
        }
    }
}
