package com.joeableframework.ecwms.pda.modules.query

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.joeableframework.ecwms.pda.common.scanner.ScanField
import com.joeableframework.ecwms.pda.common.session.Session
import com.joeableframework.ecwms.pda.common.session.Terminal
import com.joeableframework.ecwms.pda.common.ui.*
import com.joeableframework.ecwms.pda.modules.locin.display
import com.joeableframework.ecwms.pda.modules.locin.qualityName
import com.joeableframework.ecwms.pda.modules.workbench.WorkTile

@Composable
fun QueryScreen(terminal: Terminal, active: Session, back: () -> Unit) {
    val warehouse = terminal.warehouse ?: return
    val id = warehouse.warehouseId
    val api = active.api
    val work = viewModel<QueryWork>()
    val request = work.search
    val scroll = rememberScrollState()
    var retry by remember(request) { mutableStateOf<Pair<Search, Int>?>(null) }
    fun search(next: Search, number: Int = 1) {
        terminal.run {
            retry = next to number
            work.lookup(api, id, next, number)
            retry = null
            scroll.scrollTo(0)
        }
    }
    fun leave() {
        if (request == null) back() else terminal.run { work.up(api, id) }
    }
    BackHandler { leave() }
    Column {
        Header(request?.kind?.title ?: "综合查询", ::leave) {
            if (request != null) IconButton({ search(retry?.first ?: request, retry?.second ?: work.page) }) {
                Icon(Icons.Rounded.Refresh, "刷新")
            }
        }
        Contents(scroll = scroll) {
            Hint("当前仓库  ·  ${warehouse.warehouseName}")
            if (request == null) {
                if (active.context.allows("Query", "Scan")) {
                    ScanField("扫描商品、库位或托盘", 0, terminal.busy || work.matches.isNotEmpty(), false) {
                        terminal.run(scan = true) { work.scan(api, id, it, active.context) }
                    }
                    Hint("扫描后按编码精确查找，重码时请核对资料类型与委托人。")
                }
                SectionTitle("快捷查询")
                Lookup.entries.filter { active.context.allows("Query", it.permission) }.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEach { type ->
                            val (icon, color) = when (type) {
                                Lookup.STOCK -> Icons.Rounded.Inventory2 to Blue
                                Lookup.SKU -> Icons.Rounded.QrCode to Green
                                Lookup.BIN -> Icons.Rounded.Warehouse to Orange
                                Lookup.PALLET -> Icons.Rounded.Layers to Color(0xff7845c8)
                            }
                            WorkTile(type.title, icon, color, when (type) {
                                Lookup.STOCK -> "余额与来源"
                                Lookup.SKU -> "包装与条码"
                                Lookup.BIN -> "属性与容量"
                                Lookup.PALLET -> "位置与明细"
                            }, true) { work.select(type) }
                        }
                    }
                }
            } else {
                val result = work.rows
                ScanField(when (request.kind) {
                    Lookup.STOCK -> "商品、库位或托盘"
                    Lookup.SKU -> "商品名称、编码或条码"
                    Lookup.BIN -> "库位名称、编码或条码"
                    Lookup.PALLET -> "实物托盘号"
                }, 0, terminal.busy, false) { search(Search(request.kind, it)) }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    val current = retry?.first ?: request
                    val key = current.hit?.code ?: current.keyword
                    Hint(key.ifEmpty { "支持扫码、手工搜索或查看全部" }, Modifier.weight(1f))
                    TextButton({ search(Search(request.kind)) }) { Text("查看全部") }
                }
                if (result == null && !terminal.busy) retry?.let { (query, page) ->
                    Sheet {
                        EmptyResult("未能加载查询结果", icon = Icons.Rounded.CloudOff)
                        OutlinedButton({ search(query, page) }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Icon(Icons.Rounded.Refresh, null)
                            Text("重新查询")
                        }
                    }
                }
                if (result != null) {
                    if (result.items.isEmpty()) EmptyResult("没有符合条件的资料", search = true)
                    else Hint("共 ${result.total} 条  ·  第 ${work.page} 页")
                    val drill: ((Hit) -> Unit)? = if (active.context.allows("Query", "Stock")) { hit ->
                        terminal.run { work.drillDown(api, id, hit); scroll.scrollTo(0) }
                    } else null
                    result.items.forEach { row ->
                        when (row) {
                            is Stock -> StockCard(row)
                            is Product -> ProductCard(row, drill)
                            is Position -> PositionCard(row, drill)
                        }
                    }
                    Pager(result.total, work.page, work.pageSize) { search(request, it) }
                }
            }
        }
    }
    if (work.matches.isNotEmpty()) Choose("识别到多条资料", work.matches, { work.matches = emptyList() },
        { "${Lookup.valueOf(it.kind).title.take(2)}  ·  ${it.code}" },
        { listOfNotNull(it.name, it.entrusterName).joinToString(" · ") }) {
        terminal.run { work.resolve(api, id, it, active.context) }
    }
}

