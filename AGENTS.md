# JoeableFramework

## 任务入口

- 编写、修改或审查代码、SQL、表结构或测试前，先读 [joeable-coding-guide](.agents/skills/joeable-coding-guide/SKILL.md)，按任务选读规范。涉及多个层次时合并适用要求。
- 涉及 Web 前端时，在查看、审查或修改前先读[前端 AGENTS.md](joeable-frontend-modules/joeable-admin-monorepo/AGENTS.md)。从仓库根目录直接操作前端文件或批量处理跨目录文件时同样适用。
- [差异检查](.agents/skills/joeable-coding-guide/references/test.md#编码与交付差异检查)覆盖每次文件改动。修改前核对已有工作，每批修改后检查相关路径，交付前复查完整范围，即使不提交 Git 也要执行。

## 工程归属与常用命令

[根 POM](pom.xml) 列出 Maven 模块。Starter 提供可复用能力，Logical 实现具体业务，Website 负责应用组装和运行配置。业务表、业务状态和应用专用流程留在对应业务模块。

按改动选择下表中的入口。`mvn test` 只验证所选 Maven 模块。ECWMS Website 在 `prepare-package` 阶段构建前端。

| 任务 | 执行目录 | 入口 |
| --- | --- | --- |
| 后端模块测试 | 仓库根目录 | 以 Admin 及上游依赖为例，执行 `mvn -B -pl :joeable-logical-admin -am test` |
| ECWMS 本地运行与联调 | 仓库根目录 | 按 [Website 启动与验收](joeable-document-modules/joeable-coding-document/src/ecwms/deployment/docker.md#构建与启动)复用本地 Docker 环境 |
| Web 前端 | `joeable-frontend-modules/joeable-admin-monorepo/` | [开发与验证](joeable-frontend-modules/joeable-admin-monorepo/AGENTS.md#开发与验证) |
| Android PDA | `joeable-mobile-modules/joeable-ecwms-pda/` | [Gradle 测试、检查与构建](joeable-document-modules/joeable-coding-document/src/ecwms/mobile/index.md#构建和安装) |
| Windows 打印插件 | 仓库根目录 | [插件工程](joeable-plugin-modules/joeable-print-plugin/)的 [.NET 测试与发布](joeable-document-modules/joeable-coding-document/src/admin/designer/print-plugin.md#构建与分发) |
| 文档构建 | `joeable-document-modules/` | 技术文档用 `pnpm run build:coding`，业务文档用 `pnpm run build:business` |

项目文档统一放在[文档工程](joeable-document-modules/)。框架接入、接口、实现与部署写入[技术文档](joeable-document-modules/joeable-coding-document/src/index.md)，业务规则、操作和验收写入[业务文档](joeable-document-modules/joeable-business-document/src/index.md)。契约变更时同步更新对应文档，代码工程不保留 README、`_document` 或跳转页。

## 选择实现

- 先核对业务契约、调用链、同类实现、相关测试、框架基类和实际依赖。示例只说明写法，数据语义以当前业务契约为准。
- 选满足需求的最直接实现。新增抽象、配置、依赖、缓存、锁、重试或兼容逻辑前，明确具体问题和现有能力的缺口。
- 复用已有的 CRUD、校验、审计、版本和逻辑删除能力。在输入边界和实际失败点处理异常，避免重复校验上游已保证的条件。
- 保持输入和数据语义。仅在契约明确要求时去除空白、转换大小写、补默认值、替换空值或修复历史数据。
- 简单判断和同义转发直接写在调用处。提取有独立职责的方法，遵循[方法边界](.agents/skills/joeable-coding-guide/references/tools.md#方法边界)。

## 交付前复核

- 逐项检查新增或修改的方法、类型和依赖是否必要，能否复用现有入口，是否改变了未要求改变的行为。复核范围包括未跟踪的新文件。删除或移动文件时检查原路径的引用。
- 改动 Starter 公共 API、配置、自动装配默认行为或依赖管理时，沿 POM 和实际引用核对受影响的接入应用及示例。
- 按[验证规范](.agents/skills/joeable-coding-guide/references/test.md#验证范围)验证受影响的行为，报告实际结果、未覆盖项及原因。
- 在仓库根目录执行 `python .agents/skills/joeable-coding-guide/scripts/check_delivery.py --scope all`。若 `python` 只是系统占位符，改用已安装的 Python 3.10+ 解释器。修复并复验本次引入的问题，单独报告无关的既有问题。
