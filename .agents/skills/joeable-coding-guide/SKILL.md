---
name: joeable-coding-guide
description: 维护 JoeableFramework 的项目级编码规范。用于编写或审查后端 Java、前端和数据库变更，以及 Java 工具选型与测试。
---

- 涉及 Java 后端代码、Controller、Facade 和 Service 方法命名、界面编辑保存、HTTP 接口路径与映射、业务流程控制与事务回滚、前后端接口模型命名或 MapStruct 实体字段转换时，查阅[后端编码规范](references/backend.md)。
- 涉及页面、组件、样式或前端构建时，查阅[前端编码规范](references/frontend.md)。
- 涉及表结构、SQL、数据访问、持久化映射、主键策略、新增填充、更新字段策略、乐观锁或批量更新时，查阅[数据库编码规范](references/database.md)。
- 涉及 Java 工具调用、Hutool Core 选型、工具库及传递依赖、摘要、ID、JSON 或新增工具方法时，先查阅[Java 工具类使用规范](references/tools.md)，确认工具选型与依赖来源。
- 涉及编写、审查或运行 Java 测试时，查阅[Java 测试规范](references/test.md)。

修改持久化实体时，同时查阅后端和数据库规范。

维护本 Skill 时，把适用规则、操作要点和示例写入正文或 `references/`，使用 Skill 内的相对链接。
