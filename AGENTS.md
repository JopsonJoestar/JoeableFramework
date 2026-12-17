# JoeableFramework

## 先确定改动归属

- [根 POM](pom.xml) 列出 Maven 模块。Starter 提供可复用能力，Logical 实现具体业务，Website 负责应用组装和运行配置。业务表、业务状态和应用专用流程留在对应业务模块。
- 项目文档统一放在 [文档工程](joeable-document-modules/)。框架接入、接口、实现与部署维护在[技术文档](joeable-document-modules/joeable-coding-document/src/index.md)，业务规则、操作和验收维护在[业务文档](joeable-document-modules/joeable-business-document/src/index.md)。改动契约时同步维护对应文档，代码工程不保留 README、`_document` 或跳转页。
- 进入前端工作区前，先读[前端 AGENTS.md](joeable-frontend-modules/joeable-admin-monorepo/AGENTS.md)，从仓库根目录发起的任务也适用。
- 编写、修改或审查代码、SQL、表结构和测试前，先读 [joeable-coding-guide](.agents/skills/joeable-coding-guide/SKILL.md)，按本次涉及的操作选读规范。

## 选择实现

1. 先看业务契约、调用链、同类实现和相关测试，核对框架基类及实际依赖。示例只说明写法，具体数据语义以当前业务契约为准。
2. 选能满足需求的最直接实现。新增抽象、配置、依赖、缓存、锁、重试或兼容逻辑前，明确要解决的具体问题和现有能力的缺口。
3. 复用框架已有的 CRUD、校验、审计、版本和逻辑删除能力。在输入边界和实际失败点处理异常，避免重复校验上游已保证的条件。
4. 保持输入和数据语义。仅在契约明确要求时去除空白、转换大小写、补默认值、替换空值或修复历史数据。
5. 简单判断和同义转发直接写在调用处。提取有独立职责的方法，遵循[方法边界](.agents/skills/joeable-coding-guide/references/tools.md#方法边界)。

## 交付前复核

- 逐项检查本次新增或修改的方法、类型和依赖，包含未跟踪的新文件。核对是否确有必要、能否复用现有入口，以及是否改变了未要求改变的行为。
- 改动 Starter 公共 API、配置、自动装配默认行为或依赖管理时，沿 POM 和实际引用核对受影响的接入应用及示例。
- 按[验证规范](.agents/skills/joeable-coding-guide/references/test.md)验证受影响的行为，报告实际结果、未覆盖项及原因。
