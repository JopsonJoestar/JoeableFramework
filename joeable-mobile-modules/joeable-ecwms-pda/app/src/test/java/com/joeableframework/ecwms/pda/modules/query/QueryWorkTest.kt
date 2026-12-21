package com.joeableframework.ecwms.pda.modules.query

import com.google.gson.reflect.TypeToken
import com.joeableframework.ecwms.pda.common.network.*
import com.joeableframework.ecwms.pda.modules.locner.fakeWebsite
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class QueryWorkTest {
    private val identity = Identity("r", "code", "姓名", "组织", "查询员", "002")
    private val query = LoginContext(identity, setOf(
        "Ecwms:Pda:Common:Warehouses", "Ecwms:Pda:Query:Stock", "Ecwms:Pda:Query:Scan",
        "Ecwms:Pda:Query:Sku", "Ecwms:Pda:Query:Bin"
    ), null)

    @Test
    fun warehouseAccessIsIndependentFromInboundAndUsesOriginalForInboundOnly() = runBlocking {
        val seen = mutableListOf<String>()
        val api = fakeWebsite { name, _ ->
            seen += name
            ResultBody(0, listOf(Warehouse("w", "测试仓", "001")), null)
        }
        assertFalse(query.allows("Locin", "Warehouses"))
        assertFalse(query.allows("Frozen", "Freeze"))
        assertEquals("w", authorizedWarehouses(query, api).single().warehouseId)
        authorizedWarehouses(LoginContext(identity, setOf("Ecwms:Pda:Locin:Warehouses"), null), api)
        assertTrue(authorizedWarehouses(LoginContext(identity, emptySet(), null), api).isEmpty())
        assertEquals(listOf("commonWarehouses", "warehouses"), seen)
    }

    @Test
    fun ambiguousCodesNeedExplicitChoiceThenUseTheSelectedId() = runBlocking {
        val work = QueryWork()
        val api = fakeWebsite { method, params ->
            when (method) {
                "identify" -> ResultBody(0, listOf(
                    Hit("BIN", "b", "001", "移仓位", null),
                    Hit("SKU", "s", "001", "商品", "委托人")
                ), null)
                "positions" -> {
                    assertEquals("b", params[4])
                    ResultBody(0, ResultPage<Position>(emptyList(), 0L), null)
                }
                else -> error(method)
            }
        }
        work.scan(api, "site", "001", query)
        assertNull(work.rows)
        assertEquals(2, work.matches.size)
        work.resolve(api, "site", work.matches.first(), query)
        assertTrue(work.matches.isEmpty())
        assertEquals(Lookup.BIN, work.search?.kind)
    }

    @Test
    fun inventoryOnlyCanResolvePalletAndDoesNotRetainOldNumbersAfterBlindGuard() = runBlocking {
        val work = QueryWork()
        var blocked = false
        val api = fakeWebsite { method, params ->
            if (method == "identify") ResultBody(0, listOf(Hit("PALLET", "p", "Pl001", "托盘", null)), null)
            else {
                assertEquals("stocks", method)
                assertEquals("Pl001", params[6])
                if (blocked) ResultBody<Any>(4100, null, "盘点中") else ResultBody(0, ResultPage<Stock>(emptyList(), 0L), null)
            }
        }
        work.scan(api, "site", "Pl001", query)
        assertEquals(Lookup.STOCK, work.search?.kind)
        assertNotNull(work.rows)
        blocked = true
        val error = runCatching { work.lookup(api, "site", checkNotNull(work.search)) }.exceptionOrNull()
        assertTrue(error is BusinessFailure)
        assertNull(work.rows)
    }

    @Test
    fun jsonPreservesLargeQuantitiesAndLeadingZeroesWhenDecodingPages() {
        val type = object : TypeToken<ResultBody<ResultPage<Stock>>>() {}.type
        val json = """{"code":0,"data":{"items":[{"skuCode":"001","version":4,
            "stockQty":"123456789012.123456","usedQty":1.01,"frozenQty":"0.1"}],"total":1}}"""
        val page = WebsiteClient.json.fromJson<ResultBody<ResultPage<Stock>>>(json, type).requireData()
        assertEquals("001", page.items.single().skuCode)
        assertEquals("123456789011.013456", page.items.single().free.toPlainString())
        assertEquals(4L, page.items.single().version)
    }
}
