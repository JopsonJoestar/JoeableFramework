package com.joeableframework.ecwms.pda.modules.locner

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.joeableframework.ecwms.pda.common.scanner.ScanField
import com.joeableframework.ecwms.pda.common.session.Session
import com.joeableframework.ecwms.pda.common.session.Terminal
import com.joeableframework.ecwms.pda.common.ui.*
import com.joeableframework.ecwms.pda.modules.locin.display
import com.joeableframework.ecwms.pda.modules.locin.proportion
import com.joeableframework.ecwms.pda.modules.locin.qualityName
import com.joeableframework.ecwms.pda.modules.query.ResultPage
import java.math.BigDecimal

@Composable
fun OperationScreen(terminal: Terminal, active: Session, freezing: Boolean, back: () -> Unit) {
    val site = terminal.warehouse ?: return
    val id = site.warehouseId
    val work = viewModel<OperationWork>()
    val modes = if (freezing) listOfNotNull(Mode.FREEZE.takeIf { active.canFreeze }, Mode.HISTORY.takeIf { active.canViewFrozen })
        else listOfNotNull(Mode.PLAN.takeIf { active.canPlan }, Mode.INSTANT.takeIf { active.canInstant })
    val action = work.mode ?: modes.firstOrNull() ?: return
    val label = if (freezing) "冻结" else "移仓"
    val focus = LocalFocusManager.current
    var discard by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    fun leave() {
        when {
            work.editing && !work.submission.pending -> work.editing = false
            work.dirty -> discard = true
            work.plan != null || work.frozen != null -> work.reset(action)
            else -> back()
        }
    }
    fun submit() {
        confirm = false
        focus.clearFocus()
        terminal.run(scan = true) {
            val no = work.submit(active.api, id, action)
            terminal.notify("${label}成功 · $no")
        }
    }
    BackHandler { leave() }
    val amount = if (action == Mode.PLAN) work.quantities.size else work.selected.size
    Column(Modifier.fillMaxSize()) {
        Header("库存$label", ::leave) {
            if (work.dirty && !work.submission.pending) TextButton({ discard = true }) { Text("清空") }
        }
        key(action, work.plan, work.frozen, work.editing) {
            Contents(Modifier.weight(1f)) {
                Hint("当前仓库  ·  ${site.warehouseName}")
                if (modes.size > 1 && !work.editing && work.plan == null && work.frozen == null) {
                    Modes(modes.first().title, modes.last().title, action == modes.last(),
                        enabled = !work.dirty && !terminal.busy) { alternate ->
                        work.reset(if (alternate) modes.last() else modes.first())
                    }
                }
                when {
                    work.submission.pending -> RetryCard()
                    action == Mode.PLAN -> PlanArea(terminal, active, id, work)
                    action == Mode.HISTORY -> FreezeHistory(terminal, active, id, work)
                    work.editing -> EditSelected(terminal, active, id, work, freezing)
                    else -> SourcePicker(terminal, active, id, work)
                }
            }
        }
        if (work.dirty) {
            BottomAction {
                when {
                    work.submission.pending -> Primary("重试原提交", !terminal.busy, ::submit)
                    action != Mode.PLAN && !work.editing -> Primary("核对$label · 已选 $amount 条") {
                        work.editing = true
                    }
                    else -> Primary("确认$label · $amount 条", !terminal.busy &&
                        (if (freezing) work.remark.isNotBlank() else work.target != null)) {
                        confirm = true
                    }
                }
            }
        }
    }
    if (confirm) Confirm("核对${label}明细", if (freezing)
        "本次将立即冻结 $amount 条库存。解冻需由 Web 授权人员操作。"
    else "本次将把 $amount 条库存移至 ${work.target?.wareBinCode}，请核对实物托盘。", "确认$label",
        { confirm = false }, ::submit)
    if (discard) Confirm("放弃当前操作？", if (work.submission.pending)
        "提交结果尚未确认，请先核对业务记录，避免重新操作。" else "已选择的明细及输入会被清空。",
        "确认放弃", { discard = false }) {
        discard = false
        if (work.submission.pending) back() else work.reset(action)
    }
    if (work.options.isNotEmpty()) Choose("选择实际库位", work.options, { work.options = emptyList() },
        { it.wareBinCode }, { listOfNotNull(it.wareZoneName, it.wareBinName).joinToString(" · ") }) {
        work.options = emptyList()
        terminal.run { work.choose(it) }
    }
}

