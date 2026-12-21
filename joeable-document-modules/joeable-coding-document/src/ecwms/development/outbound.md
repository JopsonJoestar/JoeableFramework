# 明细分配与装车出库

[十张业务表](../database/outbound.md)由 `modules.locout` 管理。Web 和 [PDA](../mobile/index.md)使用各自的资源树，执行库存变更时共用库存服务。装车单确认后立即出库。按任务、来源和复核行追溯，不从主表状态推断某一行的可用量。

## 单据与额度

| 场景 | 入口 | 校验与结果 |
| --- | --- | --- |
| 订单下达 | `GET /locout/order/available-items`、`POST /locout/job/create-from-order` | 同一订单可分车建多张作业。下达行必须来自该订单且不超过剩余量 |
| 批量建单 | `POST /locout/job/batch-create` | 按所选订单分别生成作业，保留订单行关联 |
| 审核和撤审 | `POST /locout/order/audit`、`POST /locout/job/audit` | 作业审核再校验订单剩余量。暂存、撤审和作废任务不计入已下达量 |
| 直接作业 | `POST /locout/job/create` | 允许没有来源订单，仍须核对仓库、委托人、货主、商品及包装 |

`LocoutOrderProgress` 按有效已审核任务汇总每个订单行的下达计量。某行可下达量等于订单量减去该行累计下达量。订单、订单行使用 [LOCOUT_ORDER_STATUS](../database/enums.md#locout-order-status)。代码 15、20 分别表示部分下达和下达完成。装车不回写订单下达状态。

## 安排计划

1. 在 `GET /locout/job-task/page` 或单张作业详情读取任务主键与版本。前端跨页保留选择，切换仓库清空。
2. `POST /locout/job-task/plan-preview` 的 `items` 必须显式包含 `locoutJobTaskItemId`、`version`。按所选顺序试算，只有足额任务消耗本次预览的可用量。手工指定时传 `stocks` 的库存主键和数量。
3. `POST /locout/job-task/plan` 带业务执行键 `eventKey` 和成功行的预览指纹 `fingerprint`。每条任务独立提交，重新核验版本、可用量、冻结、盘点限制及库存来源。任一来源失败即回滚该任务整条分配，其他成功任务保留。重复提交沿用原执行键。
4. 未拣且未入波的任务可通过 `POST /locout/job-task/cancel-plan` 释放。现场短拣由 `/locout/job-pick/exception` 登记。具备调整权限的 Web 人员从 `/locout/job-pick/reallocate` 替换未拣来源，旧占用释放与新占用建立在同一事务完成。

规则匹配通过 [PickRuleEngine](./index.md#operation-rules) 计算来源顺序。多条任务竞争同一库存要以确认结果为准。预览阶段不写占用。可分配量按在库减去占用和冻结计算，只选合规库存，不跨仓库、委托人或货主。

## 波次和现场执行

- `GET /locout/job-wave/candidates` 只接受整单足额、未开拣、无有效波次、无异常的作业。`POST /locout/job-wave/preview` 与 `/create` 支持手工选择和人工触发规则分组。按仓库、委托人、承运商、保税属性分开。波次状态使用 [WAVE_STATUS](../database/enums.md#wave-status)。不运行定时组波。
- `GET /locout/job-wave/pick-items` 按库位、商品、货主、品质、批次、包装、实物托盘和监管条件合并展示。成员顺序和来源仍保留在作业、拣货明细中。组波和取消未开拣波次均不改变占用。人工触发规则时须提供有效承运商，未指定承运商的作业可按同一范围手工组波。
- `POST /locout/job-pick/confirm` 按单或波次验证来源、条码、实拣量与目标复核库位。合拣按成员和计划行顺序分摊，一次确认的全部转移一起提交。分次执行保留已拣行并拆出余量。手持端按服务端返回的 `groupNo` 合并展示，确认时提交组内各行主键和版本。跨两次实拣的同一作业会有多笔复核来源，复核进度按所有来源累计。`/rollback` 在没有有效复核且目标库存可回库时撤销。
- `POST /locout/job-review/auto` 要求整单拣齐、无未决异常、无有效复核，波次作业需确认分货。`/confirm` 逐次核对商品条码与剩余量。已有有效装车引用的复核不能撤销。
- `POST /locout/load/confirm` 校验车辆和同仓待装内容。`JOB` 取整张作业全部待装量，`REVIEW` 按行选取剩余件数。按剩余件数比例分摊计量值，尾批取剩余实值。装车草稿不扣库，确认后禁止作废。

## 库存事件与进度

| 事务 | 在库 | 占用 | 追溯 |
| --- | --- | --- | --- |
| 计划确认、取消 | 不变 | 增加、释放 | 任务行、来源库存、规则快照 |
| 实拣 | 仓库总量不变 | 同步转入复核区 | 同一库存事件下的来源与目标，保持原收货来源 |
| 拣货回库 | 仓库总量不变 | 恢复到原库位 | 保留原执行行和反向流水 |
| 复核、装车暂存 | 不变 | 不变 | 复核行、装车明细 |
| 装车确认 | 减少实装量 | 减少相同数量 | 装车单与库存事件 |

业务更新、库存过账及汇总同事务完成。`LocoutTaskProgress` 从有效拣货、复核和已确认装车明细重算进度。每条任务始终满足下列约束。

```text
0 ≤ 已装车量 ≤ 已复核量 ≤ 已拣量 ≤ 计划量 ≤ 任务量
```

`LocoutJobProgress` 先找实际已开始的最深阶段，再逐任务检查是否都完成。A 已拣齐、B 尚未分配时显示 25，允许继续选择 B 安排计划。不同单位分开汇总。`LocoutWaveProgress` 汇总成员拣货进度。撤销时同样从有效明细重算。

## 回归检查

以同一批次两笔来源 60 和 40 验证足额分配，再以需求 101 验证整条失败。两个客户端同时确认同一库存时检查未重复占用。拣后查看复核区的余额和占用，分车装载后核对 65、70 与库存流水。复核撤销、回库及取消计划依次验证反算。查看[资源配置](./resources.md)与[本地部署](../deployment/docker.md)。
