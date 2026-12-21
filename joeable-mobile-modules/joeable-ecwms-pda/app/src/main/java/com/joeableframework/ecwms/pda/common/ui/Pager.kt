package com.joeableframework.ecwms.pda.common.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

@Composable
fun Pager(total: Long, page: Int, size: Int, load: (Int) -> Unit) {
    if (total <= size && page == 1) return
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        TextButton({ load(page - 1) }, enabled = page > 1) { Text("上一页") }
        Hint("第 $page 页 · 共 $total 条")
        TextButton({ load(page + 1) }, enabled = page * size < total) { Text("下一页") }
    }
}
