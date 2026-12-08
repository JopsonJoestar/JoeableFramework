# JoeableFramework

JoeableFramework 将通用后台能力封装为可复用的 Spring Boot Starter，供 Java 业务系统按需引入。

## 项目入口

- 模块范围以根 POM 为准，接入示例和验证命令查阅 README。 [pom.xml](pom.xml) · [README.md](README.md)
- 编写或修改代码、SQL 或表结构时，必须先阅读编码 Skill，并遵循与本次任务对应的规范。 [joeable-coding-guide](.agents/skills/joeable-coding-guide/SKILL.md)

## 编码与影响范围

- 新增工具方法前，先查项目已有实现及依赖提供的 API。简单转发、通用判空和格式转换在调用处直接表达。SQL `NULL`、校验和异常等语义在对应边界显式处理。
- 变更 Starter 的公共 API、配置项、自动装配默认行为或依赖管理时，核对受影响的使用模块和接入示例。

## 验证与交付

- 交付前逐个检查本次新增或改动的方法，包括 Git 尚未跟踪的新文件。复核每个工具方法是否有独立职责，并运行相关行为测试。
- 验证覆盖受影响模块及必要的上游依赖。涉及公共契约变化时，将受影响的下游模块纳入验证。记录实际执行结果和因环境缺失跳过的测试。
