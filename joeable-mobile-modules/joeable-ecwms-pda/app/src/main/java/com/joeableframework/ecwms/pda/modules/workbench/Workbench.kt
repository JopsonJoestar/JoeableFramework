package com.joeableframework.ecwms.pda.modules.workbench

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.joeableframework.ecwms.pda.R
import com.joeableframework.ecwms.pda.common.session.Session
import com.joeableframework.ecwms.pda.common.session.Terminal
import com.joeableframework.ecwms.pda.common.ui.*
import com.joeableframework.ecwms.pda.modules.query.Lookup

@Composable
fun Workbench(terminal: Terminal, active: Session, open: (String) -> Unit) {
    val warehouse = terminal.warehouse
    var selecting by rememberSaveable { mutableStateOf(warehouse == null && active.warehouses.size > 1) }
    fun enter(route: String) {
        if (warehouse != null) open(route)
        else if (active.warehouses.isNotEmpty()) selecting = true
        else terminal.notify("当前身份没有可用仓库")
    }
    val user = active.identity
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(
        listOf(Color(0xffdfedff), Background, Background))).verticalScroll(rememberScrollState())
        .padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.fillMaxWidth()) {
            Image(painterResource(R.drawable.depot_outline), null, Modifier.align(Alignment.BottomEnd)
                .width(122.dp).height(74.dp).alpha(.42f), contentScale = ContentScale.Fit)
            Column {
                Brand()
                Row(Modifier.fillMaxWidth().clickable(enabled = active.warehouses.isNotEmpty()) { selecting = true }
                    .heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Warehouse, null, tint = Blue, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(warehouse?.warehouseName ?: if (active.warehouses.isEmpty()) "暂无授权仓库" else "请选择仓库",
                        Modifier.weight(1f, fill = false), color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    if (active.warehouses.isNotEmpty()) Icon(Icons.Rounded.ExpandMore, "切换仓库", tint = Ink)
                }
                Hint("${user.sysUserName}  ·  ${user.sysRoleName}" +
                    (warehouse?.let { "   |   ${it.warehouseCode}" } ?: ""), color = Ink)
            }
        }
        val inbound = listOfNotNull("收货".takeIf { active.receive }, "上架".takeIf { active.putaway })
        val outbound = listOfNotNull("拣货".takeIf { active.canPick }, "复核".takeIf { active.canReview },
            "装车".takeIf { active.canLoad })
        val actions = listOfNotNull("移仓".takeIf { active.canPlan || active.canInstant },
            "盘点".takeIf { active.canCount }, "冻结".takeIf { active.canFreeze || active.canViewFrozen })
        val queries = Lookup.entries.filter { active.context.allows("Query", it.permission) }
        val queryHint = when {
            active.context.allows("Query", "Scan") -> "扫码 · 快捷查询"
            queries.size == 1 -> queries.single().title
            else -> "快捷查询"
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            WorkTile("入库作业", null, Blue, inbound.joinToString(" · "), inbound.isNotEmpty(), R.drawable.dock_in) { enter("inbound") }
            WorkTile("出库作业", null, Blue, outbound.joinToString(" · "), outbound.isNotEmpty(), R.drawable.dock_out) { enter("outbound") }
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            WorkTile("库内作业", null, Blue, actions.joinToString(" · "), actions.isNotEmpty(), R.drawable.forklift) { enter("internal") }
            WorkTile("综合查询", null, Blue, queryHint, queries.isNotEmpty(), R.drawable.stock_search) { enter("query") }
        }
    }
    if (selecting) Choose("选择当前仓库", active.warehouses, { selecting = false },
        { it.warehouseName }, { it.warehouseCode }, selected = warehouse) {
        selecting = false
        terminal.select(it)
    }
}

@Composable
internal fun RowScope.WorkTile(
    label: String, icon: ImageVector?, color: Color, detail: String,
    available: Boolean, illustration: Int? = null, open: () -> Unit
) {
    Surface(onClick = open, enabled = available, modifier = Modifier.weight(1f)
        .then(if (illustration == null) Modifier else Modifier.fillMaxHeight()).alpha(if (available) 1f else .58f),
        shape = RoundedCornerShape(15.dp), color = Color.White,
        border = BorderStroke(1.dp, Color(0xffd3e1f2))) {
        Column(Modifier.padding(horizontal = 6.dp, vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) {
            if (illustration != null) {
                Image(painterResource(illustration), null,
                    Modifier.height(dimensionResource(R.dimen.workbench_illustration_height)).fillMaxWidth(.9f),
                    contentScale = ContentScale.Fit)
            } else if (icon != null) {
                Icon(icon, null, Modifier.background(color.copy(alpha = .1f), RoundedCornerShape(12.dp))
                    .padding(10.dp).size(26.dp), tint = color)
            }
            Text(label, fontSize = if (illustration == null) 16.sp else 18.sp,
                color = Ink, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(if (available) detail else "暂无权限", color = Muted, textAlign = TextAlign.Center,
                fontSize = 12.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
fun InternalMenu(terminal: Terminal, active: Session, back: () -> Unit, open: (String) -> Unit) {
    Column {
        Header("库内作业", back)
        Contents {
            SectionTitle(terminal.warehouse?.warehouseName.orEmpty())
            if (active.canPlan || active.canInstant) Sheet {
                MenuRow(Icons.Rounded.SwapHoriz, "库存移仓",
                    listOfNotNull("计划移仓".takeIf { active.canPlan }, "即时移仓".takeIf { active.canInstant })
                        .joinToString(" · "), { open("move") })
            }
            if (active.canCount) Sheet {
                MenuRow(Icons.AutoMirrored.Rounded.FactCheck, "库存盘点", "明盘、盲盘及差异复盘", { open("count") })
            }
            if (active.canFreeze || active.canViewFrozen) Sheet {
                MenuRow(Icons.Rounded.Lock, "库存冻结",
                    if (active.canFreeze) "按商品、托盘或库位冻结" else "查询冻结记录", { open("frozen") })
            }
        }
    }
}

@Composable
fun OutboundMenu(terminal: Terminal, active: Session, back: () -> Unit, open: (String) -> Unit) {
    Column {
        Header("出库作业", back)
        Contents {
            SectionTitle(terminal.warehouse?.warehouseName.orEmpty())
            if (active.canPick) Sheet {
                MenuRow(Icons.Rounded.Outbox, "拣货作业", "按单拣货、波次合拣", { open("pick") })
            }
            if (active.canReview) Sheet {
                MenuRow(Icons.Rounded.Inventory, "打包复核", "按作业分货，逐件或按包装扫码", { open("review") })
            }
            if (active.canLoad) Sheet {
                MenuRow(Icons.Rounded.LocalShipping, "装车出库", "整单装车、按复核明细分批装车", { open("load") })
            }
        }
    }
}

@Composable
fun InboundMenu(terminal: Terminal, active: Session, back: () -> Unit, open: (Boolean) -> Unit) {
    Column {
        Header("入库作业", back)
        Contents {
            SectionTitle(terminal.warehouse?.warehouseName.orEmpty())
            if (active.receive) Sheet {
                MenuRow(Icons.Rounded.MoveToInbox, "入库收货", "按商品或托盘扫码，登记正品与残次品", { open(true) })
            }
            if (active.putaway) Sheet {
                MenuRow(Icons.Rounded.Inventory2, "入库上架", "扫描待上架货物，核对实际库位", { open(false) })
            }
        }
    }
}
