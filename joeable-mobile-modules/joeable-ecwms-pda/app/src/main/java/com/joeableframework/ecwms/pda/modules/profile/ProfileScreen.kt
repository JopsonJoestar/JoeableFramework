package com.joeableframework.ecwms.pda.modules.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.joeableframework.ecwms.pda.common.network.Profile
import com.joeableframework.ecwms.pda.common.session.Session
import com.joeableframework.ecwms.pda.common.session.Terminal
import com.joeableframework.ecwms.pda.common.ui.*

@Composable
fun ProfileScreen(terminal: Terminal, active: Session, open: (String) -> Unit) {
    var leaving by remember { mutableStateOf(false) }
    val user = active.identity
    Column {
        Header("我的")
        Contents {
            Sheet {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(60.dp).clip(CircleShape).background(Pale), contentAlignment = Alignment.Center) {
                        if (active.avatar == null) {
                            Text(user.sysUserName.take(1), fontSize = 24.sp, color = Blue)
                        } else {
                            Image(active.avatar.asImageBitmap(), "个人头像", Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop)
                        }
                    }
                    Column {
                        SectionTitle(user.sysUserName)
                        Hint(user.sysUserCode)
                        Pill(user.sysRoleName)
                    }
                }
                HorizontalDivider(color = Edge)
                Fact("所属组织", user.sysOrgName)
                Fact("角色编码", user.sysRoleCode)
                Fact("当前仓库", terminal.warehouse?.warehouseName ?: "未选择")
            }
            Sheet {
                MenuRow(Icons.Rounded.Badge, "个人资料", onClick = { open("account") })
                HorizontalDivider(color = Edge)
                MenuRow(Icons.Rounded.Lock, "修改密码", onClick = { open("password") })
            }
            OutlinedButton(onClick = { leaving = true }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text("退出登录", color = MaterialTheme.colorScheme.error)
            }
        }
    }
    if (leaving) Confirm("退出登录", "确定退出当前账号吗？", "退出", { leaving = false }, terminal::logout)
}

@Composable
fun AccountScreen(terminal: Terminal, active: Session, back: () -> Unit) {
    var profile by remember { mutableStateOf<Profile?>(null) }
    fun fetch() = terminal.run { profile = active.api.profile().requireData() }
    LaunchedEffect(active) { fetch() }
    Column {
        Header("个人资料", back) {
            IconButton(onClick = ::fetch) { Icon(Icons.Rounded.Refresh, "刷新") }
        }
        Contents {
            if (profile == null && !terminal.busy) EmptyResult("资料未加载，请点右上角刷新")
            profile?.let {
                Sheet {
                    Fact("用户账号", it.sysUserCode)
                    Fact("姓名", it.sysUserName)
                    Fact("手机号码", it.sysUserMobile.orEmpty())
                    Fact("电子邮箱", it.sysUserEmail.orEmpty())
                }
            }
        }
    }
}

@Composable
fun PasswordScreen(terminal: Terminal, active: Session, back: () -> Unit) {
    var old by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    Column {
        Header("修改密码", back)
        Contents {
            Sheet {
                Field("当前密码", old, { old = it }, password = true)
                Field("新密码", password, { password = it }, password = true)
                Field("确认密码", repeat, { repeat = it }, password = true)
                Hint("新密码至少 8 个字符，修改成功后请重新登录。")
                Primary("确认修改", old.isNotEmpty() && repeat.isNotEmpty()) {
                    terminal.run {
                        require(password == repeat) { "两次输入的新密码不一致" }
                        active.api.password(mapOf("oldPassword" to old, "newPassword" to password)).check()
                        terminal.resetSession()
                        terminal.notify("密码已修改，请重新登录")
                    }
                }
            }
        }
    }
}
