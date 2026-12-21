package com.joeableframework.ecwms.pda.modules.locin.putaway

import com.joeableframework.ecwms.pda.modules.locin.*
import java.math.BigDecimal
import java.math.RoundingMode.HALF_UP

data class PutDraft(
    val stock: PendingStock,
    val qty: String = stock.qty.display(),
    val pallet: String = stock.palletNo.orEmpty(),
    val enteredPieces: String? = null,
    val bin: String = ""
) {
    val pieces: String get() = enteredPieces ?: qty.toBigDecimalOrNull()?.let {
        stock.piece?.proportion(it, stock.qty)?.display()
    }.orEmpty()
    val splitPallet: Boolean get() = pallet.isNotBlank() && stock.palletNo == pallet &&
        qty.toBigDecimalOrNull()?.let { it < stock.qty } == true

    fun editPieces(value: String): PutDraft {
        val piece = checkNotNull(stock.piece)
        val amount = value.toBigDecimalOrNull()?.multiply(stock.qty)
            ?.divide(piece, stock.decimalPlaces ?: 6, HALF_UP)?.display().orEmpty()
        return copy(qty = amount, enteredPieces = value)
    }

    fun line(binId: String): PutLine {
        val amount = qty.amount("上架数量", stock.decimalPlaces ?: 6)
        require(amount > BigDecimal.ZERO && amount <= stock.qty) {
            "${stock.skuName} 上架数量应大于零且不超过 ${stock.qty.display()}"
        }
        require(!splitPallet) { "部分上架请更换托盘或散放" }
        if (enteredPieces != null) {
            require(enteredPieces.amount("上架件数").compareTo(stock.piece?.proportion(amount, stock.qty)) == 0) {
                "上架件数与折算数量不符，请按主单位精度核对"
            }
        }
        return PutLine(stock.stockItemId, binId, amount, pallet.ifBlank { null })
    }
}
