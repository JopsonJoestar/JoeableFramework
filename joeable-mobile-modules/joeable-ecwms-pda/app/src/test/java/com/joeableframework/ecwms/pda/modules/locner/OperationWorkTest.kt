package com.joeableframework.ecwms.pda.modules.locner

import com.joeableframework.ecwms.pda.common.network.*
import com.joeableframework.ecwms.pda.modules.query.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import java.lang.reflect.Proxy
import kotlin.coroutines.Continuation
import kotlin.coroutines.intrinsics.COROUTINE_SUSPENDED
import kotlin.coroutines.resumeWithException

internal fun fakeWebsite(call: (String, Array<out Any?>) -> Any): Website =
    Proxy.newProxyInstance(Website::class.java.classLoader, arrayOf(Website::class.java)) { _, method, args ->
        try {
            call(method.name, args)
        } catch (error: IOException) {
            // 挂起接口通过 continuation 投递网络异常，避免 JVM 代理将受检异常包装成反射错误。
            (args.last() as Continuation<*>).resumeWithException(error)
            COROUTINE_SUSPENDED
        }
    } as Website

internal inline fun <reified T> fixture(body: String): T = WebsiteClient.json.fromJson(body, T::class.java)

class OperationWorkTest {
    private val row = fixture<Stock>("""{
        "stockItemId":"s","version":12,"skuName":"商品","skuCode":"001","stockStage":"STORED",
        "stockQty":"100","usedQty":"20","frozenQty":"10","palletNo":"PL001","availableQty":"0"}""")
    private val target = fixture<Position>("""{"wareBinId":"b","wareBinCode":"B01","enabled":true}""")
    private val plan = fixture<Move>("""{
        "warehouseId":"w","locnerMoveId":"m","locnerMoveNo":"MV001","version":8,"locnerMoveStatus":50,
        "items":[{"locnerMoveItemId":"i","stockItemId":"s","targetWareBinId":"b","skuCode":"001",
        "planQty":"60","moveQty":"20","cancelQty":"5"}]}""")

    @Test
    fun frozenAndReservedSharesAreExcludedEvenWhenSalesAvailabilityIsZero() {
        val work = OperationWork()
        work.add(row)
        work.add(row)
        val selected = work.selected.single()
        assertEquals("70", selected.qty)
        assertThrows(IllegalArgumentException::class.java) { selected.copy(qty = "70.000001").quantity() }
        assertThrows(IllegalArgumentException::class.java) { selected.copy(qty = "0").quantity() }
        assertThrows(IllegalArgumentException::class.java) { work.add(row.copy(stockStage = "RECEIVING")) }
    }

    @Test
    fun wholePalletCollectsEveryPageAndDoesNotPartiallySelectFrozenStock() = runBlocking {
        val work = OperationWork()
        val rows = List(101) { row.copy(stockItemId = it.toString(), usedQty = 0.toBigDecimal(), frozenQty = 0.toBigDecimal()) }
        var blocked = true
        val api = fakeWebsite { name, args ->
            assertEquals("stored", name)
            assertEquals("PL001", args[6])
            val page = if (args[2] == 1) rows.take(100) else if (blocked) listOf(row) else rows.takeLast(1)
            ResultBody(0, ResultPage(page, rows.size.toLong()), null)
        }
        assertTrue(runCatching { work.selectWhole(api, "w", pallet = "PL001") }.exceptionOrNull() is IllegalArgumentException)
        assertTrue(work.selected.isEmpty())
        blocked = false
        work.selectWhole(api, "w", pallet = "PL001")
        work.selectWhole(api, "w", pallet = "PL001")
        assertEquals(101, work.selected.size)
    }

    @Test
    fun wholeBinDetectsChangesInTotalAcrossPages() = runBlocking {
        val work = OperationWork()
        val api = fakeWebsite { _, args ->
            val page = args[2] as Int
            val stock = row.copy(stockItemId = "s$page", wareBinId = "a", usedQty = 0.toBigDecimal(), frozenQty = 0.toBigDecimal())
            ResultBody(0, ResultPage(listOf(stock), if (page == 1) 3L else 2L), null)
        }
        assertTrue(runCatching { work.selectWhole(api, "w", bin = "a") }.exceptionOrNull() is IllegalArgumentException)
        assertTrue(work.selected.isEmpty())
    }

    @Test
    fun pendingMoveChecksTargetAndRemainingQuantityBeforeSubmitting() = runBlocking {
        val work = OperationWork()
        work.plan = plan
        work.quantities["i"] = "36"
        val other = fixture<Position>("""{"wareBinId":"c","wareBinCode":"C01","enabled":true}""")
        assertThrows(IllegalArgumentException::class.java) { work.choose(other) }
        work.choose(target)
        var posted = 0
        val api = fakeWebsite { name, args ->
            assertEquals("execute", name)
            val request = args[0] as Execute
            assertEquals(8L, request.version)
            assertEquals("i", request.items.single().locnerMoveItemId)
            assertEquals("3.5", request.items.single().moveQty.toPlainString())
            posted++
            ResultBody(0, "MV001", null)
        }
        assertTrue(runCatching { work.submit(api, "w", Mode.PLAN) }.exceptionOrNull() is IllegalArgumentException)
        assertFalse(work.submission.pending)
        work.quantities["i"] = "3.5"
        assertEquals("MV001", work.submit(api, "w", Mode.PLAN))
        assertEquals(1, posted)
        assertFalse(work.dirty)
    }

    @Test
    fun splitPalletRetriesOnlyOriginalRequestAfterLostResponse() = runBlocking {
        val work = OperationWork()
        work.add(row)
        work.selected[0] = Selection(row, "1.000001", "")
        work.choose(target)
        val attempts = mutableListOf<Immediate>()
        val api = fakeWebsite { _, args ->
            attempts += args[0] as Immediate
            if (attempts.size == 1) throw IOException()
            ResultBody(0, "MV002", null)
        }
        assertTrue(runCatching { work.submit(api, "w", Mode.INSTANT) }.exceptionOrNull() is IOException)
        assertTrue(work.submission.pending)
        work.selected[0] = Selection(row, "9", "PL002")
        work.submit(api, "w", Mode.INSTANT)
        assertSame(attempts[0], attempts[1])
        val line = attempts[1].items.single()
        assertNull(line.targetPalletNo)
        assertEquals(12L, line.version)
        assertEquals("1.000001", line.planQty.toPlainString())
        assertFalse(work.dirty)
    }

    @Test
    fun manualFreezeRejectsCountReasonAndKeepsInputAfterServerRejection() = runBlocking {
        val work = OperationWork()
        work.add(row)
        work.reason = "COUNT"
        work.remark = "包装破损"
        var calls = 0
        val api = fakeWebsite { method, args ->
            calls++
            assertEquals("freeze", method)
            val request = args[0] as Freeze
            assertEquals("DAMAGE", request.locnerFrozenType)
            assertEquals("包装破损", request.remark)
            ResultBody<String>(4100, null, "库存已变化")
        }
        assertTrue(runCatching { work.submit(api, "w", Mode.FREEZE) }.exceptionOrNull() is IllegalArgumentException)
        work.reason = "DAMAGE"
        assertTrue(runCatching { work.submit(api, "w", Mode.FREEZE) }.exceptionOrNull() is BusinessFailure)
        assertEquals(1, calls)
        assertTrue(work.dirty)
        assertFalse(work.submission.pending)
    }
}
