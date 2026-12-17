# 业务状态码

接口返回[标准响应](./index.md#标准响应)后，客户端先判断 `code`。`0` 表示成功，其他值帮助调用方决定下一步操作。登录状态失效、缺少操作权限、服务超时需要分别处理。

| 场景 | 状态码 | 建议处理 |
| --- | --- | --- |
| 未登录或登录已失效 | `4001` | 在受保护请求中提示重新登录 |
| 已登录但权限不足 | `4003` | 核对当前身份和操作权限 |
| 相同业务键已经存在 | `4102` | 核对已有记录，避免重复创建 |
| 并发修改导致版本不匹配 | `4103` | 刷新并对比最新内容 |
| 依赖服务调用超时 | `5004` | 核对服务状态，写入类操作先确认执行结果 |

## 选择返回值

- 未登录或凭证失效使用 `UNAUTHENTICATED`，已登录但无操作权限使用 `FORBIDDEN`。找不到记录使用 `RESOURCE_NOT_FOUND`，确认资源已永久失效时使用 `RESOURCE_GONE`。
- 按版本号更新未命中用 `VERSION_CONFLICT`，数据库锁竞争用 `CONCURRENT_MODIFICATION`。确实无法进一步区分的状态冲突使用 `RESOURCE_CONFLICT`。
- 资源导入校验失败使用 `IMPORT_VALIDATION_FAILED` 并返回 `data.items`。文件内容类型不支持用 `UNSUPPORTED_FILE_TYPE`，HTTP 请求媒体类型不支持用 `UNSUPPORTED_MEDIA_TYPE`。
- MVC 接收请求超时使用 `REQUEST_TIMEOUT`，异步处理超时按 Spring 的 503 使用 `SERVICE_UNAVAILABLE`，调用外部服务超时使用 `DEPENDENCY_TIMEOUT`。上传超限和限流分别对应 `CONTENT_TOO_LARGE` 和 `TOO_MANY_REQUESTS`。客户端收到限流提示后不自动重放写入请求。

| 场景 | 返回示例 |
| --- | --- |
| 业务键重复 | `R.fail(ResultCode.DUPLICATE_RECORD, "用户代码已存在")` |
| 乐观锁版本冲突 | `R.fail(ResultCode.VERSION_CONFLICT)` |
| 删除时仍有关联记录 | `R.fail(ResultCode.RELATED_DATA_EXISTS, "请先删除下级组织")` |
| 分片会话状态不允许写入 | `throw new BusinessException(ResultCode.INVALID_RESOURCE_STATE);` |
| 业务条件不满足 | `R.fail(ResultCode.BUSINESS_RULE_VIOLATION, "角色创建后不允许修改上级角色")` |

在事务中已经写入部分数据，后续写入明确失败时，抛出 `new BusinessException(ResultCode.DATA_WRITE_FAILED, "保存角色授权失败")` 触发回滚。`getResultCode()` 返回枚举，`getCode()` 供操作日志读取数字。保留未识别异常的错误日志和 `5199` 响应。

## 号段与使用边界

[ResultCode](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-starter-modules/joeable-starter-core/src/main/java/com/joeableframework/core/domain/result/ResultCode.java) 直接声明数字。四位码的千位表示分类，百位为 `0` 时对应 HTTP 语义，例如 410 对应 `4010`。百位为 `1–9` 时表示框架扩展码。标准语义见 [IANA 注册表](https://www.iana.org/assignments/http-status-codes/http-status-codes.xhtml) 和 [RFC 9110 第 15 节](https://www.rfc-editor.org/rfc/rfc9110.html#section-15)。

Core 统一维护 `ResultCode`。业务模块直接选择最能说明原因的枚举，使用 `message` 指明业务对象和可执行的处理方式。新增跨模块通用语义时在 Core 补充枚举、契约测试和下方对照表。

| 号段 | 用途 |
| --- | --- |
| `0` | 唯一成功码 |
| `40xx`、`50xx` | 对应 HTTP 4xx、5xx 语义 |
| `4101–4109` | 必填参数、数据状态、重复及并发冲突 |
| `4110–4119` | 层级、关联及数据约束 |
| `4120–4129` | 文件及导入校验 |
| `4130–4139` | 批量操作及任务状态 |
| `4140–4999` | 业务扩展预留 |
| `5101–5109` | 系统处理及依赖故障 |
| `5110–5198`、`5200–5999` | 系统扩展预留 |
| `5199` | 未识别的系统异常 |

`1–999`、`1xxx–3xxx`、`6xxx–9xxx` 和未定义的编码均保留。只有表中已声明的失败枚举可以传给 `R.fail` 和 `BusinessException`。两个入口都拒绝 `SUCCESS`，省略提示时使用枚举的默认值。

## 框架状态码表

HTTP 一列给出原始语义，标准响应的实际 HTTP 状态仍为 `200`。

| 框架枚举 | code | HTTP | 默认提示 |
| --- | ---: | --- | --- |
| `SUCCESS` | 0 | 成功 | 调用成功 |
| `INVALID_ARGUMENT` | 4000 | 400 | 请求参数无效 |
| `UNAUTHENTICATED` | 4001 | 401 | 未登录或登录已失效 |
| `PAYMENT_REQUIRED` | 4002 | 402 | 需要支付 |
| `FORBIDDEN` | 4003 | 403 | 权限不足 |
| `RESOURCE_NOT_FOUND` | 4004 | 404 | 资源不存在 |
| `METHOD_NOT_ALLOWED` | 4005 | 405 | 请求方法不支持 |
| `NOT_ACCEPTABLE` | 4006 | 406 | 不支持请求的响应格式 |
| `PROXY_AUTHENTICATION_REQUIRED` | 4007 | 407 | 需要代理认证 |
| `REQUEST_TIMEOUT` | 4008 | 408 | 请求超时 |
| `RESOURCE_CONFLICT` | 4009 | 409 | 资源状态冲突 |
| `RESOURCE_GONE` | 4010 | 410 | 资源已失效 |
| `LENGTH_REQUIRED` | 4011 | 411 | 缺少请求内容长度 |
| `PRECONDITION_FAILED` | 4012 | 412 | 请求前置条件不满足 |
| `CONTENT_TOO_LARGE` | 4013 | 413 | 请求内容过大 |
| `URI_TOO_LONG` | 4014 | 414 | 请求地址过长 |
| `UNSUPPORTED_MEDIA_TYPE` | 4015 | 415 | 请求内容类型不支持 |
| `RANGE_NOT_SATISFIABLE` | 4016 | 416 | 请求范围无效 |
| `EXPECTATION_FAILED` | 4017 | 417 | 无法满足请求预期 |
| `MISDIRECTED_REQUEST` | 4021 | 421 | 请求发送至错误的服务器 |
| `BUSINESS_RULE_VIOLATION` | 4022 | 422 | 当前操作不符合业务规则 |
| `RESOURCE_LOCKED` | 4023 | 423 | 资源已锁定 |
| `FAILED_DEPENDENCY` | 4024 | 424 | 前置操作失败 |
| `TOO_EARLY` | 4025 | 425 | 请求提交过早 |
| `UPGRADE_REQUIRED` | 4026 | 426 | 需要升级通信协议 |
| `PRECONDITION_REQUIRED` | 4028 | 428 | 缺少请求前置条件 |
| `TOO_MANY_REQUESTS` | 4029 | 429 | 请求过于频繁，请稍后重试 |
| `REQUEST_HEADER_FIELDS_TOO_LARGE` | 4031 | 431 | 请求头过大 |
| `UNAVAILABLE_FOR_LEGAL_REASONS` | 4051 | 451 | 因法律原因无法提供该资源 |
| `REQUIRED_ARGUMENT_MISSING` | 4101 | 框架扩展 | 缺少必填参数 |
| `DUPLICATE_RECORD` | 4102 | 框架扩展 | 记录已存在 |
| `VERSION_CONFLICT` | 4103 | 框架扩展 | 数据已变化，请刷新后重试 |
| `RELATED_DATA_EXISTS` | 4104 | 框架扩展 | 存在关联数据，无法执行当前操作 |
| `INVALID_RESOURCE_STATE` | 4105 | 框架扩展 | 当前数据状态不允许此操作 |
| `RESOURCE_DISABLED` | 4106 | 框架扩展 | 资源已停用 |
| `RESOURCE_PROTECTED` | 4107 | 框架扩展 | 受保护的资源不允许此操作 |
| `DUPLICATE_SUBMISSION` | 4108 | 框架扩展 | 请勿重复提交 |
| `CONCURRENT_MODIFICATION` | 4109 | 框架扩展 | 数据正在被其他请求修改，请稍后重试 |
| `INVALID_HIERARCHY` | 4110 | 框架扩展 | 层级关系不合法 |
| `HIERARCHY_CYCLE` | 4111 | 框架扩展 | 层级关系不能形成循环 |
| `HIERARCHY_DEPTH_EXCEEDED` | 4112 | 框架扩展 | 层级深度已达上限 |
| `SEQUENCE_EXHAUSTED` | 4113 | 框架扩展 | 可用编号已耗尽 |
| `INVALID_REFERENCE` | 4114 | 框架扩展 | 关联数据无效 |
| `DUPLICATE_ITEM` | 4115 | 框架扩展 | 提交的数据存在重复项 |
| `IMMUTABLE_FIELD` | 4116 | 框架扩展 | 指定字段创建后不可修改 |
| `EMPTY_FILE` | 4120 | 框架扩展 | 文件内容为空 |
| `UNSUPPORTED_FILE_TYPE` | 4121 | 框架扩展 | 不支持该文件类型 |
| `FILE_CHECKSUM_MISMATCH` | 4122 | 框架扩展 | 文件完整性校验失败 |
| `UPLOAD_INCOMPLETE` | 4123 | 框架扩展 | 文件尚未上传完成 |
| `IMPORT_VALIDATION_FAILED` | 4124 | 框架扩展 | 导入数据校验失败 |
| `BATCH_SIZE_EXCEEDED` | 4130 | 框架扩展 | 批量操作数量超过限制 |
| `TASK_IN_PROGRESS` | 4131 | 框架扩展 | 任务正在执行中 |
| `TASK_NOT_READY` | 4132 | 框架扩展 | 任务尚未就绪 |
| `TASK_CANCELLED` | 4133 | 框架扩展 | 任务已取消 |
| `INTERNAL_ERROR` | 5000 | 500 | 系统处理失败 |
| `NOT_IMPLEMENTED` | 5001 | 501 | 暂不支持该功能 |
| `DEPENDENCY_ERROR` | 5002 | 502 | 依赖服务调用失败 |
| `SERVICE_UNAVAILABLE` | 5003 | 503 | 服务暂不可用 |
| `DEPENDENCY_TIMEOUT` | 5004 | 504 | 依赖服务调用超时 |
| `HTTP_VERSION_NOT_SUPPORTED` | 5005 | 505 | 不支持该 HTTP 版本 |
| `VARIANT_ALSO_NEGOTIATES` | 5006 | 506 | 服务器内容协商配置错误 |
| `INSUFFICIENT_STORAGE` | 5007 | 507 | 存储空间不足 |
| `LOOP_DETECTED` | 5008 | 508 | 检测到循环依赖 |
| `NETWORK_AUTHENTICATION_REQUIRED` | 5011 | 511 | 需要网络认证 |
| `DATA_WRITE_FAILED` | 5101 | 框架扩展 | 数据写入失败 |
| `DATA_READ_FAILED` | 5102 | 框架扩展 | 数据读取失败 |
| `DATA_INCONSISTENT` | 5103 | 框架扩展 | 数据一致性异常 |
| `CONFIGURATION_ERROR` | 5104 | 框架扩展 | 系统配置异常 |
| `FILE_STORAGE_ERROR` | 5105 | 框架扩展 | 文件存储失败 |
| `FILE_PROCESSING_FAILED` | 5106 | 框架扩展 | 文件处理失败 |
| `TASK_SUBMISSION_FAILED` | 5107 | 框架扩展 | 任务提交失败 |
| `TASK_EXECUTION_FAILED` | 5108 | 框架扩展 | 任务执行失败 |
| `INVALID_DEPENDENCY_RESPONSE` | 5109 | 框架扩展 | 依赖服务返回数据异常 |
| `UNKNOWN_ERROR` | 5199 | 框架扩展 | 系统异常，请稍后重试 |

HTTP 402 仅保留对应语义。未使用的 418、已废弃的 510 及未分配的状态不设专属枚举。MVC 对可以输出标准响应但未单独映射的 4xx、5xx 分别使用 `4000`、`5000`。

显式返回 `R.fail(ResultCode.NOT_ACCEPTABLE)` 可得到 `200 / 4006`。实际内容协商失败时保留 HTTP `406` 和空响应体。下载、流式响应、应用明确指定的特殊响应、已提交的响应以及容器或网关直接产生的错误沿用实际 HTTP 状态。

客户端如何处理应用级错误见 [ECWMS 请求与异常处理](../../../ecwms/development/requests.md)。
