# Core 基础能力

Core 定义接口的标准响应、分页模型和校验结果，提供 Jackson 序列化配置及应用日志默认值。它可以在没有 Web 容器的 Spring Boot 应用中独立使用。校验依赖中的 `tomcat-embed-el` 负责表达式求值，不会启动服务器。

## 引入依赖

[配置 Parent 或 BOM](../../getting-started/starter.md) 后，在业务模块中声明以下依赖。

```xml
<dependency>
    <groupId>com.joeableframework</groupId>
    <artifactId>joeable-starter-core</artifactId>
</dependency>
```

如果模块已经引入 Web、MyBatis-Plus、Security 或 Logging，就能通过传递依赖使用 Core。开发 HTTP 接口时，接着配置 [Web](../web/index.md)。

## 标准响应

`R<T>` 用 `code` 表达业务执行结果。`message` 是面向调用方的提示，`data` 承载类型为 `T` 的业务数据。

| 字段 | Java 类型 | 客户端的处理方式 |
| --- | --- | --- |
| `code` | `Integer` | 只有数值 `0` 表示成功 |
| `message` | `String` | 展示处理结果，避免按提示文字分支 |
| `data` | `T` | 成功时读取返回值，失败时按接口约定读取错误详情 |

### 返回成功结果

```java
return R.ok("保存成功");
```

```json
{ "code": 0, "message": "调用成功", "data": "保存成功" }
```

`R.ok(value)` 将参数放入 `data`。操作没有返回值时使用 `R.ok()`。布尔值 `false` 也可以是有效结果，例如[用户停用成功](../../../admin/rights/sys-user.md#启用与停用)。

### 返回失败结果

```java
return R.fail(ResultCode.DUPLICATE_RECORD, "用户代码已存在");
```

```json
{ "code": 4102, "message": "用户代码已存在", "data": null }
```

Web 的标准响应使用 HTTP `200`。先确认请求成功取得标准响应，再判断业务码。校验失败时 `data` 可包含字段错误，批量导入冲突也可以返回明细。完整语义见[业务状态码](./result-codes.md)。

## 分页查询

`PageQuery` 与 `PageResult<T>` 位于 `com.joeableframework.core.domain.page`。查询对象可继承 `PageQuery` 增加筛选条件，控制器使用 `@Valid` 触发校验。

| 参数 | 类型 | 要求 |
| --- | --- | --- |
| `page` | `Integer` | 必填，从 1 开始 |
| `pageSize` | `Integer` | 必填，每页至少 1 条 |

符合条件的记录共有 42 条，每页 20 条，查询第 4 页可得到以下结果。

```json
{
  "code": 0,
  "message": "调用成功",
  "data": { "items": [], "total": 42 }
}
```

`PageResult(List<T>, long)` 复制列表并提供只读视图。列表允许空元素，传入 `null` 列表时 `getItems()` 返回 `null`。`getTotal()` 返回 `Long`，JSON 中的 `total` 为整数。空页建议传空列表，保留总数。

参阅[条件查询与分页](../mybatis-plus/query.md)和[分页序列化测试](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-starter-modules/joeable-starter-core/src/test/java/com/joeableframework/core/domain/page/PageResultJsonTest.java)。

## 审计返回基类

需要展示完整审计信息的列表行或详情可以继承 [AuditResult](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-starter-modules/joeable-starter-core/src/main/java/com/joeableframework/core/domain/result/AuditResult.java)。六个字段与业务字段平铺在同一层，均允许为 `null`。

| 含义 | 创建 | 更新 | Java 类型 |
| --- | --- | --- | --- |
| 操作人 ID | `createId` | `updateId` | `String` |
| 操作人姓名 | `createName` | `updateName` | `String` |
| 操作时间 | `createTime` | `updateTime` | `LocalDateTime` |

`AuditResult` 只定义查询返回字段。业务模块负责按权限选择数据、批量补齐姓名，参见[用户列表与详情](../../../admin/rights/sys-user.md#列表与详情)。`CrudEntity` 继续负责持久化字段和审计填充。查询结果不继承持久化实体，`AuditResult` 不含 `version`、`deleted`。

## 参数校验

Core 提供 Bean Validation、`ValidationError` 和 `ValidationResult`。MVC 的请求参数绑定、字段提示、`InvalidArgumentException` 及异常响应由 [Web Starter](../web/index.md#参数校验) 提供。

## 服务暂不可用

`BusinessException` 和 [ServiceUnavailableException](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-starter-modules/joeable-starter-core/src/main/java/com/joeableframework/core/exception/ServiceUnavailableException.java) 可用于非 Web 代码。HTTP 接口的错误码和响应头见 [Web 异常处理](../web/index.md#服务暂不可用)。

## 接下来

- 需要定义枚举编码、处理日期或金额，请参阅 [JSON 序列化与业务枚举](./json.md)。
- 需要排查运行异常，请参阅[应用日志与运行诊断](./application-logs.md)。
