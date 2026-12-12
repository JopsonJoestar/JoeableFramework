# Java 工具与方法

## 强制

### 方法边界

- 简单判空、单字段状态比较、阈值比较、带判空的单次比较直接写在调用处。需要说明含义时用局部变量。即使有多个调用处，也禁止仅为这些表达式新增方法。
- 只把同一组参数传给现成 API，或仅执行一次普通格式转换时，直接调用已有 API。禁止增加同义工具方法。
- 框架约定的访问器、Bean Validation 校验入口、具有独立职责的跨字段业务校验按各自契约实现。表级 Service 对外提供的业务数据操作遵循[业务分层](backend.md#业务分层)。

### 选择工具和依赖

先核对 `null`、空白、返回值、字符集及异常的约定。已有项目实现满足业务契约时优先复用。同一模块内同一种操作统一实现。

- 编译期依赖必须来自模块直接声明或已有框架明确提供的传递依赖。BOM 只管理版本。确需补充时，由使用模块声明提供该 API 的最小构件，版本归 BOM 管理。禁止为同一操作重复引库。
- 基础操作直接用 JDK，如 `Objects.equals`、`java.time`、`Files` 和 `Base64`。涉及 Spring 参数校验、URI 构造、注解查找等框架语义时，使用对应的 Spring API。
- 字符串、集合、对象等通用工具操作优先使用语义符合业务契约的 Hutool Core。普通文本判空和契约要求的空白转换优先用 `StrUtil`。使用前核对 `hutool-core` 的依赖来源，例如项目的 Core Starter。
- 摘要、密码和协议处理按各自约定使用专用 API。
- 业务耗时统一用 Spring `StopWatch`，每次测量独立创建。用 `start()` 或 `start(阶段名)` 和 `stop()` 记录，通过 `getTotalTimeMillis()` 取总耗时。禁止手工相减、换算时钟值。
- 资源树标识等非安全用途的 MD5 用 Hutool `DigestUtil.md5Hex` 或 Commons Codec `DigestUtils.md5Hex`。已有合适实现时沿用，两者都可用且尚未统一时选 Hutool。都缺少时优先引入 `cn.hutool:hutool-crypto`。
- 密码存储和比对使用 Spring Security `PasswordEncoder`。安全令牌的随机字节用 `SecureRandom` 生成，禁止普通随机数。读取文件和转换字节遵循协议指定的字符集。上传时校验允许的类型和大小，文件类型探测仅作辅助。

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

**保留独立校验**　`LoginParam.isValidLoginRequest()` 校验账号密码与票据身份两组输入的互斥关系，属于跨字段 Bean Validation 入口。

**工具选择**　判断显示名是否有内容可直接用 `StrUtil.isNotBlank(sysUserName)`。校验并原样传递账号时，调用 `trim` 或 `strip` 会改变请求值。
