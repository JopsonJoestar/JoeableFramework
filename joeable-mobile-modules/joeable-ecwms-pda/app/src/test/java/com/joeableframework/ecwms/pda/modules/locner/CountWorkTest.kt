package com.joeableframework.ecwms.pda.modules.locner

import com.joeableframework.ecwms.pda.common.network.ResultBody
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class CountWorkTest {
    private val first = """{"countGroupId":"g1","wareBinId":"A","skuId":"s","scanQty":"0.100001"}"""
    private val task = fixture<Count>("""{"locnerCountId":"ct","version":5,"claimed":true,
        "locnerCountMethod":"BLIND","locnerCountStatus":10,"groups":[$first,{"countGroupId":"g2","wareBinId":"B"}]}""")

    @Test
    fun repeatedBarcodeIsExactAndMultipleOwnersRequireSelection() = runBlocking {
        val work = CountWork()
        work.open(task)
        val candidates = fixture<Count>("""{"version":5,"groups":[$first,{"countGroupId":"g3","scanQty":"2"}]}""")
        val api = fakeWebsite { _, _ -> ResultBody(0, candidates, null) }
        work.scan(api, "001")
        assertEquals(2, work.choices.size)
        assertFalse(work.dirty)
        work.accumulate(work.choices.first())
        work.accumulate(task.groups.orEmpty().first())
        assertEquals("0.200002", work.edits["g1"])
        assertEquals(1, work.edits.size)
    }

    @Test
    fun staleScanDoesNotReplaceExistingDraft() = runBlocking {
        val work = CountWork()
        work.open(task)
        work.edits["g1"] = "9"
        val api = fakeWebsite { _, _ -> ResultBody(0, fixture<Count>("""{"version":6,"groups":[$first]}"""), null) }
        assertTrue(runCatching { work.scan(api, "001") }.exceptionOrNull() is IllegalArgumentException)
        assertEquals("9", work.edits["g1"])
    }

    @Test
    fun explicitZeroIsRecordedOnceAndRecountStartsFromBlank() = runBlocking {
        val work = CountWork()
        work.open(task)
        work.edits["g2"] = "0"
        val attempts = mutableListOf<CountRequest>()
        val next = fixture<Count>("""{"version":6,"groups":[{"countGroupId":"g2","roundNo":2}]}""")
        val api = fakeWebsite { _, args ->
            attempts += args[0] as CountRequest
            if (attempts.size == 1) throw IOException()
            ResultBody(0, next, null)
        }
        assertTrue(runCatching { work.submit(api) }.exceptionOrNull() is IOException)
        work.submit(api)
        assertSame(attempts[0], attempts[1])
        val item = attempts[1].items.single()
        assertEquals("g2", item.countGroupId)
        assertEquals(0, item.qty.signum())
        assertEquals(1, work.current?.pending)
        assertTrue(work.edits.isEmpty())
    }

    @Test
    fun unexpectedStockRetainsPhysicalPositionOwnerAndQuality() {
        val choice = fixture<CountOption>("""{"skuId":"s","shipperId":"owner","packId":"pack"}""")
        val entry = Extra(choice, task.groups.orEmpty().first(), "0.01", "DEFECTIVE", "001", "PL02")
        val reading = entry.asReading(null)
        assertEquals("owner", reading.shipperId)
        assertEquals("A", reading.wareBinId)
        assertEquals("001", reading.batchNo)
        assertEquals("DEFECTIVE", reading.qcStatus)
        assertNull(reading.countGroupId)
        assertThrows(IllegalArgumentException::class.java) { entry.copy(position = null).asReading(null) }
        assertThrows(IllegalArgumentException::class.java) { entry.copy(quantity = "0").asReading(null) }
    }
}