@Composable
private fun Target(terminal: Terminal, active: Session, warehouse: String, work: OperationWork) {
    Sheet {
        ScanField("扫描实际目标库位", 0, terminal.busy || work.options.isNotEmpty(), false) {
            terminal.run(scan = true) { work.scanTarget(active.api, warehouse, it) }
        }
        work.target?.let {
            BinLabel("目标库位", it.wareBinCode)
            it.wareZoneName?.let { name -> Hint(name) }
        }
    }
}

@Composable
private fun SourcePicker(terminal: Terminal, active: Session, warehouse: String, work: OperationWork) {
    fun query(code: String?, page: Int = 1) {
        terminal.run(scan = code != null) { work.inventory(active.api, warehouse, code, page) }
    }
    ScanField("扫描库位、商品或实物托盘", 0, terminal.busy, false) { query(it) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        TextButton({ query(null) }) { Text("已上架库存") }
        work.source?.let { source ->
            TextButton({
                source.items.filter { it.free.signum() > 0 }.forEach(work::add)
            }, enabled = source.items.any { it.free.signum() > 0 }) { Text("选本页可操作项") }
        }
    }
    val page = work.source ?: return
    if (page.items.isEmpty()) EmptyResult("未找到匹配库存，请核对仓库和条码", search = true)
    else Hint("${work.code ?: "全部"} · 共 ${page.total} 条，已选 ${work.selected.size} 条")
    for (row in page.items) {
        val selected = work.selected.find { it.stock.stockItemId == row.stockItemId }
        Sheet {
            SelectLine(row.skuName, selected != null, row.free.signum() > 0 || selected != null) {
                if (selected == null) work.add(row) else work.selected.remove(selected)
            }
            Hint("${row.skuCode} · ${row.shipperName.orEmpty()} · ${row.qcStatus.qualityName()}")
            Fact("库位 / 托盘", "${row.wareBinCode} / ${row.palletNo ?: "散放"}")
            Fact("批次 / 来源", "${row.batchNo ?: "—"} / ${row.locinJobNo ?: row.locnerCountNo ?: row.stockOriginId.orEmpty()}")
            Fact("可操作量", "${row.free.display()} ${row.qtyUnitName ?: row.qtyUnit.orEmpty()}")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (row.palletNo != null) TextButton({
                    terminal.run { work.selectWhole(active.api, warehouse, pallet = row.palletNo) }
                }) { Text("选择整托") }
                if (row.wareBinId != null) TextButton({
                    terminal.run { work.selectWhole(active.api, warehouse, bin = row.wareBinId) }
                }) { Text("选择整个库位") }
            }
        }
    }
    Pager(page.total, work.page, 10) { query(work.code, it) }
}

