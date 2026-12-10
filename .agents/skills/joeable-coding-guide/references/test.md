# Java 测试规范

## 强制

### 测试依赖

包含 Java 测试的 Maven 模块必须在自身 POM 中声明 `org.springframework.boot:spring-boot-starter-test`，使用 `test` 作用域。依赖版本由 Spring Boot BOM 管理，JUnit Jupiter 通过 Starter 引入。

### 日常测试

日常测试类使用 `*Test` 命名，执行 `mvn test` 时由 Maven Surefire 运行。业务逻辑和 HTTP 接口契约在免数据库、免中间件的环境中验证。

Controller 测试使用 `MockMvc` 调用真实 Controller，通过 Mockito 模拟 Facade，断言参数绑定、校验结果、HTTP 状态和业务码。项目统一处理异常时，在测试中注册对应的异常处理器。

### 真实服务验收

涉及持久化、事务或中间件行为时，先打包应用，再用 Docker Compose 在独立的本地测试项目中启动应用和所需服务。使用与应用一致的数据库或中间件版本，并隔离验收数据。H2 或其他替代环境仅在任务明确指定时使用。

待服务就绪后，通过实际 HTTP、消息或任务入口触发操作，核对响应和持久化结果。完成后停止本次验收项目。
