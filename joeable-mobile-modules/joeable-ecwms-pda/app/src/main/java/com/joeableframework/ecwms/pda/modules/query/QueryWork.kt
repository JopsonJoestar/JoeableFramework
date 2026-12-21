package com.joeableframework.ecwms.pda.modules.query

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import com.joeableframework.ecwms.pda.common.network.LoginContext

data class Search(val kind: Lookup, val keyword: String = "", val hit: Hit? = null)

class QueryWork : ViewModel() {
    val pageSize = 10
    var matches by mutableStateOf(emptyList<Hit>())
    var search by mutableStateOf<Search?>(null)
        private set
    var page by mutableIntStateOf(1)
        private set
    var rows by mutableStateOf<ResultPage<QueryItem>?>(null)
        private set
    private var previous: Search? = null
    private var fromPage = 1

    fun select(kind: Lookup?) {
        search = kind?.let { Search(it) }
        rows = null
        page = 1
        previous = null
        matches = emptyList()
    }

    suspend fun scan(api: QueryApi, id: String, code: String, rights: LoginContext) {
        matches = emptyList()
        val hits = api.identify(id, code).requireData().filter {
            rights.allows("Query", Lookup.valueOf(it.kind).permission) || rights.allows("Query", "Stock")
        }
        require(hits.isNotEmpty()) { "本仓未找到授权范围内的匹配资料" }
        if (hits.size == 1) resolve(api, id, hits.single(), rights) else matches = hits
    }

    suspend fun resolve(api: QueryApi, id: String, hit: Hit, rights: LoginContext) {
        val kind = Lookup.valueOf(hit.kind)
        val target = if (rights.allows("Query", kind.permission)) kind else Lookup.STOCK
        require(rights.allows("Query", target.permission)) { "当前身份没有该查询权限" }
        lookup(api, id, Search(target, hit = hit))
        matches = emptyList()
    }

    suspend fun drillDown(api: QueryApi, id: String, hit: Hit) {
        val original = search
        val number = page
        lookup(api, id, Search(Lookup.STOCK, hit = hit))
        previous = original
        fromPage = number
    }

    suspend fun up(api: QueryApi, id: String) {
        val parent = previous
        if (parent == null) select(null)
        else {
            lookup(api, id, parent, fromPage)
            previous = null
        }
    }

    suspend fun lookup(api: QueryApi, id: String, request: Search, number: Int = 1) {
        val text = request.keyword.ifBlank { null }
        val hit = request.hit
        val skuId = hit?.takeIf { it.kind == "SKU" }?.id
        val binId = hit?.takeIf { it.kind == "BIN" }?.id
        val palletNo = hit?.takeIf { it.kind == "PALLET" }?.code
        // 刷新失败时不再显示旧账面量，特别是任务切入盲盘后。
        rows = null
        val result = when (request.kind) {
            Lookup.STOCK -> api.stocks(id, number, pageSize, text, skuId, binId, palletNo).requireData()
            Lookup.PALLET -> api.pallets(id, number, pageSize, text, palletNo).requireData()
            Lookup.SKU -> api.products(id, number, pageSize, text, skuId).requireData()
            Lookup.BIN -> api.positions(id, number, pageSize, text, binId).requireData()
        }
        search = request
        rows = result
        page = number
    }
}