@Composable
private fun SelectLine(title: String, selected: Boolean, enabled: Boolean = true, toggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().toggleable(selected, enabled, Role.Checkbox) { toggle() }
        .heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        SectionTitle(title, Modifier.weight(1f))
        Checkbox(selected, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
private fun EditSelected(terminal: Terminal, active: Session, warehouse: String, work: OperationWork, freezing: Boolean) {
    var reasonOpen by remember { mutableStateOf(false) }
    if (freezing) Sheet {
        MenuRow(Icons.Rounded.Lock, "冻结原因", reasons[work.reason], { reasonOpen = true })
        Field("原因说明", work.remark, { work.remark = it }, placeholder = "必填，请说明现场情况")
        Hint("解冻需由 Web 授权人员按原冻结单处理。")
    } else {
        Target(terminal, active, warehouse, work)
        Hint("拆托移动时请更换托盘号或清空散放，整托移动需选齐托盘内所有库存。")
    }
    var selectedPage by remember { mutableIntStateOf(1) }
    val start = (selectedPage - 1) * 10
    Pager(work.selected.size.toLong(), selectedPage, 10) { selectedPage = it }
    work.selected.drop(start).take(10).forEachIndexed { offset, entry ->
        val index = start + offset
        val row = entry.stock
        key(row.stockItemId) {
            Sheet {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle(row.skuName, Modifier.weight(1f))
                    TextButton({
                        work.selected.removeAt(index)
                        if (selectedPage > 1 && start >= work.selected.size) selectedPage--
                        if (work.selected.isEmpty()) work.editing = false
                    }) { Text("移除") }
                }
                Hint("${row.skuCode} · ${row.shipperName.orEmpty()} · ${row.qcStatus.qualityName()}")
                Fact("来源", "${row.wareBinCode} / ${row.palletNo ?: "散放"} · 批次 ${row.batchNo ?: "—"}")
                BatchAmounts("可操作", row.free, entry.qty, row.qtyUnitName ?: row.qtyUnit)
                Field(if (freezing) "冻结数量" else "移仓数量", entry.qty,
                    { work.selected[index] = entry.copy(qty = it) }, numeric = true)
                val qty = entry.qty.toBigDecimalOrNull()
                if (qty != null && row.stockPiece != null && qty <= row.free) {
                    Fact("折合件数", "${row.stockPiece.proportion(qty, row.stockQty).display()} ${row.pieceUnitName.orEmpty()}")
                }
                if (!freezing) Field("目标托盘", entry.pallet,
                    { work.selected[index] = entry.copy(pallet = it) }, placeholder = "留空散放")
            }
        }
    }
    if (!freezing) Sheet {
        Field("备注", work.remark, { work.remark = it }, placeholder = "补充操作说明")
    }
    if (reasonOpen) Choose("冻结原因", reasons.keys.toList(), { reasonOpen = false },
        { reasons.getValue(it) }, { "" }, selected = work.reason) {
        work.reason = it
        reasonOpen = false
    }
}

@Composable
private fun PlanArea(terminal: Terminal, active: Session, id: String, work: OperationWork) {
    val plan = work.plan
    if (plan == null) {
        Documents<Move>(terminal, "移仓", { key, page ->
            active.api.plans(id, key, page, 10).requireData()
        }) { item ->
            MenuRow(Icons.Rounded.SwapHoriz, item.locnerMoveNo,
                if (item.locnerMoveStatus == 50) "部分移仓" else "待执行", {
                    terminal.run { work.plan = active.api.move(id, item.locnerMoveId).requireData() }
                })
        }
        return
    }
    SectionTitle(plan.locnerMoveNo)
    plan.remark?.let { Hint(it) }
    val lines = plan.items.orEmpty().filter { it.remaining.signum() > 0 }
    val execute = active.context.allows("Move", "Execute") && active.context.allows("Common", "Bin")
    if (lines.isEmpty()) EmptyResult("此单已无待执行明细")
    else if (execute) {
        Target(terminal, active, id, work)
        val target = work.target
        if (target != null) TextButton({
            lines.filter { it.targetWareBinId == target.wareBinId }.forEach {
                work.quantities[it.locnerMoveItemId] = it.remaining.display()
            }
        }) { Text("选中此目标库位的全部待移明细") }
    } else Hint("当前身份仅可查看计划")
    var linesPage by remember { mutableIntStateOf(1) }
    Pager(lines.size.toLong(), linesPage, 10) { linesPage = it }
    lines.drop((linesPage - 1) * 10).take(10).forEach { item ->
        val lineId = item.locnerMoveItemId
        val qty = work.quantities[lineId]
        Sheet {
            if (execute) SelectLine(item.skuName, qty != null,
                qty != null || work.target == null || item.targetWareBinId == work.target?.wareBinId) {
                if (qty == null) work.quantities[lineId] = item.remaining.display() else work.quantities.remove(lineId)
            } else SectionTitle(item.skuName)
            Hint("${item.skuCode} · ${item.shipperName.orEmpty()} · ${item.qcStatus.qualityName()} · 批次 ${item.batchNo ?: "—"}")
            Fact("来源", "${item.sourceWareBinCode} / ${item.sourcePalletNo ?: "散放"}")
            Fact("目标", "${item.targetWareBinCode} / ${item.targetPalletNo ?: "散放"}")
            if (qty == null) Fact("待移数量", "${item.remaining.display()} ${item.qtyUnit.orEmpty()}")
            else {
                BatchAmounts("待移", item.remaining, qty, item.qtyUnit)
                Field("本次移仓", qty, { work.quantities[lineId] = it }, numeric = true)
            }
        }
    }
}

@Composable
private fun FreezeHistory(terminal: Terminal, active: Session, id: String, work: OperationWork) {
    val record = work.frozen
    if (record == null) {
        Documents<Frozen>(terminal, "冻结", { key, page ->
            active.api.frozenRecords(id, key, page, 10).requireData()
        }) { item ->
            val description = (reasons[item.locnerFrozenType] ?: "盘点") + " · " + when (item.locnerFrozenStatus) {
                50 -> "已冻结"
                80 -> "部分解冻"
                100 -> "已解冻"
                -100 -> "作废"
                else -> "暂存"
            }
            if (active.context.allows("Frozen", "GetById")) {
                MenuRow(Icons.Rounded.Lock, item.locnerFrozenNo, description, {
                    terminal.run { work.frozen = active.api.frozen(id, item.locnerFrozenId).requireData() }
                })
            } else {
                SectionTitle(item.locnerFrozenNo)
                Hint(description)
            }
        }
        return
    }
    SectionTitle(record.locnerFrozenNo)
    Hint("${reasons[record.locnerFrozenType] ?: "盘点"}冻结  ·  ${record.remark.orEmpty()}")
    val rows = record.items.orEmpty()
    var page by remember(record.locnerFrozenId) { mutableIntStateOf(1) }
    Pager(rows.size.toLong(), page, 10) { page = it }
    for (row in rows.drop((page - 1) * 10).take(10)) Sheet {
        SectionTitle(row.skuName)
        Hint("${row.skuCode} · ${row.shipperName.orEmpty()} · ${row.qcStatus.qualityName()}")
        Fact("库位 / 托盘", "${row.wareBinCode} / ${row.palletNo ?: "散放"}")
        Fact("冻结数量", "${row.frozenQty.display()} ${row.qtyUnit.orEmpty()}")
        Fact("剩余冻结", (row.frozenQty - (row.unfrozenQty ?: BigDecimal.ZERO)).display())
    }
}

@Composable
private fun <T> Documents(
    terminal: Terminal, name: String, load: suspend (String?, Int) -> ResultPage<T>, row: @Composable (T) -> Unit
) {
    var keyword by remember { mutableStateOf<String?>(null) }
    var page by remember { mutableIntStateOf(1) }
    var current by remember { mutableStateOf<ResultPage<T>?>(null) }
    fun search(key: String?, number: Int) {
        terminal.run(scan = key != null) {
            current = load(key, number)
            keyword = key
            page = number
        }
    }
    ScanField("扫描或输入${name}单号", 0, terminal.busy, false) { search(it, 1) }
    Primary(if (name == "移仓") "查看待执行计划" else "查看全部冻结记录") { search(null, 1) }
    current?.let {
        Sheet {
            if (it.items.isEmpty()) EmptyResult("没有匹配的单据", search = true)
            it.items.forEach { item ->
                row(item)
                HorizontalDivider(color = Edge)
            }
            Pager(it.total, page, 10) { next -> search(keyword, next) }
        }
    }
}
