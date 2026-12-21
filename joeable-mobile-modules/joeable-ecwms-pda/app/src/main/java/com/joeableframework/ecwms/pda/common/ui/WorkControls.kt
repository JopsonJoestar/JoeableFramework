package com.joeableframework.ecwms.pda.common.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.joeableframework.ecwms.pda.modules.locin.display
import java.math.BigDecimal

@Composable
fun BottomAction(content: @Composable () -> Unit) {
    Surface(color = Color.White, shadowElevation = 2.dp) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp)) { content() }
    }
}

@Composable
fun RetryCard() {
    Sheet {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.CloudOff, null, tint = Orange)
            SectionTitle("提交结果待核对")
        }
        Hint("尚未收到明确答复。恢复连接后请先核对记录，必要时重试原提交。请勿重新录入。", color = Orange)
    }
}

@Composable
fun EmptyResult(message: String, search: Boolean = false,
                icon: ImageVector = if (search) Icons.Rounded.SearchOff else Icons.Rounded.Inbox) {
    Column(Modifier.fillMaxWidth().padding(vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, null,
            Modifier.background(Pale, RoundedCornerShape(20.dp)).padding(12.dp).size(34.dp), tint = Blue)
        Text(message, color = Muted, fontSize = 15.sp, textAlign = TextAlign.Center)
    }
}

@Composable
fun Modes(first: String, second: String, alternate: Boolean, enabled: Boolean = true,
          secondColor: Color = Blue, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().selectableGroup().clip(MaterialTheme.shapes.medium)
        .background(Color(0xffe3ebf8)).padding(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        listOf(first, second).forEachIndexed { i, text ->
            val active = alternate == (i == 1)
            val tint = if (i == 1) secondColor else Blue
            Row(Modifier.weight(1f).clip(MaterialTheme.shapes.small)
                .background(if (active) Color.White else Color.Transparent)
                .selectable(active, enabled, role = Role.Tab) { if (!active) change(i == 1) }
                .heightIn(min = 48.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center) {
                if (active) {
                    Icon(if (enabled) Icons.Rounded.Check else Icons.Rounded.Lock, null,
                        Modifier.size(16.dp), tint = tint)
                    Spacer(Modifier.width(4.dp))
                }
                Text(text, color = if (active) tint else Muted, fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
fun RowScope.Measure(label: String, value: String, color: Color = Ink) {
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
        Text(value, color = color, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            fontSize = if (value.length > 7) 16.sp else 22.sp)
    }
}

@Composable
fun BatchAmounts(label: String, pending: BigDecimal, entered: String, unit: String?) {
    val amount = entered.toBigDecimalOrNull()
    val left = amount?.let { pending - it }
    Row(Modifier.fillMaxWidth()) {
        Measure("$label ${unit.orEmpty()}", pending.display())
        Measure("本次", amount?.display() ?: "—", Blue)
        Measure("剩余", left?.display() ?: "—", if (left != null && left.signum() < 0) Orange else Green)
    }
}

@Composable
fun QuantityProgress(label: String, completed: BigDecimal, total: BigDecimal, unit: String?) {
    Fact(label, "${completed.display()} / ${total.display()} ${unit.orEmpty()}")
    if (total.signum() > 0) {
        LinearProgressIndicator(progress = { (completed.toDouble() / total.toDouble()).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp)),
            color = if (completed >= total) Green else Blue, trackColor = Pale)
    }
}

@Composable
fun BinLabel(title: String, code: String) {
    Row(Modifier.fillMaxWidth().background(Pale, MaterialTheme.shapes.small).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.LocationOn, null, Modifier.size(21.dp), tint = Blue)
        Text(title, Modifier.padding(horizontal = 5.dp), color = Muted, fontSize = 14.sp)
        Text(code, Modifier.weight(1f), fontSize = 25.sp, lineHeight = 30.sp, color = Blue,
            textAlign = TextAlign.End, fontWeight = FontWeight.Bold)
    }
}
