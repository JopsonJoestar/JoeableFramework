package com.joeableframework.ecwms.pda.common.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.joeableframework.ecwms.pda.R

val Blue = Color(0xff1659df)
val Ink = Color(0xff14243d)
val Muted = Color(0xff586b84)
val Background = Color(0xfff2f5fa)
val Edge = Color(0xffdce4ef)
val Pale = Color(0xffe8f0ff)
val Green = Color(0xff04795c)
val Orange = Color(0xffbc4f0a)

@Composable
fun TerminalTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = lightColorScheme(
        primary = Blue,
        background = Background,
        onBackground = Ink,
        surface = Color.White,
        onSurface = Ink,
        onSurfaceVariant = Muted,
        outline = Color(0xffaabbd1),
        outlineVariant = Edge,
        surfaceContainerLow = Color.White,
        surfaceContainerHigh = Color.White,
        surfaceContainer = Background,
        error = Color(0xffbc2832),
        onPrimary = Color.White,
        onPrimaryContainer = Blue,
        secondary = Blue,
        secondaryContainer = Pale,
        onSecondaryContainer = Blue,
        primaryContainer = Pale
    ), shapes = Shapes(
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(12.dp),
        large = RoundedCornerShape(16.dp),
        extraLarge = RoundedCornerShape(20.dp)
    ), content = content)
}

@Composable
fun Header(title: String, back: (() -> Unit)? = null, subtitle: String? = null, action: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().background(Color.White).padding(end = 8.dp).heightIn(min = 50.dp),
        verticalAlignment = Alignment.CenterVertically) {
        if (back != null) {
            IconButton(onClick = back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回") }
        } else {
            Spacer(Modifier.width(18.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 19.sp, color = Ink, fontWeight = FontWeight.Bold)
            if (subtitle != null) Hint(subtitle)
        }
        action()
    }
    HorizontalDivider(color = Edge)
}

@Composable
fun Brand(large: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(painterResource(R.drawable.joe), null, Modifier.size(if (large) 38.dp else 28.dp), tint = Blue)
        Text("ECWMS", color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = if (large) 27.sp else 21.sp, letterSpacing = 1.sp)
    }
}

@Composable
fun Sheet(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, border = BorderStroke(1.dp, Edge)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp), content = content)
    }
}

@Composable
fun Contents(modifier: Modifier = Modifier, scroll: ScrollState = rememberScrollState(), content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().verticalScroll(scroll).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

@Composable
fun SectionTitle(label: String, modifier: Modifier = Modifier) {
    Text(label, modifier, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
}

@Composable
fun Hint(text: String, modifier: Modifier = Modifier, color: Color = Muted) {
    Text(text, modifier, fontSize = 13.sp, color = color, lineHeight = 19.sp)
}

@Composable
fun Fact(name: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.width(79.dp), fontSize = 14.sp, color = Muted)
        Text(value.ifEmpty { "—" }, Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun Pill(text: String, color: Color = Blue) {
    Text(text, Modifier.background(color.copy(alpha = .09f), CircleShape).padding(horizontal = 10.dp, vertical = 5.dp),
        fontSize = 13.sp, lineHeight = 16.sp, color = color, fontWeight = FontWeight.Medium)
}

@Composable
fun MenuRow(
    icon: ImageVector, label: String, detail: String? = null, onClick: () -> Unit,
    suffix: @Composable () -> Unit = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Muted) }
) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 50.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.background(Pale, RoundedCornerShape(10.dp)).padding(7.dp).size(22.dp), tint = Blue)
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall,
                color = Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        suffix()
    }
}

@Composable
fun Primary(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = MaterialTheme.shapes.medium) {
        Text(label, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun Field(
    label: String,
    value: String,
    change: (String) -> Unit,
    modifier: Modifier = Modifier,
    numeric: Boolean = false,
    password: Boolean = false,
    enabled: Boolean = true,
    placeholder: String = "",
    leading: ImageVector? = null,
    error: String? = null,
    done: (() -> Unit)? = null
) {
    var revealed by remember { mutableStateOf(false) }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (leading == null) Text(label, Modifier.width(76.dp), fontSize = 14.sp, color = Muted)
        OutlinedTextField(
            value, { input ->
                if (!numeric || input.length <= 20 && input.matches(Regex("\\d*\\.?\\d*"))) change(input)
            }, Modifier.weight(1f).semantics { contentDescription = label }, enabled = enabled, singleLine = true,
            textStyle = if (numeric) MaterialTheme.typography.titleMedium.copy(
                color = if (enabled) Blue else Muted, fontSize = 18.sp, fontWeight = FontWeight.Bold
            ) else MaterialTheme.typography.bodyLarge,
            colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color.White,
                focusedContainerColor = Color.White, unfocusedBorderColor = Color(0xffbfcee1)),
            leadingIcon = leading?.let { icon -> { Icon(icon, null, tint = Muted) } },
            isError = error != null,
            supportingText = error?.let { message -> { Text(message) } },
            shape = RoundedCornerShape(12.dp),
            placeholder = { Text(placeholder, fontSize = 14.sp, color = Muted) },
            keyboardOptions = KeyboardOptions(
                keyboardType = when {
                    password -> KeyboardType.Password
                    numeric -> KeyboardType.Decimal
                    else -> KeyboardType.Text
                },
                imeAction = if (done == null) ImeAction.Next else ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { done?.invoke() }),
            visualTransformation = if (password && !revealed) PasswordVisualTransformation() else VisualTransformation.None,
            trailingIcon = if (password) ({
                IconButton(onClick = { revealed = !revealed }) {
                    Icon(if (revealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        if (revealed) "隐藏密码" else "显示密码")
                }
            }) else null
        )
    }
}

@Composable
fun Confirm(title: String, text: String, confirm: String, dismiss: () -> Unit, action: () -> Unit) {
    AlertDialog(onDismissRequest = dismiss, containerColor = Color.White,
        title = { SectionTitle(title) }, text = { Text(text, color = Ink) },
        dismissButton = { TextButton(onClick = dismiss) { Text("取消") } },
        confirmButton = { Button(onClick = action, modifier = Modifier.heightIn(min = 52.dp)) { Text(confirm) } })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> Choose(title: String, options: List<T>, dismiss: () -> Unit, label: (T) -> String,
               detail: (T) -> String, selected: T? = null, choose: (T) -> Unit) {
    ModalBottomSheet(onDismissRequest = dismiss, containerColor = Color.White,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            SectionTitle(title, Modifier.weight(1f))
            TextButton(onClick = dismiss) { Text("取消") }
        }
        LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false)) {
            items(options) { option ->
                val current = option == selected
                Row(Modifier.fillMaxWidth().background(if (current) Pale else Color.White)
                    .clickable { choose(option) }.heightIn(min = 56.dp).padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        SectionTitle(label(option))
                        detail(option).takeIf { it.isNotEmpty() }?.let { Hint(it) }
                    }
                    if (current) Icon(Icons.Rounded.CheckCircle, "当前选中", tint = Blue)
                    else Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Muted)
                }
                HorizontalDivider(color = Edge)
            }
        }
    }
}
