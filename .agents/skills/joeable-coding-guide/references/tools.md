# Java 工具与方法

## 强制

### 方法边界

- 简单判空、单字段状态比较、阈值比较、带判空的单次比较直接写在调用处。需要说明含义时用局部变量。即使有多个调用处，也禁止仅为这些表达式新增方法。
- 只把同一组参数传给现成 API，或仅执行一次普通格式转换时，直接调用已有 API。禁止增加同义工具方法。直接在调用处编写判断也须遵循[框架能力复用](backend.md#框架能力复用)。
- 框架约定的访问器和 Bean Validation 校验入口遵循各自契约。跨字段判断在请求入口或业务编排处处理，有独立职责的共用校验可以提取为校验组件。遵循 [Domain 边界](backend.md#数据对象与转换)。表级 Service 对外提供的业务数据操作遵循[业务分层](backend.md#业务分层)。

### 选择工具和依赖

先核对 `null`、空白、返回值、字符集及异常的约定。已有项目实现满足业务契约时优先复用。同一模块内同一种操作统一实现。下表给出常见场景的选择示例，具体 API 必须符合[复用边界](#复用边界)。

| 场景 | 优先选择 |
| --- | --- |
| 字符串判空 | `StrUtil` 等符合空白字符约定的 API |
| 集合为 `null` 时按空集合处理 | `CollUtil.emptyIfNull` |
| 按属性匹配枚举 | `EnumUtil.getBy`，按契约处理未匹配结果 |
| 对象空值处理 | JDK 或 Hutool 已有 API |
| 单字段参数校验 | Bean Validation 字段注解 |
| 时长范围校验 | `@DurationMin`、`@DurationMax`，必填时配合 `@NotNull` |
| 对象字段映射 | 复用相应实体的 [MapStruct Convert](backend.md#数据对象与转换) |

- 编译期依赖必须来自模块直接声明或已有框架明确提供的传递依赖。BOM 只管理版本。确需补充时，由使用模块声明提供该 API 的最小构件，版本归 BOM 管理。禁止为同一操作重复引库。
- 基础操作直接用 JDK，如 `Objects.equals`、`java.time`、`Files` 和 `Base64`。涉及 Spring 参数校验、URI 构造、注解查找等框架语义时，使用对应的 Spring API。
- 字符串、集合、对象等通用工具操作优先使用语义符合业务契约的 Hutool Core。普通文本判空和契约要求的空白转换优先用 `StrUtil`。使用前核对 `hutool-core` 的依赖来源，例如项目的 Core Starter。
- 摘要、密码和协议处理按各自约定使用专用 API。
- 业务耗时统一用 Spring `StopWatch`，每次测量独立创建。用 `start()` 或 `start(阶段名)` 和 `stop()` 记录，通过 `getTotalTimeMillis()` 取总耗时。禁止手工相减、换算时钟值。
- 资源树标识等非安全用途的 MD5 用 Hutool `DigestUtil.md5Hex` 或 Commons Codec `DigestUtils.md5Hex`。已有合适实现时沿用，两者都可用且尚未统一时选 Hutool。都缺少时优先引入 `cn.hutool:hutool-crypto`。
- 密码存储和比对使用 Spring Security `PasswordEncoder`。安全令牌的随机字节用 `SecureRandom` 生成，禁止普通随机数。读取文件和转换字节遵循协议指定的字符集。上传时校验允许的类型和大小，文件类型探测仅作辅助。

### 复用边界

- 保留决定业务结果的判断。例如登录需要根据有效身份数量决定拒绝登录、直接签发令牌或等待选择身份。校验权限、归属、层级及数据范围时，必须保留框架未覆盖的条件。
- 替换前核对缺省值、显式 `null`、空白字符、枚举编码和异常类型。语义不一致时选择等价 API 或保留必要处理。例如按编码匹配枚举时，未知编码原本抛出异常的，不能改为静默返回 `null`。
- 外键 `IN` 的空集合处理和批量写入的逐条结果校验分别遵循[查重与查询](database.md#查重与查询)和[更新字段与并发控制](database.md#更新字段与并发控制)。

## 推荐

- 处理文件流时明确由谁关闭资源。
- 专项处理可复用已有的 Apache Commons 构件，例如用 Commons Compress 处理归档。

## 示例

**正例**　登录锁定截止时间晚于当前 UTC 时间才视为锁定。

```java
LocalDateTime loginLockedUntil = user.getLoginLockedUntil();
LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
if (loginLockedUntil != null && loginLockedUntil.isAfter(now)) {
    return R.fail(ResultCode.UNAUTHENTICATED);
}
```

**反例**　只为同一判断在实体中添加方法。

```java
public boolean isLoginLockedAt(LocalDateTime now) {
    return loginLockedUntil != null && loginLockedUntil.isAfter(now);
}
```

**跨字段校验**　登录入口检查账号密码与票据身份两组凭证互斥。资源的新增、修改和导入共用资源类型与字段组合规则时，在校验组件集中实现。

**工具选择**　判断显示名是否有内容可直接用 `StrUtil.isNotBlank(sysUserName)`。筛选条件需要保留 `value != null && !value.isBlank()` 的语义时，可用 Spring `StringUtils.hasText(value)`。校验并原样传递账号时，调用 `trim` 或 `strip` 会改变请求值。

### 集合缺省值

**正例**　新增权限身份时，绑定层已拒绝显式 `null`，省略额外组织按空列表处理。

```java
List<String> extraOrgIds = CollUtil.emptyIfNull(param.getExtraOrgIds());
```

**反例**　手写同样的空值转换。

```java
List<String> extraOrgIds = param.getExtraOrgIds() == null
        ? List.of()
        : param.getExtraOrgIds();
```

### 时长校验

**正例**　在启用 Bean Validation 的配置类中，直接声明时长必填且至少一秒。

```java
@NotNull
@DurationMin(seconds = 1)
private Duration sessionTtl;
```

**反例**　单独编写方法重复实现已有的字段约束。

```java
public boolean isValidSessionTtl() {
    return sessionTtl != null && sessionTtl.toSeconds() > 0;
}
```
