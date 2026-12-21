# ECWMS 使用指南

ECWMS 从工作台进入各项管理功能。首次交付由实施人员准备菜单和基础选项，随后由管理员按岗位给员工开通工作身份。

## 第一次进入工作台

1. 打开实施人员提供的系统地址，按[系统登录](../../admin/system/sys-login.md)选择工作身份。
2. 核对当前组织和角色。在「快捷入口」查找常用页面，也可以从左侧菜单进入。
3. 打开顶栏的[个人中心](../../admin/system/sys-profile.md)，核对用户名称和联系方式。

看到「当前身份暂无可用的业务入口」时，先确认是否选对身份。若刚完成部署，按[系统初始化与交付检查](../initialization/index.md)导入资源并授权。

## 按职责使用

| 使用者 | 常用任务 |
| --- | --- |
| 实施人员 | [初始化系统](../initialization/index.md)，用普通员工账号验证交付范围 |
| 岗位管理员 | [开通权限](../../admin/introduction/access.md)，在调岗时调整[权限身份](../../admin/rights/sys-rights.md) |
| 系统用户 | [管理个人资料](../../admin/system/sys-profile.md)，[查找和下载文件](../../admin/basedata/sys-file.md) |
| 获授权的核查人员 | 按时间查找[业务操作](../../admin/logging/sys-log.md)或[登录事件](../../admin/logging/sys-login-log.md) |

账号、岗位、基础资料和日志的详细使用规则见 [Admin 使用指南](../../admin/introduction/index.md)。

## 仓储业务设计与验收

管理员已可[同步和核对仓储业务字典](../initialization/index.md)，包括计量单位类型、出库状态和费用收支方向。「基础资料」下已提供九个[开仓资料入口](../basedata/index.md)。「作业规则」下可以[配置并试算上架、拣货和波次](../rule/index.md)。可在 Web 创建入库订单和作业，使用 [Android 手持端](../mobile/index.md)扫码收货、上架，再从库存查询核实来源和流水。[库内作业](../internal/index.md)提供移仓、盘点和冻结，手持端也可扫码综合查询。[出库管理](../outbound/index.md)支持按任务安排计划、按单或波次拣货、复核和装车出库。[费用管理](../cost/index.md)提供费率、合同、仓租、核算及对账。

| 岗位 | 重点核对 |
| --- | --- |
| 运营与资料管理员 | [开仓资料与计量换算](../basedata/index.md)、[作业规则](../rule/index.md) |
| 收货及库存人员 | [收货上架](../inbound/index.md)、[库存与占用](../stock/index.md)、[移仓盘点与冻结](../internal/index.md) |
| 出库及运输人员 | [分配、拣货、复核与装车](../outbound/index.md) |
| 结算人员 | [合同、费用与仓租核对](../cost/index.md) |
