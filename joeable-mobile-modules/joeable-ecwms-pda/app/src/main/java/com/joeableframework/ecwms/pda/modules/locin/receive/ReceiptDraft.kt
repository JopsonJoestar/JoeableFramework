package com.joeableframework.ecwms.pda.modules.locin.receive

import com.joeableframework.ecwms.pda.modules.locin.*
import java.math.BigDecimal
import java.math.BigDecimal.ZERO
import java.math.RoundingMode.HALF_UP

/** 同一次扫描的两种品质共享托盘、批次和实测总量。 */
data class ReceiptDraft(
    val task: ScanTask,
    val scanned: BigDecimal = task.quantity,
    val normal: String = scanned.display(),
    val defective: String? = null,
    val damaged: Boolean = false,
    val normalPieces: String? = null,
    val defectivePieces: String? = null,
    val batch: String = task.batchNo.orEmpty(),
    val pallet: String = task.palletNo.orEmpty(),
    val production: String = task.productionDate.orEmpty(),
    val expiry: String = task.expiryDate.orEmpty(),
    val gross: String? = null,
    val net: String? = null,
    val volume: String? = null,
    val area: String? = null
) {
    private val ratioPieces = task.taskPiece?.takeIf { it > ZERO }
    private val ratioQty = if (ratioPieces != null) task.taskQty else task.pieceQuantity
    val convertible get() = ratioQty != null && ratioQty > ZERO

    val quantity get() = if (damaged) defective.orEmpty() else normal
    val good get() = normal.toBigDecimalOrNull() ?: ZERO
    val bad get() = defective?.toBigDecimalOrNull() ?: ZERO
    val total get() = good + bad
    val pieces get() = if (damaged) defectivePieces ?: badPiece?.display() else normalPieces ?: goodPiece?.display()
    val goodPiece get() = piecesFor(good) ?: normalPieces?.toBigDecimalOrNull()
    val badPiece get() = piecesFor(total)?.minus(goodPiece ?: ZERO) ?: defectivePieces?.toBigDecimalOrNull()

    private fun piecesFor(value: BigDecimal): BigDecimal? {
        val denominator = ratioQty?.takeIf { it > ZERO } ?: return null
        val previous = task.actQty ?: ZERO
        val ratio = ratioPieces ?: BigDecimal.ONE
        return ratio.proportion(previous + value, denominator) - ratio.proportion(previous, denominator)
    }

    fun quality(toDefective: Boolean): ReceiptDraft {
        val remainder = (scanned - good).max(ZERO)
        return copy(damaged = toDefective,
            defective = if (toDefective && defective == null) remainder.display() else defective)
    }

    fun editQty(value: String): ReceiptDraft = if (damaged) {
        copy(defective = value, defectivePieces = if (convertible) null else defectivePieces)
    } else {
        copy(normal = value, normalPieces = if (convertible) null else normalPieces)
    }

    fun editPieces(value: String): ReceiptDraft {
        val qty = if (!convertible) quantity else value.toBigDecimalOrNull()?.multiply(ratioQty)
            ?.divide(ratioPieces ?: BigDecimal.ONE, task.decimalPlaces ?: 6, HALF_UP)?.display().orEmpty()
        return if (damaged) copy(defectivePieces = value, defective = qty)
        else copy(normalPieces = value, normal = qty)
    }

    fun matches(other: ScanTask): Boolean = other.locinJobTaskItemId == task.locinJobTaskItemId &&
        batch == other.batchNo.orEmpty() && pallet == other.palletNo.orEmpty() &&
        production == other.productionDate.orEmpty() && expiry == other.expiryDate.orEmpty()

    fun add(amount: BigDecimal): ReceiptDraft = editQty(((if (damaged) bad else good) + amount).display())
        .copy(scanned = scanned + amount)

    fun measurement(actual: String?, expected: BigDecimal?): String {
        if (actual != null || expected == null) return actual.orEmpty()
        val previous = task.actQty ?: ZERO
        return (expected.proportion(previous + total, task.taskQty) -
            expected.proportion(previous, task.taskQty)).display()
    }

    fun lines(): List<ReceiptLine> {
        val precision = task.decimalPlaces ?: 6
        normal.amount("正品数量", precision)
        defective?.amount("残次品数量", precision)
        require(total > ZERO) { "${task.skuName} 的实收数量应大于零，请移除未收明细" }
        if (convertible && good > ZERO) verifyPieces(normalPieces, goodPiece)
        if (convertible && bad > ZERO) verifyPieces(defectivePieces, badPiece)
        val grossTotal = measurement(gross, task.taskGrossWeight).optional("实收毛重")
        val netTotal = measurement(net, task.taskNetWeight).optional("实收净重")
        val volumeTotal = measurement(volume, task.taskVolume).optional("实收体积")
        val areaTotal = area?.optional("实收面积")
        require(grossTotal == null || netTotal == null || grossTotal >= netTotal) { "毛重不能小于净重" }
        return buildList {
            for (defect in listOf(false, true)) {
                val qty = if (defect) bad else good
                if (qty <= ZERO) continue
                val piece = if (convertible) {
                    if (defect) badPiece else goodPiece
                } else {
                    requireNotNull((if (defect) defectivePieces else normalPieces)?.optional("实收件数")) {
                        "${task.skuName} 缺少可靠的包装比例，请填写每种实收品质的件数"
                    }
                }
                // 最后一行取差额。即使循环小数也保持各实测总值守恒。
                fun split(value: BigDecimal?): BigDecimal? {
                    val first = value?.proportion(good, total) ?: return null
                    return if (defect) value - first else first
                }
                add(ReceiptLine(
                    task.locinJobTaskItemId, if (defect) "DEFECTIVE" else "NORMAL", qty, piece,
                    batch.ifBlank { null }, pallet.ifBlank { null }, production.ifBlank { null },
                    expiry.ifBlank { null }, task.countryCode, split(grossTotal), split(netTotal),
                    split(volumeTotal), split(areaTotal)
                ))
            }
        }
    }

    private fun verifyPieces(entered: String?, actual: BigDecimal?) {
        if (entered == null) return
        require(entered.amount("件数").compareTo(actual) == 0) { "件数与折算数量不符，请按主单位精度核对" }
    }

    private fun String.optional(label: String): BigDecimal? = takeIf { it.isNotBlank() }?.amount(label)
}
