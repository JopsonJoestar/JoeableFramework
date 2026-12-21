package com.joeableframework.ecwms.pda.modules.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.joeableframework.ecwms.pda.BuildConfig
import com.joeableframework.ecwms.pda.R
import com.joeableframework.ecwms.pda.common.session.Terminal
import com.joeableframework.ecwms.pda.common.storage.TerminalSettings
import com.joeableframework.ecwms.pda.common.ui.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoginScreen(terminal: Terminal, options: TerminalSettings, server: () -> Unit) {
    var username by rememberSaveable(options.server) { mutableStateOf(options.account) }
    var password by remember { mutableStateOf("") }
    var rememberAccount by rememberSaveable { mutableStateOf(options.account.isNotEmpty()) }
    val focus = LocalFocusManager.current
    var attempted by remember { mutableStateOf(false) }
    val submit = {
        attempted = true
        focus.clearFocus()
        if (username.isNotBlank() && password.isNotEmpty()) terminal.signIn(username, password, rememberAccount)
    }

    Column(Modifier.fillMaxSize().background(Color.White)
        .verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Pale, Color(0xffd5ebff))))
            .padding(start = 18.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Brand(large = true)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = server) { Icon(Icons.Rounded.Settings, "服务器设置", tint = Ink) }
        }
        if (!WindowInsets.isImeVisible) {
            Image(painterResource(R.drawable.warehouse_depot), null,
                Modifier.fillMaxWidth().height(dimensionResource(R.dimen.login_banner_height)),
                contentScale = ContentScale.Crop, alignment = Alignment.BottomCenter)
        }
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("账号登录", Modifier.weight(1f), fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Ink)
                Hint("V${BuildConfig.VERSION_NAME}")
            }
            Field("用户账号", username, { username = it }, placeholder = "请输入账号",
                leading = Icons.Rounded.PersonOutline,
                error = if (attempted && username.isBlank()) "请输入账号" else null)
            Field("登录密码", password, { password = it }, password = true, placeholder = "请输入密码",
                leading = Icons.Rounded.Lock, error = if (attempted && password.isEmpty()) "请输入密码" else null, done = submit)
            Row(Modifier.toggleable(rememberAccount, role = Role.Checkbox) { rememberAccount = it }
                .heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(rememberAccount, null)
                Spacer(Modifier.width(8.dp))
                Text("记住账号", color = Muted)
            }
            if (options.server.isEmpty()) Primary("设置服务器", !terminal.busy, server)
            else Primary("登录", !terminal.busy, submit)
        }
    }

    terminal.selection?.let { result ->
        Choose("选择工作身份", result.rightsOptions.orEmpty(), terminal::cancelChoice,
            { it.sysRoleName }, { "${it.sysOrgName} · ${it.sysUserName}" }, choose = terminal::choose)
    }
}
