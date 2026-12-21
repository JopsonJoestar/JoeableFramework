package com.joeableframework.ecwms.pda.common.session

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.joeableframework.ecwms.pda.common.network.*
import com.joeableframework.ecwms.pda.common.scanner.ScanFeedback
import com.joeableframework.ecwms.pda.common.storage.Preferences
import com.joeableframework.ecwms.pda.common.storage.TerminalSettings
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import java.io.IOException
import retrofit2.HttpException

class Session(
    val api: Website,
    val context: LoginContext,
    val warehouses: List<Warehouse>,
    val avatar: Bitmap?
) {
    val identity get() = context.currentRights
    val receive get() = context.allows("Locin", "Receive")
    val putaway get() = context.allows("Locin", "Putaway")
    val canPlan get() = context.allows("Move", "Page") && context.allows("Move", "GetById")
    val canInstant get() = context.allows("Move", "Instant") &&
        context.allows("Common", "Stock") && context.allows("Common", "Bin")
    val canFreeze get() = context.allows("Frozen", "Freeze") && context.allows("Common", "Stock")
    val canViewFrozen get() = context.allows("Frozen", "Page")
    val canCount get() = context.allows("Count", "Tasks") && context.allows("Count", "Detail")
    val canPick get() = context.allows("Pick", "Scan") && context.allows("Pick", "Confirm")
    val canReview get() = context.allows("Review", "Scan") && context.allows("Review", "Confirm")
    val canLoad get() = context.allows("Load", "Scan") && context.allows("Load", "Vehicle") &&
        context.allows("Load", "Confirm")
}

class Terminal(application: Application) : AndroidViewModel(application) {
    private val preferences = Preferences(application)
    private val feedback = ScanFeedback(application)
    private val messages = Channel<String>(Channel.CONFLATED)
    val notices = messages.receiveAsFlow()

    var settings by mutableStateOf<TerminalSettings?>(null)
        private set
    var session by mutableStateOf<Session?>(null)
        private set
    var warehouse by mutableStateOf<Warehouse?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var selection by mutableStateOf<Login?>(null)
        private set
    private var retainedAccount: String? = null

    init {
        viewModelScope.launch { preferences.settings.collect { settings = it } }
    }

    fun notify(message: String) {
        messages.trySend(message)
    }

    fun run(scan: Boolean = false, task: suspend () -> Unit) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try {
                task()
                if (scan) feedback.play(true, checkNotNull(settings))
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                if (scan) feedback.play(false, checkNotNull(settings))
                if (ex is BusinessFailure && ex.code == 4001) {
                    selection = null
                    resetSession()
                }
                notify(when (ex) {
                    is BusinessFailure -> ex.message ?: "操作失败"
                    is IllegalArgumentException -> ex.message ?: "请检查输入"
                    is IOException -> "网络连接失败，请检查服务器地址或重试"
                    is HttpException -> "服务器返回 HTTP ${ex.code()}，请检查服务地址"
                    else -> "未能完成操作，请核对服务器与应用版本"
                })
            } finally {
                busy = false
            }
        }
    }

    fun signIn(user: String, password: String, remember: Boolean) = run {
        require(user.isNotBlank() && password.isNotEmpty()) { "请输入账号及密码" }
        retainedAccount = user.takeIf { remember }
        authenticate(mapOf("sysUserCode" to user, "sysUserPwd" to password))
    }

    fun choose(identity: Identity) = run {
        val ticket = checkNotNull(selection?.loginTicket)
        selection = null
        authenticate(mapOf("loginTicket" to ticket, "sysRightsId" to identity.sysRightsId))
    }

    fun cancelChoice() {
        selection = null
    }

    private suspend fun authenticate(credentials: Map<String, String>) {
        val options = checkNotNull(settings)
        require(options.server.isNotBlank()) { "请先在右上角设置服务器地址" }
        val login = WebsiteClient.connect(options.server).login(credentials).requireData()
        if (login.status == "SELECT_RIGHTS") {
            selection = login
            return
        }
        val api = WebsiteClient.connect(options.server, checkNotNull(login.accessToken))
        val context = api.context().requireData()
        val rights = context.currentRights.sysRightsId
        val sites = authorizedWarehouses(context, api)
        val image = if (context.avatarFileId == null) null else withContext(Dispatchers.IO) {
            try {
                api.avatar().use { response ->
                    if (response.contentType()?.type == "image") BitmapFactory.decodeStream(response.byteStream()) else null
                }
            } catch (_: IOException) { null } catch (_: HttpException) { null }
        }
        preferences.remember(retainedAccount)
        val previous = sites.firstOrNull { options.lastIdentity == rights && it.warehouseId == options.lastWarehouse }
        warehouse = sites.singleOrNull() ?: previous
        session = Session(api, context, sites, image)
    }

    fun select(site: Warehouse) = run {
        val active = checkNotNull(session)
        require(site in active.warehouses) { "请选择已授权仓库" }
        preferences.select(active.identity.sysRightsId, site.warehouseId)
        warehouse = site
    }

    fun toggle(option: Preferences.Toggle, enabled: Boolean) = run {
        preferences.toggle(option, enabled)
    }

    fun test(url: String) = run {
        val response = WebsiteClient.connect(url).context()
        if (response.code != 4001) response.check()
        notify("已连接到 ECWMS 服务")
    }

    fun saveServer(address: String, done: () -> Unit) = run {
        val url = WebsiteClient.normalize(address)
        if (url != settings?.server) {
            preferences.replaceServer(url)
            if (session != null) exit()
            selection = null
            retainedAccount = null
        }
        done()
    }

    fun logout() = run { exit() }

    private suspend fun exit() {
        val active = session
        resetSession()
        try {
            active?.api?.logout()?.check()
        } catch (_: IOException) {
            notify("设备已退出，服务端会话将在到期后失效")
        }
    }

    fun resetSession() {
        session = null
        warehouse = null
    }

    override fun onCleared() {
        feedback.close()
    }
}
