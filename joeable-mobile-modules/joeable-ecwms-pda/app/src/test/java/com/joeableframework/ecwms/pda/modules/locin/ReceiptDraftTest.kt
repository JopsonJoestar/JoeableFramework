package com.joeableframework.ecwms.pda.modules.locin

import com.joeableframework.ecwms.pda.modules.locin.receive.ReceiptDraft
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal

class ReceiptDraftTest {
    private val task = ScanTask(
        "t", "sku", "商品", "001", "货主 A", BigDecimal("100"), BigDecimal("100"), 0,
        taskPiece = BigDecimal.ONE, taskGrossWeight = BigDecimal("20"), palletNo = "PL001"
    )

    @Test
    fun switchingQualitySplitsTheScannedQuantityAndConservesWeight() {
        val draft = ReceiptDraft(task).editQty("96").quality(true)
        assertEquals("4", draft.quantity)
        assertEquals("0.04", draft.pieces)
        val lines = draft.lines()
        assertEquals(listOf("NORMAL", "DEFECTIVE"), lines.map { it.qcStatus })
        assertEquals(listOf("96", "4"), lines.map { it.qty.display() })
        assertEquals(listOf("0.96", "0.04"), lines.map { it.piece?.display() })
        assertEquals(listOf("19.2", "0.8"), lines.map { it.grossWeight?.display() })
        assertEquals(listOf("PL001", "PL001"), lines.map { it.palletNo })
        assertEquals(listOf("t", "t"), lines.map { it.locinJobTaskItemId })
    }

    @Test
    fun independentManualTotalsAreNotLostWhenQualityChanges() {
        val draft = ReceiptDraft(task, gross = "17", net = "13", volume = "0.92", area = "0.43")
            .editQty("94").quality(true).editQty("4")
        val lines = draft.lines()
        assertEquals("98", lines.sumOf { it.qty }.display())
        assertEquals("0.98", lines.sumOf { it.piece!! }.display())
        assertEquals("17", lines.sumOf { it.grossWeight!! }.display())
        assertEquals("13", lines.sumOf { it.netWeight!! }.display())
        assertEquals("0.92", lines.sumOf { it.volume!! }.display())
        assertEquals("0.43", lines.sumOf { it.area!! }.display())
        assertEquals("4", draft.quality(false).quality(true).quantity)
    }

    @Test
    fun shortAndExcessArePostedAsReceived() {
        assertEquals("0.96", ReceiptDraft(task).editQty("96").lines().single().piece?.display())
        assertEquals("1.05", ReceiptDraft(task).editQty("105").lines().single().piece?.display())
        assertEquals("105", ReceiptDraft(task).editPieces("1.05").lines().single().qty.display())
    }

    @Test
    fun accumulatingScansUsesPackagingCountAndSelectedQuality() {
        val ten = task.copy(quantity = BigDecimal.TEN)
        val entry = ReceiptDraft(ten)
        assertEquals("0.1", entry.pieces)
        assertEquals("20", entry.add(BigDecimal.TEN).quantity)
        val damaged = entry.editQty("6").quality(true).add(BigDecimal.TEN)
        assertEquals("14", damaged.quantity)
        assertEquals("20", damaged.total.display())
        assertFalse(damaged.matches(ten.copy(palletNo = "PL002")))
        assertFalse(damaged.matches(ten.copy(locinJobTaskItemId = "other")))
        assertFalse(damaged.matches(ten.copy(batchNo = "other")))
    }

    @Test
    fun roundingUsesTheCumulativeDifferenceIncludingEarlierReceipts() {
        val prior = task.copy(taskQty = BigDecimal("3"), quantity = BigDecimal("2"),
            actQty = BigDecimal.ONE, actPiece = BigDecimal("0.333333"))
        val lines = ReceiptDraft(prior).editQty("1").quality(true).lines()
        assertEquals(listOf("0.333334", "0.333333"), lines.map { it.piece?.display() })
        assertEquals("1", (lines.sumOf { it.piece!! } + prior.actPiece!!).display())
    }

    @Test
    fun packSnapshotIsFallbackAndMissingRatioAllowsIndependentPieces() {
        val noRatio = task.copy(taskPiece = null)
        val packed = noRatio.copy(pieceQuantity = BigDecimal("50"))
        assertEquals("2", ReceiptDraft(packed).lines().single().piece?.display())
        assertEquals("1.5", ReceiptDraft(noRatio).editPieces("1.5").lines().single().piece?.display())
        assertThrows(IllegalArgumentException::class.java) { ReceiptDraft(noRatio).lines() }
    }

    @Test
    fun invalidPrecisionAndConflictingWeightsAreRejected() {
        for (invalid in listOf("0", "-1", "1.2", "0.001", "1E3", "", "1000000000000")) {
            assertThrows(IllegalArgumentException::class.java) { ReceiptDraft(task).editQty(invalid).lines() }
        }
        assertThrows(IllegalArgumentException::class.java) { ReceiptDraft(task, gross = "1", net = "2").lines() }
        assertThrows(IllegalArgumentException::class.java) { ReceiptDraft(task).editPieces("0.011").lines() }
        assertEquals("0.0025", ReceiptDraft(task.copy(decimalPlaces = 2)).editQty("0.25").pieces)
    }
}
