# Java 后端

## 强制

### 业务分层

HTTP 业务沿 `Controller → Facade → Service → Mapper` 调用。业务类放在 `modules.<业务域>` 下。

| 包 | 类型 | 职责 |
| --- | --- | --- |
| `controller` | `<业务名>Controller` | 绑定请求，执行 Bean Validation、入口权限校验和 HTTP 响应映射。 |
| `facade`、`facade.impl` | `I<业务名>Facade`、`<业务名>Facade` | 按可信身份校验归属、主从关系和状态，编排 Service、远程调用和完整业务事务。 |
| `service`、`service.impl` | `I<表业务名>Service`、`<表业务名>Service` | 封装所属表的筛选、排序、分页、查询和条件写入。 |
| `mapper` | `<表业务名>Mapper` | 执行 SQL 并映射结果。 |

- 每张需要直接访问的持久化表只对应一个 Mapper 和一套 Service 接口及实现。主表、明细表分别维护。联表查询归返回主对象所属的表，按需返回独立读模型。禁止按登录、报表等使用场景给同一张表另建一套。
- 新增或修改表级代码时，先核对[实体、Mapper 和 Service 继承链](database.md#表级继承与映射)。框架要求的适配器按框架接口实现，持久化操作仍复用表级 Service。
- 消息入口负责解码、确认和重试，任务入口负责触发和领取，适配后交由 Facade 处理业务。遵守协议约定的确认与事务提交顺序。
- 已有方法满足契约时直接复用。提取方法前核对[方法边界](tools.md#方法边界)，处理写入失败时核对[事务与回滚](database.md#事务与回滚)。

### 接口和命名

- 路径为 `/<业务模块>/<业务对象>/<操作>`，全小写，多词用短横线连接。类级 `@RequestMapping` 声明模块和对象，模块取 `modules` 下的业务域。方法级声明操作，通用路径引用 `RequestPathConstant`，专用动作直接声明操作路径。查询用 `GET`，写入用 `POST`。
- 已有接口按契约绑定参数，禁止仅根据参数数量改变绑定方式。约定从 HTTP 请求头读取的参数用 `@RequestHeader`。
- Controller 接收一至两个独立的简单非敏感参数时，优先使用 `@RequestParam` 直接声明参数及校验约束。
- GET 分页或结构化查询用 `@Valid @ModelAttribute` 绑定查询参数。POST 写入结构化数据、需要跨字段校验或包含密码等敏感字段时，用 `@Valid @RequestBody` 绑定请求体。
- 同一布尔状态共用一个写入接口。`/enabled` 用 `enabled` 表达启停，`/audit` 用 `audit` 表达审核和撤审。必填布尔值用 `Boolean` 和 `@NotNull`，接受 `false`。
- Controller 与 Facade 的同一动作使用相同方法名，格式为 `do<动作>[用途或条件]`。`do` 小写，后续词组使用大驼峰。自定义 Service 方法用小驼峰，以数据操作动词开头，按需补充用途和 `By<条件>`。继承方法沿用原 API。

| 操作 | Controller 和 Facade | Service |
| --- | --- | --- |
| 分页、列表、单笔 | `doPageGrid`、`doList*`、`doGetById` 或 `doGetBy<条件>` | `listPage`、`list*`、`get*`，按需扩展条件 |
| 新增、编辑 | `doCreate`、`doUpdateById` | 自定义插入用 `insert*`，更新按[写入范围](database.md#更新字段与并发控制)选择 |
| 删除 | `doDeleteById`、`doDeleteByIds` | `deleteById`、`deleteByIds` 或 `delete*` |
| 启停、审核、重置密码 | `doEnabledById`、`doAuditById`、`doResetPwd` | `update*` 明确写入内容和条件 |
| 导入、导出、打印 | `doImport`、`doExport`、`doPrint` | 按实际数据操作命名 |

计数和存在性查询分别用 `count*`、`exists*`。只有实际使用行锁的查询才可加 `ForUpdate` 后缀。

### 功能权限码

- 功能权限码必须按 `<工程>:<模块名>:<业务对象>:<动作>` 命名。四段均用大驼峰，使用半角冒号分隔，大小写敏感。工程取业务代码所属工程的业务名，例如 `joeable-logical-admin` 取 `Admin`。
- 接口权限码的后三段按[接口路径](#接口和命名)逐段转换，去掉短横线并将各单词首字母大写。使用实际动作路径，不能直接使用 Java 方法名。菜单和按钮按实际授权动作命名。
- 后端鉴权注解、`sys_res.permission`、前端权限判断和验收数据必须使用完全相同的权限码。

### 数据对象与转换

- 接口 DTO、实体和内部数据模型用 Lombok 类和 JavaBean 访问器。可变对象用 `@Getter`、`@Setter`，不变对象用 `@Value`，按需提供构造器处理校验和集合复制。保留既有链式 setter 的接口契约。
- 数据对象中可用基本类型表示的属性、RPC 中对应的入参和返回值都用包装类型。局部计算优先使用基本类型。
- 字段名、方法名和参数名要表达业务含义。同一资源沿用一致的业务前缀，公开的 Java 字段、JSON 键和前端字段同名。数据对象的类和字段用 OpenAPI `@Schema(description = "...")` 说明业务含义，按契约填写 `example` 和 `defaultValue`。
- 单字段校验写在字段声明处，公共约束放在声明字段的基类。只有明确要求先规范化再校验的输入，才在赋值时转换。
- 必填属性由调用方显式赋值，在构造或入参边界校验。可选属性缺省且无约定默认值时保留 `null`。`false` 和 `0` 按实际传值校验，不能当作缺省值。空字符串按字段契约处理。
- 接口约定的默认值在参数绑定、创建映射或业务入口应用，取值和生效条件与接口文档保持一致。
- 入参放在对应业务域的 `domain.dto.param`。分页用 `<业务名>PageQuery extends PageQuery`，非分页超过两个筛选条件时用专用类型，禁止用 `Map` 代替。创建、完整编辑和专用操作分别用 `CreateParam`、`UpdateParam`、`<动作>Param` 后缀。
- 需要实体转换时，每个实体在 `convert` 包维护一个 MapStruct 接口 `<实体名>Convert`，集中创建、编辑、列表和详情映射。编辑用 `@MappingTarget` 合并允许修改的字段，按契约处理空值。固定初值用 `constant`，约定缺省值用 `defaultValue`。依赖身份、状态、配置的赋值和密码编码由 Facade 处理。

### 工程约定

- 普通业务类用 Lombok `@Slf4j` 的 `log`，固定日志类别沿用命名 Logger。控制台输出交给 `ConsoleAppender`，禁止用 `System.out`、`System.err` 或 `printStackTrace()` 记录日志。
- 共享常量放在所属模块的 `constant` 包，常量类以 `Constant` 结尾。仅在类内使用的常量就近声明。

### 显式配置线程池

- 优先复用满足业务需求的现有执行器。
- Spring 应用需要新建普通线程池时，使用 `ThreadPoolTaskExecutor`，注册为 Spring Bean。
- 纯 Java 场景或需要自行管理生命周期时，使用 `ThreadPoolExecutor`，由创建方负责关闭。
- 禁止使用 `Executors` 工厂创建线程池。
- 新建普通线程池时，必须显式配置核心线程数、最大线程数、队列容量和拒绝策略。
- 调度线程池使用无界延迟队列时，必须在提交端限制待调度任务数量。

## 推荐

- 实体用业务名。非分页查询用 `<业务名><用途>Query`。输出按用途选 `Row`、`Detail`、`Tree`、`Option`、`Result` 或 `Report`。列表和详情字段契约相同时复用 `Row`。

## 示例

- **权限码**　`GET /rights/sys-user/page` 对应 `Admin:Rights:SysUser:Page`，`POST /rights/sys-user/reset-pwd` 对应 `Admin:Rights:SysUser:ResetPwd`。禁止使用 `admin:user:page` 或 `Admin:Rights:SysUser:DoPageGrid`。

- **参数绑定**　在 `SysUserController` 的 `/rights/sys-user` 下，`GET /page` 用 `@Valid @ModelAttribute` 绑定 `SysUserPageQuery`，`POST /delete-by-id` 用 `@RequestParam` 接收 `sysUserId`。`POST /enabled` 将 `sysUserId` 和 `enabled` 作为一个 `SysUserEnabledParam`，用 `@Valid @RequestBody` 接收。
- **权限身份查询**　`LoginFacade` 调用 `ISysRightsService.listBySysUserId`，`SysRightsService` 通过 `getBaseMapper()` 调用 `SysRightsMapper`。以 `sys_rights` 为主表关联用户、组织、角色，返回 `SysRightsDetail`。按登录场景另建 `LoginRightsMapper` 会重复表级职责。
- **资料编辑**　`POST /rights/sys-user/update-by-id` 进入 `doUpdateById`。Facade 读出用户，通过 `SysUserConvert` 合并表单，再[保存完整状态](database.md#示例)。用户不存在和写入未命中分别按[账号契约](../../../../joeable-logical-modules/joeable-logical-admin/_document/sys-user.md#写入规则)处理。
- **输入差异**　[创建账号](../../../../joeable-logical-modules/joeable-logical-admin/_document/sys-user.md#账号维护)会去除账号首尾空白。[登录](../../../../joeable-logical-modules/joeable-logical-admin/_document/sys-login.md)直接校验并传递原值，`"  Account  "` 的大小写和空格均保留。
