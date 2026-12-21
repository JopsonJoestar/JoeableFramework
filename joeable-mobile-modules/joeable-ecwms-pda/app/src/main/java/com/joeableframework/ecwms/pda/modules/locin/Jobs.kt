package com.joeableframework.ecwms.pda.modules.locin

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.joeableframework.ecwms.pda.common.network.Warehouse
import com.joeableframework.ecwms.pda.common.scanner.ScanField
import com.joeableframework.ecwms.pda.common.session.Session
import com.joeableframework.ecwms.pda.common.session.Terminal
import com.joeableframework.ecwms.pda.common.ui.*

@Composable
fun ChooseJob(terminal: Terminal, active: Session, warehouse: Warehouse, work: InboundWork, receiving: Boolean) {
    var keyword by rememberSaveable { mutableStateOf("") }
    var result by remember { mutableStateOf<JobPage?>(null) }
    var page by remember { mutableIntStateOf(1) }
    val pageSize = 10
    fun search(number: Int) {
        terminal.run {
            val type = if (receiving) "RECEIVE" else "PUTAWAY"
            result = active.api.jobs(warehouse.warehouseId, keyword.ifBlank { null }, type, number, pageSize).requireData()
            page = number
        }
    }
    Contents {
        Sheet {
            SectionTitle(warehouse.warehouseName)
            if (active.context.allows("Locin", "ScanJob")) {
                ScanField("扫描或输入作业单号", work.focus, terminal.busy, false) {
                    terminal.run(scan = true) {
                        work.selectJob(active.api.scanJob(warehouse.warehouseId, it).requireData())
                    }
                }
            } else Hint("当前身份没有作业扫码权限", color = Orange)
        }
        if (active.context.allows("Locin", "Jobs")) Sheet {
            SectionTitle(if (receiving) "选择待收货作业" else "选择待上架作业")
            Field("关键字", keyword, { keyword = it; result = null }, placeholder = "作业单号", done = { search(1) })
            Primary("查询作业") { search(1) }
            result?.let { data ->
                if (data.items.isEmpty()) EmptyResult("未找到匹配的作业", search = true)
                for (item in data.items) {
                    HorizontalDivider(color = Edge)
                    MenuRow(Icons.AutoMirrored.Rounded.Assignment, item.locinJobNo, "${item.entrusterName} · ${item.progress()}",
                        onClick = { work.selectJob(item) })
                    val total = if (receiving) item.taskQty else item.actQty
                    val completed = if (receiving) item.actQty else item.putQty
                    if (total != null) QuantityProgress(if (receiving) "已收货" else "已上架",
                        completed ?: java.math.BigDecimal.ZERO, total, item.qtyUnit)
                }
                Pager(data.total, page, pageSize, ::search)
            }
        }
    }
}

private fun InboundJob.progress(): String = when (locinStatus) {
    10 -> "已审核"
    35 -> "部分收货"
    40 -> "收货完成"
    55 -> "部分上架"
    60 -> "上架完成"
    else -> "非作业状态"
}

@Composable
fun JobInfo(job: InboundJob) {
    Sheet {
        SectionTitle(job.locinJobNo)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(job.entrusterName, Modifier.weight(1f))
            Pill(job.progress())
        }
        if (job.taskQty != null) {
            Hint("任务 ${job.taskQty.display()}  ·  实收 ${job.actQty?.display() ?: "0"}  ·  已上架 ${job.putQty?.display() ?: "0"}" +
                (job.qtyUnit?.let { "  ·  单位 $it" } ?: ""))
        } else Hint("多种计量单位，请按商品核对进度")
    }
}

@Composable
fun RecordList(job: InboundJob, records: List<RecordRow>, canForce: Boolean, force: (String) -> Unit) {
    Contents {
        JobInfo(job)
        if (records.isEmpty()) EmptyResult("暂无作业记录")
        records.forEach { record ->
            Sheet {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle(record.skuName.orEmpty(), Modifier.weight(1f))
                    if (record.cancelled) Pill("已撤销", Muted)
                    else Pill(record.qcStatus.qualityName(), if (record.qcStatus == "DEFECTIVE") Orange else Green)
                }
                Hint("${record.skuCode.orEmpty()} · ${record.shipperName.orEmpty()}")
                Fact("件数 / 数量", "${record.piece?.display() ?: "—"} / ${record.qty.display()}")
                Fact("实际库位", record.wareBinCode.orEmpty())
                Fact("托盘 / 批次", "${record.palletNo ?: "—"} / ${record.batchNo ?: "—"}")
                Fact("作业时间", (record.putTime ?: record.receiveTime).orEmpty())
                record.warning?.let { Hint(it, color = Orange) }
                if (canForce && !record.cancelled && record.locinJobTaskItemId != null) {
                    TextButton({ force(record.locinJobTaskItemId) }) { Text("强制完成此任务") }
                }
            }
        }
    }
}
