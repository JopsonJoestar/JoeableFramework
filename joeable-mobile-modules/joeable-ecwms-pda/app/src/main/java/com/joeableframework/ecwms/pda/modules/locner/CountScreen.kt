package com.joeableframework.ecwms.pda.modules.locner

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.joeableframework.ecwms.pda.common.scanner.ScanField
import com.joeableframework.ecwms.pda.common.session.Session
import com.joeableframework.ecwms.pda.common.session.Terminal
import com.joeableframework.ecwms.pda.common.ui.*
import com.joeableframework.ecwms.pda.modules.locin.display
import com.joeableframework.ecwms.pda.modules.locin.qualityName

@Composable
fun CountScreen(terminal: Terminal, active: Session, back: () -> Unit) {
    val site = terminal.warehouse ?: return
    val work = viewModel<CountWork>()
    val job = work.current
    var discard by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    fun leave() {
        when {
            work.dirty -> discard = true
            work.adding -> work.adding = false
            job != null -> work.open(null)
            else -> back()
        }
    }
    fun save() {
        confirm = false
        focus.clearFocus()
        terminal.run(scan = true) {
            work.submit(active.api)
            terminal.notify("实盘结果已保存")
        }
    }
    BackHandler { leave() }
    Column(Modifier.fillMaxSize()) {
        Header("库存盘点", ::leave, subtitle = job?.locnerCountNo) {
            if (job != null && !work.dirty) IconButton({
                terminal.run { work.open(active.api.countDetail(job.locnerCountId).requireData()) }
            }) { Icon(Icons.Rounded.Refresh, "刷新任务") }
        }
        if (job == null) {
            CountJobs(terminal, active, site.warehouseName, site.warehouseId, work)
            return@Column
        }
        val editable = job.claimed && job.locnerCountStatus == 10 && active.context.allows("Count", "Record")
        val size = work.edits.size + if (work.extra == null) 0 else 1
        val scroll = rememberScrollState()
        LaunchedEffect(job.version, work.page, work.scanned, work.pendingOnly, work.adding) { scroll.scrollTo(0) }
        Contents(Modifier.weight(1f), scroll) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(if (job.blind) "盲盘" else "明盘", if (job.blind) Orange else Blue)
                Pill(if (job.freezeScope) "冻结盘点" else "不停工盘点", Muted)
            }
            val total = job.groups.orEmpty().size
            if (work.scanned == null) {
                QuantityProgress("已保存明细", (total - job.pending).toBigDecimal(), total.toBigDecimal(), "条")
            }
            when {
                work.submission.pending -> RetryCard()
                work.adding -> AddArea(terminal, active, work, job)
                else -> {
                    if (editable) {
                        ScanField("扫描库位、商品或托盘", 0, terminal.busy || work.choices.isNotEmpty(),
                            terminal.settings?.continuous == true) {
                            terminal.run(scan = true) { work.scan(active.api, it) }
                        }
                        if (work.scanned == null) Hint("包装条码按倍率累加。没有实物请填 0，留空表示未盘。")
                    } else Hint(if (job.locnerCountStatus == 50) "实盘已完成，等待审核" else "当前任务只读")
                    CountLines(work, job, editable)
                    if (editable && active.context.allows("Count", "Options")) {
                        TextButton({ work.adding = true }) { Text("补录账外商品") }
                    }
                }
            }
        }
        if (work.dirty) BottomAction {
            if (work.submission.pending) Primary("重试原提交", !terminal.busy, ::save)
            else Primary("保存实盘 · $size 条", editable && !terminal.busy) { confirm = true }
        }
    }
    if (confirm) Confirm("确认实盘", "请核对数量和库位。提交后系统将检查本轮结果并安排必要的复盘。",
        "确认保存", { confirm = false }, ::save)
    if (discard) Confirm("放弃当前输入？", if (work.submission.pending) "上次提交结果未知。退出后请先核对已存记录。"
        else "已保存的实盘记录将保留，未提交的内容会被清空。", "放弃并返回", { discard = false }) {
        discard = false
        if (work.submission.pending) back() else work.open(null)
    }
    if (work.choices.isNotEmpty()) Choose("选择盘点明细", work.choices, { work.choices = emptyList() },
        { "${it.wareBinCode} · ${it.skuName.orEmpty()}" }, { it.description() }) {
        terminal.run { work.accumulate(it) }
    }
    if (work.options.isNotEmpty()) Choose("选择商品、货主及包装", work.options, { work.options = emptyList() },
        { "${it.skuCode} · ${it.skuName}" }, { "${it.shipperName} · ${it.packName.orEmpty()}" }, choose = work::add)
}