@Composable
private fun StockCard(row: Stock) {
    var expanded by remember(row.stockItemId, row.version) { mutableStateOf(false) }
    val unit = row.qtyUnitName ?: row.qtyUnit.orEmpty()
    Sheet {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle(row.skuName, Modifier.weight(1f))
            Pill(row.qcStatus.qualityName(), if (row.qcStatus == "DEFECTIVE") Orange else Green)
        }
        Hint(listOfNotNull(row.skuCode, row.entrusterName,
            row.shipperName?.takeIf { it != row.entrusterName }?.let { "货主 $it" }).joinToString(" · "))
        BinLabel("库位", row.wareBinCode ?: "—")
        Row(Modifier.fillMaxWidth()) {
            Measure("在库 $unit", row.stockQty.display(), Blue)
            Measure("可用 $unit", row.availableQty?.display() ?: "—", Green)
            Measure("冻结 $unit", row.frozenQty.display(), if (row.frozenQty.signum() == 0) Muted else Orange)
        }
        Fact("托盘", row.palletNo ?: "散放")
        Fact("批次 / 效期", "${row.batchNo ?: "—"} / ${row.expiryDate ?: "—"}")
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (row.stockStage == "RECEIVING") Pill("待上架", Orange)
            if (row.stockStage == "REVIEW") Pill("复核区", Orange)
            Spacer(Modifier.weight(1f))
            TextButton({ expanded = !expanded }) {
                Text(if (expanded) "收起详情" else "占用与来源")
                Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
            }
        }
        if (!expanded) return@Sheet
        HorizontalDivider(color = Edge)
        Fact("移仓 / 出库", "${row.moveUsedQty?.display() ?: "0"} / ${row.locoutUsedQty?.display() ?: "0"} $unit")
        row.stockPiece?.let { Fact("包装件数", "${it.display()} ${row.pieceUnitName.orEmpty()}  ${row.packName.orEmpty()}") }
        Fact("库存来源", row.locinJobNo ?: row.locnerCountNo ?: row.stockOriginId.orEmpty())
        row.receiveTime?.let { Hint(it) }
    }
}

@Composable
private fun ProductCard(row: Product, drill: ((Hit) -> Unit)?) {
    Sheet {
        SectionTitle(row.skuName)
        Hint("${row.skuCode} · ${row.entrusterName.orEmpty()}")
        row.customerSkuCode?.let { Fact("客户编码", it) }
        Fact("规格型号", listOfNotNull(row.skuSpec, row.skuModel).joinToString(" · "))
        Fact("主单位", row.qtyUnit.orEmpty())
        for (pack in row.packs.orEmpty()) {
            HorizontalDivider(color = Edge)
            val level = when (pack.packLevel) {
                "MAIN" -> "主单位"
                "INNER" -> "内包装"
                "OUTER" -> "外包装"
                "PALLET" -> "托盘"
                else -> pack.packLevel.orEmpty()
            }
            Hint("${pack.packName.orEmpty()} · $level  ${pack.barcode.orEmpty()}")
            pack.ratio?.let { Text("1 ${pack.unit.orEmpty()} = ${it.display()} ${row.qtyUnit.orEmpty()}") }
        }
        if (drill != null) TextButton({ drill(Hit("SKU", row.skuId, row.skuCode, row.skuName, row.entrusterName)) }) {
            Text("查看商品库存")
        }
    }
}

private val zoneNames = mapOf(
    "RECEIVING" to "收货区", "INSPECTION" to "质检区", "QUARANTINE" to "隔离区", "STORAGE" to "存储区",
    "PICKING" to "拣货区", "REVIEW" to "复核区", "SHIPPING" to "发货区", "RETURN" to "退货区",
    "DEFECTIVE" to "不良品区", "STAGING" to "暂存区", "CROSSDOCK" to "越库区", "PACKING" to "包装区"
)
private val dimensions = mapOf(
    "QUANTITY" to "数量", "AREA" to "面积", "VOLUME" to "体积", "GROSS" to "毛重", "PALLET" to "托盘"
)

@Composable
private fun PositionCard(row: Position, drill: ((Hit) -> Unit)?) {
    Sheet {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle(row.wareBinCode, Modifier.weight(1f))
            if (row.enabled) Pill("启用", Green) else Pill("停用", Orange)
        }
        Hint(listOfNotNull(row.wareBinName, row.barcode).distinct().joinToString(" · "))
        Fact("所属库区", listOfNotNull(row.wareZoneName, zoneNames[row.wareZoneType],
            when (row.wareZoneMode) { "BONDED" -> "保税"; "GENERAL" -> "普通"; else -> null }).joinToString(" · "))
        if (!row.limits.isNullOrEmpty()) {
            HorizontalDivider(color = Edge)
            Hint("容量             已用 / 计划 / 剩余 / 上限")
            for (limit in row.limits) {
                val remaining = if (limit.maximum == null) "不限" else limit.remaining?.display() ?: "缺资料"
                Fact("${dimensions[limit.dimension] ?: limit.dimension} ${limit.unit.orEmpty()}",
                    listOf(limit.actual?.display() ?: "—", limit.planned?.display() ?: "—", remaining,
                        limit.maximum?.display() ?: "不限").joinToString(" / "))
            }
        }
        if (drill != null) TextButton({ drill(Hit("BIN", row.wareBinId, row.wareBinCode, row.wareBinName, null)) }) {
            Text("查看库位库存")
        }
    }
}
