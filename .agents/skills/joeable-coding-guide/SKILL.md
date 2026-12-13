---
name: joeable-coding-guide
description: 在 JoeableFramework 中设计、编写、修改或审查 Java、SQL、数据库映射、ECWMS 前端和测试时使用。根据改动选择项目约定、框架入口和验证方式。
---

# Joeable 编码规范

按任务选择下表中的规范。一次改动涉及多个环节时组合阅读，范围变化时补读相关部分。

| 要做的事 | 查阅 |
| --- | --- |
| 所有 Java 后端设计、开发和审查，包括接口、业务流程、对象模型、线程池、日志、常量和配置 | [后端](references/backend.md) |
| 设计表、查写数据、选择持久化基类或处理事务和并发 | [数据库](references/database.md) |
| 选择框架方法或声明式注解、提取方法、调用工具、选择依赖、处理文本、计时或摘要 | [Java 工具](references/tools.md) |
| 修改页面、组件、样式、路由、前端接口或构建 | [前端](references/frontend.md) |
| 设计、编写、运行或审查测试，选择交付验证范围 | [验证](references/test.md) |

## 组合阅读

- Java 后端设计、开发和审查先读后端规范，按[框架能力复用](references/backend.md#框架能力复用)选择实现，交付前完成[强制复核](references/backend.md#交付前复核)。
- 涉及持久化时同时读数据库规范，结合[后端分层](references/backend.md#业务分层)和[持久化约定](references/database.md#表级继承与映射)确定表的归属，按[查重与查询](references/database.md#查重与查询)和[更新范围](references/database.md#更新字段与并发控制)选择读写方法。
- 选择或审查框架方法、声明式注解、工具及依赖，或提取方法时，同时读[Java 工具规范](references/tools.md)，核对[复用边界](references/tools.md#复用边界)。
- 前后端联动时，同时查阅[后端接口](references/backend.md#接口和命名)和[前端接口](references/frontend.md#页面与接口)，核对实际请求和响应。

## 维护规则

同一约定只在所属规范定义，其他位置用相对链接引用。维护时逐条对照原文，核对约束等级、适用条件和例外。强制章节中带有「优先」的条款仍属强制。未经用户明确确认，不得升级、降级或扩大适用范围。按[规则和文档验收](references/test.md#规则和文档)检查。

各规范的「强制」约束适用范围内的实现，「推荐」给出可按场景调整的默认选择，「示例」只演示对应决策。
