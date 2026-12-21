package com.joeableframework.ecwms.pda.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.*
import com.joeableframework.ecwms.pda.common.session.Terminal
import com.joeableframework.ecwms.pda.common.ui.*
import com.joeableframework.ecwms.pda.modules.locin.InboundScreen
import com.joeableframework.ecwms.pda.modules.locner.CountScreen
import com.joeableframework.ecwms.pda.modules.locner.OperationScreen
import com.joeableframework.ecwms.pda.modules.locout.*
import com.joeableframework.ecwms.pda.modules.login.LoginScreen
import com.joeableframework.ecwms.pda.modules.profile.*
import com.joeableframework.ecwms.pda.modules.query.QueryScreen
import com.joeableframework.ecwms.pda.modules.settings.*
import com.joeableframework.ecwms.pda.modules.workbench.*
import kotlinx.coroutines.flow.collectLatest

private enum class Tab(val title: String, val icon: ImageVector) {
    WORK("工作台", Icons.Rounded.GridView),
    SETTINGS("设置", Icons.Rounded.Settings),
    MINE("我的", Icons.Rounded.PersonOutline)
}

@Composable
fun PdaApp(terminal: Terminal) {
    val settings = terminal.settings ?: return
    val messages = remember { SnackbarHostState() }
    LaunchedEffect(terminal) {
        terminal.notices.collectLatest { message ->
            messages.showSnackbar(message, duration = SnackbarDuration.Short)
        }
    }
    val active = terminal.session
    Box(Modifier.fillMaxSize().background(Background).safeDrawingPadding()) {
        key(active) {
            val nav = rememberNavController()
            val current by nav.currentBackStackEntryAsState()
            val route = current?.destination?.route
            val back = { nav.popBackStack(); Unit }
            Column(Modifier.fillMaxSize()) {
                NavHost(nav, if (active == null) "login" else Tab.WORK.name, Modifier.weight(1f)) {
                    composable("server") { ServerScreen(terminal, settings, back) }
                    if (active == null) {
                        composable("login") { LoginScreen(terminal, settings) { nav.navigate("server") } }
                    } else {
                        composable(Tab.WORK.name) { Workbench(terminal, active) { nav.navigate(it) } }
                        composable(Tab.SETTINGS.name) { SettingsScreen(terminal, settings) { nav.navigate("server") } }
                        composable(Tab.MINE.name) { ProfileScreen(terminal, active) { nav.navigate(it) } }
                        composable("account") { AccountScreen(terminal, active, back) }
                        composable("password") { PasswordScreen(terminal, active, back) }
                        composable("inbound") {
                            InboundMenu(terminal, active, back) { nav.navigate(if (it) "receipt" else "putaway") }
                        }
                        composable("receipt") { InboundScreen(terminal, active, true, back) }
                        composable("putaway") { InboundScreen(terminal, active, false, back) }
                        composable("outbound") { OutboundMenu(terminal, active, back) { nav.navigate(it) } }
                        composable("pick") { if (active.canPick) PickScreen(terminal, active, back) }
                        composable("review") { if (active.canReview) ReviewScreen(terminal, active, back) }
                        composable("load") { if (active.canLoad) LoadScreen(terminal, active, back) }
                        composable("internal") { InternalMenu(terminal, active, back) { nav.navigate(it) } }
                        composable("move") { OperationScreen(terminal, active, false, back) }
                        composable("frozen") { OperationScreen(terminal, active, true, back) }
                        composable("count") { CountScreen(terminal, active, back) }
                        composable("query") { QueryScreen(terminal, active, back) }
                    }
                }
                if (active != null && Tab.entries.any { it.name == route }) {
                    HorizontalDivider(color = Edge)
                    NavigationBar(modifier = Modifier.height(64.dp), containerColor = Color.White, windowInsets = WindowInsets(0)) {
                        for (tab in Tab.entries) {
                            NavigationBarItem(
                                selected = route == tab.name,
                                onClick = {
                                    if (route != tab.name) nav.navigate(tab.name) {
                                        popUpTo(Tab.WORK.name) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                label = { Text(tab.title) },
                                icon = { Icon(tab.icon, null) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Blue, selectedTextColor = Blue,
                                    indicatorColor = Pale, unselectedTextColor = Muted, unselectedIconColor = Muted
                                )
                            )
                        }
                    }
                }
            }
        }
        SnackbarHost(messages, Modifier.align(Alignment.BottomCenter).padding(bottom = 72.dp))
        if (terminal.busy) {
            BackHandler { }
            Box(Modifier.fillMaxSize().pointerInput(Unit) {
                awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } }
            }) { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        }
    }
}
