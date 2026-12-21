# JSON 序列化与业务枚举

前后端交换日期、金额和选项时，先约定字段的类型和格式。例如，组织类型用字符串 `"C"` 传递，界面根据编码查询名称和颜色。

## Jackson 默认值

类路径包含 Jackson 3 的 `JsonMapper` 和 Spring Boot 的 `JsonMapperBuilderCustomizer` 时，Core 注册[序列化配置](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-starter-modules/joeable-starter-core/src/main/java/com/joeableframework/core/config/JacksonAutoConfiguration.java)。默认地区为中国，时区采用应用进程的默认时区。

| Java 值 | JSON 示例 | 约定 |
| --- | --- | --- |
| `LocalDate` | `"2026-05-08"` | 年、月、日 |
| `LocalTime` | `"09:30:00"` | 24 小时制，精确到秒 |
| `LocalDateTime` | `"2026-05-08 09:30:00"` | 日期与时间之间用空格 |
| `BigDecimal("120.5000")` | `120.5` | 输出普通十进制数字，移除末尾无意义的零 |
| 值为空的普通属性 | `null` | 默认保留属性 |

以上三种本地日期与时间类型使用严格解析。`LocalDateTime` 本身不携带偏移量，涉及跨时区的接口需要另行约定时区，例如 [Admin 操作日志](../../../admin/logging/sys-log.md) 使用 UTC。查询字符串和表单参数由 [MVC 绑定](../web/index.md#请求绑定与跨域)处理。

## 业务枚举

独立业务枚举采用 `XxxEnum` 命名，实现 [`IBaseEnum<T>`](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-starter-modules/joeable-starter-core/src/main/java/com/joeableframework/core/enums/IBaseEnum.java)。`getCode()` 返回声明类型的稳定编码，内置字典支持 `String` 和 `Integer`，`getLabel()` 返回默认名称，`getColor()` 默认返回 `null`。业务判断使用枚举常量，展示配置不能改变编码含义。

需要同步为内置字典时，给枚举添加 [@SysDict](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-starter-modules/joeable-starter-core/src/main/java/com/joeableframework/core/annotation/SysDict.java)，例如 `@SysDict(code = "SYS_ORG_TYPE", label = "组织类型")`。注解的编码标识整本字典，每个枚举项的编码标识一条明细。Core 定义枚举契约及跨模块共用的枚举，发现和同步由 [Admin 数据字典](../../../admin/basedata/sys-dict.md) 负责。

[ImportStatusEnum](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-starter-modules/joeable-starter-core/src/main/java/com/joeableframework/core/enums/ImportStatusEnum.java) 表示一条导入明细的处理状态，字典编码为 `IMPORT_STATUS`。各模块按业务选择适用的状态，整批响应仍由各自接口定义。

| 状态 | [资源导入](../../../admin/rights/sys-res.md#json-导入) | [内置资料导入](../../../ecwms/development/index.md#builtin) |
| --- | --- | --- |
| `CREATE` 新增 | 新建节点 | 写入缺失资料 |
| `UPDATE` 更新 | 不适用 | 已授权并选择覆盖时更新有差异的标准字段 |
| `SKIP` 跳过 | 保留已存在的节点 | 资料相同或未选择覆盖 |
| `CONFLICT` 冲突 | 取消整批导入 | 不适用 |
| `RESTRICTED` 受限 | 不适用 | 当前行因引用或基准单位限制无法写入，其余可执行行继续处理 |

参考 [SysOrgTypeEnum](https://github.com/JopsonJoestar/JoeableFramework/blob/main/joeable-logical-modules/joeable-logical-admin/src/main/java/com/joeableframework/admin/common/enums/SysOrgTypeEnum.java)。数据库字段用 `@EnumValue` 映射原编码，JSON 用 `@JsonValue` 和带 `@JsonCreator` 的 `fromCode(Object)` 精确转换。业务接口按声明类型交换编码，不按序号查找，也不把数字和字符串相互转换。例如 [出库状态](../../../ecwms/database/enums.md#locout-status) 接受数字 `70`，拒绝字符串 `"70"`。字符串须精确匹配大小写及空白。登录状态、资源树及 `ResultCode` 使用各自的协议，不同步到字典。

## 在页面上展示

以公司和部门为例，业务接口分别使用 `C` 和 `D`。保存组织时提交编码，页面用 [Joeable UI 字典组件](../../frontend/components/joeable.md#字典和列表)显示标签。管理员修改显示名称后，程序仍按原编码判断组织类型。

接入自定义枚举时，至少测试合法编码往返、未知值和大小写不匹配三种情况。若选项需要后台维护，再检查[枚举同步](../../../admin/basedata/sys-dict.md#枚举同步)是否保留已配置的名称和颜色。
