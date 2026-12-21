package com.joeableframework.ecwms.pda.modules.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.joeableframework.ecwms.pda.BuildConfig
import com.joeableframework.ecwms.pda.common.network.WebsiteClient
import com.joeableframework.ecwms.pda.common.session.Terminal
import com.joeableframework.ecwms.pda.common.storage.Preferences.Toggle
import com.joeableframework.ecwms.pda.common.storage.TerminalSettings
import com.joeableframework.ecwms.pda.common.ui.*

@Composable
fun SettingsScreen(terminal: Terminal, settings: TerminalSettings, server: () -> Unit) {
    Column {
        Header("设置")
        Contents {
            SectionTitle("系统设置")
            Sheet {
                MenuRow(Icons.Rounded.Dns, "服务器地址", settings.server, server)
                HorizontalDivider(color = Edge)
                MenuRow(Icons.Rounded.NetworkCheck, "连接测试", onClick = { terminal.test(settings.server) })
            }
            SectionTitle("扫码设置")
            Sheet {
                for ((option, title, checked) in listOf(
                    Triple(Toggle.SUCCESS, "扫码成功提示音", settings.successSound),
                    Triple(Toggle.FAILURE, "扫码失败提示音", settings.failureSound),
                    Triple(Toggle.HAPTICS, "振动反馈", settings.haptics),
                    Triple(Toggle.CONTINUOUS, "连续扫码", settings.continuous)
                )) {
                    val icon = when (option) {
                        Toggle.SUCCESS -> Icons.Rounded.NotificationsActive
                        Toggle.FAILURE -> Icons.Rounded.NotificationImportant
                        Toggle.HAPTICS -> Icons.Rounded.Vibration
                        Toggle.CONTINUOUS -> Icons.Rounded.QrCodeScanner
                    }
                    Row(Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch) { terminal.toggle(option, it) }
                        .heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(icon, null, Modifier.size(22.dp), tint = if (checked) Blue else Muted)
                        Text(title, Modifier.weight(1f))
                        Switch(checked, onCheckedChange = null)
                    }
                }
            }
            SectionTitle("应用信息")
            Sheet {
                Fact("关于应用", "ECWMS  V${BuildConfig.VERSION_NAME}")
                Hint("Joeable Framework · 仓储管理系统")
            }
        }
    }
}

@Composable
fun ServerScreen(terminal: Terminal, settings: TerminalSettings, back: () -> Unit) {
    var address by rememberSaveable { mutableStateOf(settings.server) }
    var confirm by rememberSaveable { mutableStateOf(false) }
    Column {
        Header("服务器设置", back)
        Contents {
            Sheet {
                SectionTitle("ECWMS 服务地址")
                Field("服务器地址", address, { address = it }, placeholder = "https://example.org/",
                    leading = Icons.Rounded.Dns)
                Hint("请填写包含协议和端口的服务根地址。修改服务器后需要重新登录。")
                if (BuildConfig.DEBUG && address.startsWith("http://")) {
                    Hint("HTTP 仅供本地隔离测试，请勿用于正式环境。", color = Orange)
                }
                OutlinedButton({ terminal.test(address) }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("连接测试")
                }
                Primary("保存", address.isNotBlank()) {
                    val normalized = runCatching { WebsiteClient.normalize(address) }.getOrElse {
                        terminal.notify(it.message ?: "服务地址不正确")
                        return@Primary
                    }
                    if (terminal.session != null && normalized != settings.server) confirm = true
                    else terminal.saveServer(normalized, back)
                }
            }
        }
    }
    if (confirm) Confirm("切换服务器", "切换后将退出当前工作身份，确实要保存吗？", "切换", { confirm = false }) {
        confirm = false
        terminal.saveServer(address) { }
    }
}
