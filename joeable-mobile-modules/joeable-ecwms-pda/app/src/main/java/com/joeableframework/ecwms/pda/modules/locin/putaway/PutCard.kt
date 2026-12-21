package com.joeableframework.ecwms.pda.modules.locin.putaway

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.joeableframework.ecwms.pda.common.ui.*
import com.joeableframework.ecwms.pda.modules.locin.display
import com.joeableframework.ecwms.pda.modules.locin.qualityName
import java.math.BigDecimal

@Composable
fun PutCard(draft: PutDraft, commonBin: String, change: (PutDraft) -> Unit, remove: () -> Unit) {
    val stock = draft.stock
    var deleting by remember { mutableStateOf(false) }
    Sheet {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle(stock.skuName, Modifier.weight(1f))
            Pill(stock.qcStatus.qualityName(), if (stock.qcStatus == "DEFECTIVE") Orange else Green)
            IconButton({ deleting = true }) { Icon(Icons.Rounded.DeleteOutline, "移除明细") }
        }
        StockRecommendation(stock.planWareBinCode, stock.planQty, draft.bin.ifBlank { commonBin })
        BatchAmounts("待上架", stock.qty, draft.qty, stock.qtyUnit)
        Field("上架数量", draft.qty, { change(draft.copy(qty = it, enteredPieces = null)) }, numeric = true)
        if (stock.piece != null && stock.piece > BigDecimal.ZERO) {
            Field("上架件数", draft.pieces, { change(draft.editPieces(it)) }, numeric = true)
        }
        if (draft.splitPallet) Hint("部分上架时原托盘仍有货物，请换托或选择散放。", color = Orange)
        Hint("${stock.skuCode} · ${stock.shipperName.orEmpty()} · ${stock.receiveTime.orEmpty()}")
        Fact("原收货托", stock.originalPalletNo.orEmpty())
        Fact("当前托盘", stock.palletNo ?: "散放")
        Fact("收货库位", stock.wareBinCode.orEmpty())
        Fact("批次", stock.batchNo.orEmpty())
        Fact("待上架件数", "${stock.piece?.display() ?: "—"} ${stock.pieceUnit.orEmpty()}")
        Hint("件数单位 ${stock.pieceUnit ?: "—"} · 数量单位 ${stock.qtyUnit ?: "—"}")
        Hint("明细另填库位时，以该行实际库位为准")
        Field("实际库位", draft.bin, { change(draft.copy(bin = it)) }, placeholder = "默认用上方库位")
        Field("实际托盘", draft.pallet, { change(draft.copy(pallet = it)) }, placeholder = "留空散放")
        if (draft.pallet.isNotBlank()) {
            TextButton(onClick = { change(draft.copy(pallet = "")) }) { Text("解除托盘绑定，散放") }
        }
    }
    if (deleting) Confirm("移除上架明细", "本行将留在待上架库存。", "移除", { deleting = false }) {
        deleting = false
        remove()
    }
}

@Composable
private fun StockRecommendation(recommended: String?, planned: BigDecimal?, actual: String) {
    if (recommended == null) {
        Hint("暂无推荐，可直接扫描合规库位上架。")
        return
    }
    BinLabel("推荐库位", recommended)
    if (planned != null && planned.signum() > 0) Hint("已计划 ${planned.display()}")
    if (actual.isNotBlank() && actual != recommended) {
        Hint("请核对推荐库位。上架以实际扫描结果为准。", color = Orange)
    }
}