@Composable
private fun CountJobs(terminal: Terminal, active: Session, site: String, id: String, work: CountWork) {
    var tasks by remember { mutableStateOf<List<Count>?>(null) }
    var keyword by remember { mutableStateOf("") }
    var page by remember { mutableIntStateOf(1) }
    var claim by remember { mutableStateOf<Count?>(null) }
    fun search(code: String) {
        terminal.run(scan = code.isNotEmpty()) {
            tasks = active.api.counts(id).requireData()
            keyword = code
            page = 1
        }
    }
    Contents {
        SectionTitle(site)
        ScanField("扫描或输入盘点单号", 0, terminal.busy, false, ::search)
        Primary("查看全部盘点任务") { search("") }
        tasks?.let { list ->
            val rows = list.filter { it.locnerCountNo.contains(keyword) }
            if (rows.isEmpty()) EmptyResult("没有匹配的盘点任务", search = true)
            Pager(rows.size.toLong(), page, 10) { page = it }
            rows.drop((page - 1) * 10).take(10).forEach { job ->
                Sheet {
                    SectionTitle(job.locnerCountNo)
                    val type = when (job.locnerCountType) {
                        "MONTHLY" -> "月盘"
                        "ANNUAL" -> "年盘"
                        "MOVEMENT" -> "异动盘"
                        else -> "复盘"
                    }
                    Hint("$type · " + (if (job.blind) "盲盘" else "明盘") +
                        if (job.freezeScope) " · 冻结库存" else " · 不停工")
                    job.remark?.let { Hint(it) }
                    when {
                        job.claimed -> Primary("继续盘点") {
                            terminal.run { work.open(active.api.countDetail(job.locnerCountId).requireData()) }
                        }
                        job.occupied -> Hint("其他人员已领取")
                        active.context.allows("Count", "Claim") && active.context.allows("Count", "Record") ->
                            Primary("领取任务") { claim = job }
                        else -> Hint("当前身份无权领取任务")
                    }
                }
            }
        }
    }
    claim?.let { job ->
        Confirm("领取盘点任务", job.locnerCountNo + if (job.blind) "\n盲盘结束前无法查看本仓账面数量。" else "",
            "确认领取", { claim = null }) {
            claim = null
            terminal.run {
                work.open(active.api.claim(Claim(job.locnerCountId, job.version)).requireData())
            }
        }
    }
}

private fun CountGroup.description() = listOfNotNull(
    skuCode, entrusterName, shipperName, qcStatus.qualityName(), packName,
    palletNo?.let { "托盘 $it" }, batchNo?.let { "批次 $it" },
    productionDate?.let { "生产 $it" }, expiryDate?.let { "到期 $it" }
).joinToString(" · ")

@Composable
private fun CountLines(work: CountWork, job: Count, editable: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(work.pendingOnly, { work.pendingOnly = !work.pendingOnly; work.page = 1 },
            label = { Text("仅待盘") })
        if (work.scanned != null) TextButton({ work.scanned = null; work.page = 1 }) { Text("清除扫码筛选") }
    }
    val filter = work.scanned
    val groups = job.groups.orEmpty().filter { (!work.pendingOnly || it.groupQty == null) &&
        (filter == null || it.countGroupId in filter) }
    if (groups.isEmpty()) EmptyResult("当前没有匹配的盘点明细", search = true)
    groups.drop((work.page - 1) * 10).take(10).forEach { group ->
        val key = group.countGroupId
        key(key) {
            Sheet {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle(group.wareBinCode, Modifier.weight(1f))
                    if (group.roundNo > 1) Pill("复盘 · 第 ${group.roundNo} 轮", Orange) else Pill("初盘")
                }
                group.skuName?.let { SectionTitle(it) }
                if (group.skuId != null) Hint(group.description())
                if (!job.blind) group.stockQty?.let { Fact("账面数量", "${it.display()} ${group.qtyUnit.orEmpty()}") }
                when {
                    group.groupQty != null -> Fact("已盘数量", "${group.groupQty.display()} ${group.qtyUnit.orEmpty()}")
                    !editable -> Hint("待盘")
                    group.skuId == null -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(key in work.edits, {
                            if (it) work.edits[key] = "0" else work.edits.remove(key)
                        })
                        Text("确认空库位")
                    }
                    else -> {
                        Field("实盘数量", work.edits[key].orEmpty(), {
                            if (it.isEmpty()) work.edits.remove(key) else work.edits[key] = it
                        }, numeric = true, placeholder = group.qtyUnit.orEmpty())
                        TextButton({ work.edits[key] = "0" }) { Text("此商品实盘为零") }
                    }
                }
            }
        }
    }
    Pager(groups.size.toLong(), work.page, 10) { work.page = it }
}

@Composable
private fun AddArea(terminal: Terminal, active: Session, work: CountWork, job: Count) {
    var bins by remember { mutableStateOf(false) }
    Sheet {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle("补录账外实物", Modifier.weight(1f))
            TextButton({ work.extra = null; work.adding = false }) { Text("取消补录") }
        }
        val extra = work.extra
        if (extra == null) {
            ScanField("扫描商品条码或编码", 0, terminal.busy || work.options.isNotEmpty(), false) {
                terminal.run(scan = true) { work.scanExtra(active.api, it) }
            }
            return@Sheet
        }
        SectionTitle(extra.option.skuName)
        Hint("${extra.option.skuCode} · ${extra.option.shipperName} · ${extra.option.packName.orEmpty()}")
        MenuRow(Icons.Rounded.Warehouse, "实际库位", extra.position?.wareBinCode ?: "选择盘点范围内的库位",
            { bins = true })
        Modes("正品", "残次品", extra.quality == "DEFECTIVE", secondColor = Orange) { defective ->
            work.extra = extra.copy(quality = if (defective) "DEFECTIVE" else "NORMAL")
        }
        Field("实盘数量", extra.quantity, { work.extra = extra.copy(quantity = it) },
            numeric = true, placeholder = extra.option.qtyUnit.orEmpty())
        Field("托盘号", extra.pallet, { work.extra = extra.copy(pallet = it) })
        Field("批次号", extra.batch, { work.extra = extra.copy(batch = it) })
        Field("生产日期", extra.produced, { work.extra = extra.copy(produced = it) }, placeholder = "YYYY-MM-DD")
        Field("到期日期", extra.expiry, { work.extra = extra.copy(expiry = it) }, placeholder = "YYYY-MM-DD")
        if (bins) Choose("选择实际库位", job.groups.orEmpty().distinctBy { it.wareBinId }, { bins = false },
            { it.wareBinCode }, { "盘点范围" }) {
            work.extra = extra.copy(position = it)
            bins = false
        }
    }
}
