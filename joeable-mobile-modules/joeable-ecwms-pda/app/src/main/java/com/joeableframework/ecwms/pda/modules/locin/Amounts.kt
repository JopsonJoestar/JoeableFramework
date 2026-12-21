package com.joeableframework.ecwms.pda.modules.locin

import java.math.BigDecimal
import java.math.RoundingMode.HALF_UP

fun BigDecimal.display(): String = stripTrailingZeros().toPlainString()

fun String.amount(label: String, places: Int = 6): BigDecimal {
    require(length <= 32 && matches(Regex("\\d+(\\.\\d*)?"))) { "请填写正确的$label" }
    val number = toBigDecimal().stripTrailingZeros()
    require(number.scale() <= places) { "${label}最多支持 ${places} 位小数" }
    require(number.precision() - number.scale() <= 12) { "${label}整数位最多 12 位" }
    return number
}

fun BigDecimal.proportion(part: BigDecimal, total: BigDecimal): BigDecimal =
    multiply(part).divide(total, 6, HALF_UP)

fun String?.qualityName() = when (this) {
    "NORMAL" -> "正品"
    "DEFECTIVE" -> "残次品"
    else -> "—"
}
