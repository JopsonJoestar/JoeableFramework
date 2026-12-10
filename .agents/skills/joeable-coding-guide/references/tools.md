# Java 工具类使用规范

## 强制

### 优先复用现成工具并补齐依赖

字符串、集合和对象等通用操作，已有项目实现时优先复用。工具语义符合业务契约时优先使用 Hutool Core。通过 Joeable Core Starter 等明确的编译依赖传递引入 `hutool-core` 后，业务模块可直接使用。摘要、密码、协议和框架操作按对应场景使用专用 API。

缺少所需 API 时，优先补齐包含该 API 的最小 Maven 构件，由 BOM 管理版本。使用模块直接声明缺少的构件。已有框架依赖明确提供该构件时，可沿用现有入口。

**正例**

声明 `hutool-core`，或声明明确提供该工具库的框架依赖，再使用农历转换工具。

```java
import cn.hutool.core.date.ChineseDate;
```

**反例**

仅导入管理 Hutool 版本的 BOM，就在代码中直接使用 `ChineseDate`。

### 普通 MD5 统一使用摘要工具

资源树标识等非安全用途的 MD5 统一使用 `cn.hutool.crypto.digest.DigestUtil.md5Hex(...)` 或 `org.apache.commons.codec.digest.DigestUtils.md5Hex(...)`。模块已有其中一种适用依赖时，复用对应的 API。两种都可用时，沿用模块现有的摘要选型，尚未统一时选 Hutool。两种都缺少时，优先引入 `cn.hutool:hutool-crypto`。

**正例**

只有 `hutool-core` 的模块需要生成资源树 ID 时，先声明 `hutool-crypto`，再按 UTF-8 计算编码的 MD5，得到小写十六进制 ID。

```java
this.id = DigestUtil.md5Hex(code);
```

### 调用工具前必须核对输入和返回语义

调用工具方法前，必须确认其对空值、空文本和返回值的约定。读取文本或转换字节时，使用协议或文件指定的字符集。文件类型探测用于辅助校验，上传时还须检查允许的类型和大小。

**正例**

Admin 复用 Starter 传递引入的 Hutool Core，用 `StrUtil.isNotBlank(sysUserName)` 判断普通文本是否有内容。

```java
boolean hasUserName = StrUtil.isNotBlank(sysUserName);
```

**反例**

输入为 `null` 时，直接调用 `isBlank()` 会抛出 `NullPointerException`。

```java
if (accountName.isBlank()) {
    throw new IllegalArgumentException("Account name is required");
}
```

### 业务耗时统一使用 Spring StopWatch

单段和分段业务耗时统一使用 `org.springframework.util.StopWatch`。计时器按次创建，业务开始前调用 `start()`，业务结束后调用 `stop()`，通过 `getTotalTimeMillis()` 读取总耗时。分段计时用 `start(阶段名)` 标识各阶段。禁止手工读取起止时钟值后相减、换算单位。

## 推荐

### 按场景选用工具

按强制规则和下方场景表选用工具。基础操作直接调用对应的标准 API，通用工具优先选择符合业务契约的 Hutool Core，涉及框架语义时使用对应的 Spring API。

**正例**

复制本地文件时直接用 `Files.copy`。

```java
Files.copy(sourcePath, targetPath, StandardCopyOption.REPLACE_EXISTING);
```

**反例**

对大小不受控的文件先读入整个字节数组再写入。

```java
Files.write(targetPath, Files.readAllBytes(sourcePath));
```

#### 工具选型速查

