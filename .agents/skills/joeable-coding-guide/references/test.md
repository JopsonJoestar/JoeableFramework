# 验证与交付

## 强制

按实际改变的行为选择验证方式，跨层改动组合验证。检查结果要能说明业务行为、数据状态或契约是否正确。

### 规则和文档

检查修改差异、相对链接、锚点、代码块和示例。规则变化时，用真实任务核对适用范围、推荐做法和例外。修改 Skill 时另用 `skill-creator` 的 `scripts/quick_validate.py` 校验 Skill 目录。纯文档改动按内容验收，无需例行启动应用。

### Java 与公共契约

- 有 Java 测试的 Maven 模块在自身 POM 中声明 `org.springframework.boot:spring-boot-starter-test`，作用域为 `test`，版本由 Spring Boot BOM 管理。日常测试用 JUnit Jupiter，类名以 `Test` 结尾，由 Surefire 运行。日常测试无需外部数据库和中间件。
- 覆盖受影响模块和必要的上游依赖。改动 Starter 公共行为时，根据依赖关系和实际调用补测下游。测试放在接入应用时，单独编译业务模块无法覆盖这些行为。

| 要验证的行为 | 测试边界与断言 |
| --- | --- |
| 业务分支 | 调用真实业务方法，覆盖正常结果、边界值和失败路径。需要时检查未发生后续写入。 |
| HTTP 契约 | 用 MockMvc 调用真实 Controller，可用 Mockito 模拟 Facade。注册对应异常处理器，检查绑定、校验、HTTP 状态、业务码和响应字段。 |
| 跨层流程 | 保留需要验证的真实编排和框架组件，仅替换测试边界外的依赖。验证调用顺序、错误传播和关键副作用。 |

### 持久化与中间件

验证实际 SQL 执行、数据库事务、并发写入或中间件行为时，先打包，再用独立的本地 Docker Compose 项目启动应用和所需服务。使用与应用一致的版本，隔离项目名、端口、数据及卷。仅在任务明确指定时用 H2 或其他替代环境。

服务就绪后，经真实 HTTP、消息或任务入口触发操作，核对响应、数据库记录和相关中间件状态。并发场景验证是否真正发生竞争及最终结果。结束后仅清理本次创建的临时资源，保留已有环境和数据。

### 前端与联动

按[前端工作区说明](../../../../joeable-frontend-modules/joeable-admin-monorepo/README.md#检查与构建)运行类型检查及相关测试。影响构建时执行对应应用构建。交互、权限、路由或视觉变化在浏览器验证关键路径。前后端联动时核对实际发送的请求、响应、界面状态及最终业务结果。使用模拟接口时明确说明覆盖范围。

## 推荐

先跑能直接暴露问题的测试，再扩大到受影响的模块。修复缺陷时优先补能复现原问题的用例。遇到环境限制，区分已验证的逻辑和仍需真实服务确认的行为。

## 示例

- **Admin 业务**　账号和登录测试位于 ECWMS Website。在仓库根目录执行 `mvn -B -pl :joeable-ecwms-website -am test`。涉及真实存储行为时按 [Website 隔离验收步骤](../../../../joeable-website-modules/joeable-ecwms-website/_docker/README.md#部署后验收)打包，使用独立的 Compose 项目名和数据卷。启动前确认 HTTP 和 Redis 的宿主机端口空闲，冲突时仅调整本次验收的端口映射。
- **Security 主体变更**　[Data Scope](../../../../joeable-starter-modules/joeable-starter-data-scope/pom.xml) 和 [Admin](../../../../joeable-logical-modules/joeable-logical-admin/pom.xml) 都使用 Security。仅选 Website 的上游会漏掉 Data Scope。可执行 `mvn -B -pl ':joeable-starter-data-scope,:joeable-ecwms-website' -am test` 覆盖两条依赖链。
- **测试边界**　`SysUserControllerTest` 模拟 Facade 检查参数。`LoginControllerTest` 保留真实 `LoginFacade`、`ProviderManager` 和 `DaoAuthenticationProvider`，模拟表级 Service 与会话存储。模拟成功不能证明数据库回滚或 Redis 撤销成功。
- **前端页面**　在工作区运行 `pnpm run check:type`，选择相关单元测试。改动表格权限后，用允许和拒绝的身份分别核对操作入口。
