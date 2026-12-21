package com.joeableframework.ecwms.pda.modules.locin

import com.joeableframework.ecwms.pda.common.network.*
import com.joeableframework.ecwms.pda.modules.locin.putaway.PutDraft
import java.io.IOException
import java.lang.reflect.Proxy
import java.math.BigDecimal
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class InboundWorkTest {
    private val job = InboundJob("j", "IJ-W-1", "w", "委托人", 35, 2, null, null, null, null)
    private val task = ScanTask("t", "sku", "商品", "001", "货主", BigDecimal.TEN, BigDecimal.ONE, 0,
        taskPiece = BigDecimal.ONE)
    private val stock = PendingStock("s", "source", "商品", "001", "货主", "B01", "PL001", "NORMAL",
        null, BigDecimal("96"), BigDecimal("0.96"), 0, "R01", "A01", "个", "箱", "PL001", null)

    private fun website(responder: (String, Array<out Any>) -> Any): Website =
        Proxy.newProxyInstance(Website::class.java.classLoader, arrayOf(Website::class.java)) {
            _, method, arguments -> responder(method.name, arguments)
        } as Website

    @Test
    fun receiptProgressGroupsByTaskAcrossPalletsAndUpdatesAfterCorrection() {
        val work = InboundWork()
        work.addReceipt(task.copy(palletNo = "P1", quantity = BigDecimal("8")))
        work.addReceipt(task.copy(palletNo = "P2", quantity = BigDecimal("4")))
        work.addReceipt(task.copy(locinJobTaskItemId = "other", palletNo = "P1"))
        assertEquals("12", work.receiptTotals.getValue("t").display())
        assertEquals("1", work.receiptTotals.getValue("other").display())
        work.receipts[1] = work.receipts[1].editQty("2").quality(true).editQty("1")
        assertEquals("11", work.receiptTotals.getValue("t").display())
        work.receipts.removeAt(1)
        assertEquals("8", work.receiptTotals.getValue("t").display())
        work.clearDraft()
        assertTrue(work.receiptTotals.isEmpty())
    }

    @Test
    fun scansRetainUnresolvedOwnersAndPreventDuplicatePallets() = runBlocking {
        val work = InboundWork()
        work.selectJob(job)
        val other = task.copy(locinJobTaskItemId = "second", shipperName = "乙方货主")
        val api = website { _, _ -> ResultBody(0, listOf(task, other), null) }
        work.scanReceipt(api, "001")
        assertEquals(2, work.matchingTasks.size)
        assertTrue(work.receipts.isEmpty())
        work.addReceipt(other)
        work.addReceipt(other)
        assertEquals("2", work.receipts.single().quantity)
        work.selectMode(true)
        work.scanReceipt(api, "PL001")
        assertEquals(2, work.receipts.size)
        assertTrue(runCatching { work.scanReceipt(api, "PL001") }.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun timeoutRetriesSameImmutableRequestWithoutResolvingBinAgain() = runBlocking {
        val work = InboundWork()
        work.selectJob(job)
        work.addReceipt(task)
        work.target = "R01"
        var lookups = 0
        val sent = mutableListOf<Receipt>()
        val api = website { method, args ->
            when (method) {
                "scanBin" -> ResultBody(0, Bin("target${++lookups}", "R01", null), null)
                "receive" -> {
                    sent += args[0] as Receipt
                    if (sent.size == 1) throw IOException()
                    ResultBody(0, "event", null)
                }
                else -> error(method)
            }
        }
        assertTrue(runCatching { work.submit(api, true) }.isFailure)
        assertTrue(work.retry)
        work.submit(api, true)
        assertEquals(1, lookups)
        assertEquals(2, sent.size)
        assertSame(sent[0], sent[1])
        assertEquals(2L, sent[0].version)
        assertFalse(work.dirty)
    }

    @Test
    fun explicitRejectionKeepsDraftEditable() = runBlocking {
        val work = InboundWork()
        work.selectJob(job)
        work.addReceipt(task)
        work.target = "R01"
        val api = website { method, _ ->
            if (method == "scanBin") ResultBody(0, Bin("target", "R01", null), null)
            else ResultBody(4004, null, "版本已变化")
        }
        assertTrue(runCatching { work.submit(api, true) }.exceptionOrNull() is BusinessFailure)
        assertTrue(work.dirty)
        assertFalse(work.retry)
    }

    @Test
    fun partialPutawayRequiresChangingOrRemovingPallet() {
        val draft = PutDraft(stock, qty = "60")
        assertEquals("0.6", draft.pieces)
        assertThrows(IllegalArgumentException::class.java) { draft.line("B02") }
        assertNull(draft.copy(pallet = "").line("B02").palletNo)
        assertEquals("PL002", draft.copy(pallet = "PL002").line("B02").palletNo)
        assertEquals("60", draft.editPieces("0.6").qty)
        assertThrows(IllegalArgumentException::class.java) { draft.copy(qty = "97").line("B02") }
    }

    @Test
    fun postedPositionUsesActualBinAndKeepsIndependentOrigins() = runBlocking {
        val work = InboundWork()
        work.selectJob(job)
        work.target = "B02"
        work.addStock(stock)
        var sent: Putaway? = null
        val api = website { method, args ->
            if (method == "scanBin") ResultBody(0, Bin("bin-" + args[1], "B02", null), null)
            else {
                sent = args[0] as Putaway
                ResultBody(0, "event", null)
            }
        }
        work.submit(api, false)
        val line = checkNotNull(sent).items.single()
        assertEquals("bin-B02", line.wareBinId)
        assertEquals("s", line.stockItemId)
        assertFalse(work.dirty)
    }
}