| 场景 | JDK 和 Spring | Hutool Core |
| --- | --- | --- |
| 日期与计时 | 使用 `java.time` 和 `DateTimeFormatter` 处理日期。业务耗时遵循[业务耗时统一使用 Spring StopWatch](#业务耗时统一使用-spring-stopwatch)。 | `DatePattern` 提供格式常量，`ChineseDate` 用于农历转换，`DateUtil`、`DateTime` 用于适配 `java.util.Date`。`LocalDateTimeUtil` 可用于日期时间转换。 |
| 文件与流 | 使用 `Path`、`Files`、`InputStream`，按流的所有权释放资源。Spring 中可用 `StreamUtils`、`FileCopyUtils`，选用前确认是否关闭传入的流。 | `FileUtil` 提供文件操作，`FileTypeUtil` 根据文件内容特征识别类型。 |
| 字符串、编码与网络 | 使用 `String`、`StandardCharsets`、`java.util.Base64`、`HexFormat`。URI 构造及组件编码用 `UriComponentsBuilder`、`UriUtils`，HTML 文本转义用 `HtmlUtils`，请求与路径处理用 `WebUtils`、`PathPatternParser`。 | 通用文本判空和空白转换优先使用 `StrUtil`。编解码可用 `HexUtil`、`CharsetUtil`、`cn.hutool.core.codec.Base64`。`EscapeUtil` 用于兼容 Escape 编码，`HashUtil` 用于普通散列，`URLUtil`、`NetUtil` 用于 URL 和网络操作。 |
| 对象、类型与注解 | 使用 `Objects` 和 JDK 类型 API。Spring 场景用 `org.springframework.util.ObjectUtils`、`org.springframework.util.ClassUtils`、`ResolvableType`，按注解查找语义选择 `AnnotationUtils` 或 `AnnotatedElementUtils`。 | `ObjectUtil` 提供对象操作，`ReflectUtil`、`TypeUtil`、`ClassUtil`、`ReferenceUtil`、`AnnotationUtil` 用于反射、类型、引用和注解处理。 |
| 数值、随机、标识与校验 | 金额用 `BigDecimal`，普通标识用 `UUID`，正则用 `Pattern`。Spring 方法前置条件可用 `org.springframework.util.Assert`，接口入参校验用 Jakarta Validation。 | `NumberUtil` 提供数值操作，`RandomUtil` 用于普通随机值，`IdUtil` 用于生成约定格式的标识，`ReUtil` 用于正则操作。`IdcardUtil`、`CreditCodeUtil`、`PhoneUtil` 用于格式校验，`DesensitizedUtil` 用于展示脱敏，`cn.hutool.core.lang.Assert` 用于方法前置条件。 |
| 数组与集合 | 使用 `Arrays`、标准集合和 Stream。Spring 集合判空用 `org.springframework.util.CollectionUtils`，需要一键多值时用 `MultiValueMap`。 | `ArrayUtil`、`CollUtil`、`ListUtil`、`IterUtil`、`MapUtil` 用于已有集合操作。限长优先队列用 `BoundedPriorityQueue`，并发集合可选 `ConcurrentHashSet`，双向映射可选 `BiMap`。 |
| 异常 | 根据调用语义选择异常类型，转换第三方异常时保留原始原因。 | `ExceptionUtil` 用于读取异常信息。按下方的异常类型判断第三方调用失败的原因。 |

同名类通过 import 区分所属库，例如 Spring 的 `StringUtils`、Commons Lang 的 `StringUtils`，以及 JDK、Hutool 和 Commons Codec 各自的 `Base64`。Spring 通用工具来自 `org.springframework:spring-core`，Web 工具来自 `org.springframework:spring-web`。

Hutool 的 `DependencyException` 表示依赖问题，`StatefulException` 携带状态码，`UtilException` 表示工具操作失败，`NotInitedException` 表示尚未初始化，`ValidateException` 表示校验失败。转换前应按抛出方约定确认异常和状态码的含义。

**Apache Commons 按需选型**

| Maven 构件 | 需要时选用的能力 |
| --- | --- |
| `org.apache.commons:commons-lang3` | 字符串、对象和数组用 `org.apache.commons.lang3.StringUtils`、`ObjectUtils`、`ArrayUtils`，数值用 `NumberUtils`，旧式日期处理用 `DateUtils`、`DateFormatUtils`，类型与反射用 `ClassUtils`、`FieldUtils`、`MethodUtils`、`org.apache.commons.lang3.reflect.TypeUtils`，普通随机值用 `RandomUtils`、`RandomStringUtils`，正则、断言与异常信息用 `RegExUtils`、`Validate`、`ExceptionUtils`。 |
| `commons-io:commons-io` | 需要 JDK 之外的文件、文件名和流操作时使用 `FileUtils`、`FilenameUtils`、`IOUtils`。 |
| `commons-codec:commons-codec` | 既有协议的编解码与摘要处理可用 `org.apache.commons.codec.binary.Base64`、`Hex`、`URLCodec`、`DigestUtils`。普通 MD5 按[普通 MD5 统一使用摘要工具](#普通-md5-统一使用摘要工具)选型。 |
| `org.apache.commons:commons-compress` | 处理归档和压缩格式时使用 `org.apache.commons.compress.archivers.zip.ZipFile`、`ArchiveStreamFactory`、`CompressorStreamFactory`。 |
| `org.apache.commons:commons-collections4` | 需要标准集合 API 之外的操作时使用 `org.apache.commons.collections4.CollectionUtils`、`ListUtils`、`MapUtils`、`IteratorUtils`、`BidiMap`。 |
| `org.apache.commons:commons-text` | 按输出场景选用 `StringEscapeUtils`，模板占位符替换用 `StringSubstitutor`，命名格式转换用 `CaseUtils`。 |

## 禁止

### 禁止给已有简单操作再加一层同义工具方法

方法只把同一组参数转发给现成 API 时，直接调用现成 API。

**正例**

```java
boolean sameCode = Objects.equals(expectedCode, actualCode);
```

**反例**

```java
public static boolean equals(Object left, Object right) {
    return Objects.equals(left, right);
}
```

### 禁止为同一种操作重复引入工具库

同一个模块内的同一种操作统一使用一种实现。第三方库同时存在时，各自应有明确用途。

**正例**

模块统一用 `java.util.Base64` 编码普通 Base64 文本。

```java
String encodedPayload = Base64.getEncoder().encodeToString(payload);
```

**反例**

同一个模块仅为这项 Base64 编码同时引入 `hutool-core` 和 `commons-codec`，不同调用处各用一套 API。

### 禁止用普通随机数生成安全令牌

安全令牌的随机字节使用 `SecureRandom`，密码存储和比对使用 Spring Security 的 `PasswordEncoder`。普通随机数用于测试数据、随机展示等场景。

**正例**

```java
byte[] tokenBytes = new byte[32];
secureRandom.nextBytes(tokenBytes);
String token = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
```

其中 `secureRandom` 是可复用的 `java.security.SecureRandom` 实例。

**反例**

```java
byte[] tokenBytes = new byte[32];
ThreadLocalRandom.current().nextBytes(tokenBytes);
String token = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
```
