package com.joeableframework.ecwms.pda.modules.locout

import com.joeableframework.ecwms.pda.common.network.*
import com.joeableframework.ecwms.pda.common.session.Session
import com.joeableframework.ecwms.pda.modules.locner.fakeWebsite
import com.joeableframework.ecwms.pda.modules.locner.fixture
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class OutboundWorkTest {
    private fun line(id: String, qty: Int, groupNo: Int = 1, code: String = "001") = fixture<OutboundLine>("""{
        "id":"$id","version":7,"jobNo":"OJ$id","skuCode":"$code","skuName":"商品",
        "binCode":"A01","binBarcode":"0001","palletNo":"P1","groupNo":$groupNo,
        "qty":$qty,"doneQty":0,"piece":${qty / 10},"donePiece":0,"qtyUnit":"个",
        "packs":[{"barcode":"B$code","ratio":10}]}""")

    private fun document(number: String, vararg rows: OutboundLine) =
        Outbound(number, number, 2, "Asia/Shanghai", "委托人", null, null, null, rows.toList(), emptyList())

    @Test
    fun workbenchChecksAllRequiredPdaPermissions() {
        val api = fakeWebsite { _, _ -> error("unexpected request") }
        val identity = Identity("r", "user", "用户", "本仓", "作业员", "op")
        val rights = mutableSetOf("Ecwms:Locout:JobPick:Confirm", "Ecwms:Pda:Pick:Scan", "Ecwms:Pda:Load:Scan",
            "Ecwms:Pda:Load:Confirm", "Ecwms:Pda:Review:Confirm")
        val active = Session(api, LoginContext(identity, rights, null), emptyList(), null)
        assertFalse(active.canPick)
        assertFalse(active.canReview)
        assertFalse(active.canLoad)
        rights.addAll(setOf("Ecwms:Pda:Pick:Confirm", "Ecwms:Pda:Review:Scan", "Ecwms:Pda:Load:Vehicle"))
        assertTrue(active.canPick && active.canReview && active.canLoad)
        assertFalse(active.context.allows("Pick", "Exception"))
    }

    @Test
    fun waveUsesServerGroupingAndRetriesOriginalSelectedRowsOnly() = runBlocking {
        val work = PickWork()
        work.wave = true
        val docs = document("WV", line("1", 10), line("2", 20), line("3", 15), line("4", 50, 2))
        val calls = mutableListOf<PickRequest>()
        val api = fakeWebsite { name, args ->
            if (name == "scanPick") ResultBody(0, docs, null) else {
                assertEquals("confirmPick", name)
                calls += args[0] as PickRequest
                if (calls.size == 1) throw IOException()
                ResultBody(0, true, null)
            }
        }
        work.open(api, "w", "WV")
        assertEquals(2, work.groups.size)
        assertThrows(IllegalArgumentException::class.java) { work.scanSource("A02") }
        work.scanSource("0001")
        assertThrows(IllegalArgumentException::class.java) { work.scanProduct("999") }
        work.scanProduct("P1")
        assertEquals(2, work.choices.size)
        work.choose(work.choices.first())
        assertEquals("45", work.qty)
        work.target = "R1"
        work.qty = "46"
        assertTrue(runCatching { work.submit(api, "w") }.exceptionOrNull() is IllegalArgumentException)
        work.qty = "35.123456"
        assertTrue(runCatching { work.submit(api, "w") }.exceptionOrNull() is IOException)
        work.qty = "8"
        work.submit(api, "w")
        val body = calls.first()
        assertSame(body, calls.last())
        assertEquals("35.123456", body.qty.toPlainString())
        assertNull(body.locoutJobId)
        assertEquals("WV", body.locoutJobWaveId)
        assertEquals(listOf("1", "2", "3"), body.items.map { it.id })
        assertTrue(body.items.all { it.version == 7L })
        assertFalse(work.dirty)
    }

    @Test
    fun jobExceptionReferencesOnlySelectedPickAndVersion() = runBlocking {
        val work = PickWork()
        val doc = document("OJ", line("1", 10), line("2", 20))
        val api = fakeWebsite { name, args ->
            if (name == "scanPick") ResultBody(0, doc, null) else {
                assertEquals("reportPick", name)
                val request = args[0] as ExceptionRequest
                assertEquals("2", request.locoutJobPickItemId)
                assertEquals(7L, request.version)
                assertEquals("现场缺货", request.reason)
                ResultBody(0, true, null)
            }
        }
        work.open(api, "w", "OJ")
        work.exception = work.groups[1].first
        assertTrue(runCatching { work.submit(api, "w") }.exceptionOrNull() is IllegalArgumentException)
        work.reason = "现场缺货"
        work.submit(api, "w")
        assertFalse(work.dirty)
    }

    @Test
    fun reviewAccumulatesScansAndDoesNotRepeatAlreadyConfirmedRows() = runBlocking {
        val work = ReviewWork()
        val doc = document("OJ", line("1", 20), line("2", 10, code = "002"))
        val requests = mutableListOf<ReviewRequest>()
        val api = fakeWebsite { name, args ->
            if (name == "scanReview") ResultBody(0, doc, null) else {
                requests += args[0] as ReviewRequest
                if (requests.size == 2) throw IOException()
                ResultBody(0, true, null)
            }
        }
        work.open(api, "w", "OJ")
        work.scan("B001")
        work.scan("B001")
        assertThrows(IllegalArgumentException::class.java) { work.scan("001") }
        assertThrows(IllegalArgumentException::class.java) { work.scan("invalid") }
        work.scan("002")
        assertTrue(runCatching { work.submit(api, "w") }.exceptionOrNull() is IOException)
        assertEquals("20", work.entries.single().qty)
        assertEquals(1, work.completed)
        assertThrows(IllegalArgumentException::class.java) { work.scan("002") }
        work.submit(api, "w")
        assertEquals(listOf("2", "1", "1"), requests.map { it.locoutJobPickItemId })
        assertNotEquals(requests[0].eventKey, requests[1].eventKey)
        assertSame(requests[1], requests[2])
        assertTrue(work.entries.isEmpty())
    }

    @Test
    fun partialPackageRequiresOperatorToEnterActualDecimalQuantity() = runBlocking {
        val row = fixture<OutboundLine>("""{"id":"p","version":7,"binCode":"B","skuCode":"01",
            "qty":"0.97","doneQty":"0.01","packs":[],"qtyUnit":"吨"}""")
        val work = ReviewWork()
        val api = fakeWebsite { name, args ->
            if (name == "scanReview") ResultBody(0, document("OJ", row), null) else {
                assertEquals("0.96", (args[0] as ReviewRequest).qty.toPlainString())
                ResultBody(0, true, null)
            }
        }
        work.open(api, "w", "OJ")
        work.scan("01")
        assertTrue(work.entries.single().qty.isEmpty())
        assertTrue(runCatching { work.submit(api, "w") }.exceptionOrNull() is IllegalArgumentException)
        work.entries[0] = work.entries.single().copy(qty = "0.96")
        work.submit(api, "w")
        assertTrue(work.entries.isEmpty())
    }

    @Test
    fun loadChecksVehicleAndRespectsPartialPiecesAndWholeJobMode() = runBlocking {
        val work = LoadWork()
        val requests = mutableListOf<LoadRequest>()
        val api = fakeWebsite { name, args ->
            when (name) {
                "scanLoad" -> ResultBody(0, document(args[1] as String, line(args[1] as String + "R", 60)), null)
                "vehicle" -> ResultBody(0, Vehicle(args[0] as String, null), null)
                else -> {
                    requests += args[0] as LoadRequest
                    ResultBody(0, "LD", null)
                }
            }
        }
        work.open(api, "w", "OJ")
        assertTrue(runCatching { work.open(api, "w", "OJ") }.exceptionOrNull() is IllegalArgumentException)
        work.byReview = true
        work.toggle(work.current!!.items.first())
        work.selected["OJR"] = "7"
        assertThrows(IllegalArgumentException::class.java) { work.quantities() }
        work.selected["OJR"] = "4"
        assertEquals(0, work.quantities().getValue("个").compareTo(40.toBigDecimal()))
        work.plate = "A001"
        assertTrue(runCatching { work.submit(api, "w") }.exceptionOrNull() is IllegalArgumentException)
        work.verify(api)
        work.submit(api, "w")
        val partial = requests.first()
        assertEquals("REVIEW", partial.selectionMode)
        assertEquals("OJR", partial.items.single().id)
        assertEquals(4.toBigDecimal(), partial.items.single().piece)
        work.byReview = false
        work.open(api, "w", "OJ")
        work.open(api, "w", "OJ2")
        work.plate = "A001"
        work.verify(api)
        work.submit(api, "w")
        assertEquals("JOB", requests.last().selectionMode)
        assertEquals(setOf("OJ", "OJ2"), requests.last().items.map { it.id }.toSet())
        assertTrue(requests.last().items.all { it.version == 2L && it.piece == null })
        assertFalse(work.dirty)
    }
}
