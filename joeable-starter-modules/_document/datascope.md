# MyBatis 查询数据权限

在使用 Starter Parent 或 BOM 的应用中加入以下依赖。它会引入 MyBatis-Plus 和 Security Starter，数据库驱动由应用选择。

```xml
<dependency>
    <groupId>com.joeableframework</groupId>
    <artifactId>joeable-starter-data-scope</artifactId>
</dependency>
```

在 Facade 或 Service 的公开方法上声明 `@DataScope`，方法内通过 MyBatis 执行的多条同步查询都使用该规则。也可标在类上，方法声明优先。通过 Spring Bean 代理调用这些方法。异步任务在自己的线程中调用带注解的 Spring Bean。

```java
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.datascope.authorization.DataScopeEnum;
import com.joeableframework.datascope.authorization.DataScopeProvider;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
class CatalogFacade {
    private final CatalogItemMapper mapper;

    CatalogFacade(CatalogItemMapper mapper) {
        this.mapper = mapper;
    }

    @DataScope(orgColumn = "sys_org_code", userColumn = "create_id", ignoreTables = "catalog_category")
    public List<CatalogItem> listVisible() {
        return mapper.selectList(null);
    }
}

@Configuration(proxyBeanMethods = false)
@Profile("data-scope-demo")
class DemoDataScopeConfiguration {
    @Bean
    DataScopeProvider dataScopeProvider() {
        return (statementId, loginUser) -> "OPERATOR".equals(loginUser.getSysRoleCode())
                ? DataScopeEnum.SUBTREE : null;
    }
}
```

为示例业务表添加 `sys_org_code`，或将 `orgColumn` 指向实际的组织编码列。`userColumn` 指定实际的用户列。Starter 从安全上下文取得已认证的 `LoginUserDetails`，应用的 `DataScopeProvider` 根据该主体和 MyBatis 语句选择范围。已有接入迁移为 `DataScopeEnum resolve(String mappedStatementId, LoginUserDetails loginUser)`。

| `DataScopeEnum` | 编码 | 主表过滤条件 |
|---|---|---|
| `SELF` | `"1"` | 用户列等于当前登录人的 `sysUserId` |
| `DEPARTMENT` | `"2"` | 组织列等于当前登录组织的 `sysOrgCode` |
| `SUBTREE` | `"3"` | 组织列按当前登录组织编码匹配前缀，例如 `sys_org_code LIKE '001%'` |
| `ALL` | `"9"` | Provider 为已认证的登录用户显式授予全量范围 |

`DataScopeEnum` 通过 `@EnumValue` 和 `@JsonValue` 使用表中的字符串编码。JSON 输入按编码精确匹配，拒绝数字、枚举序号和未知值。未声明 `@DataScope` 的管理查询仍按原有 SQL 执行。

Java 接入方使用 `DataScopeEnum.getCode()` 读取编码，使用 `DataScopeEnum.fromCode(Object)` 转换编码。传入 `null`、数字或未知编码会抛出 `IllegalArgumentException`。升级时同步调整调用方和 Mapper 表达式并重新编译。`DATA_SCOPE` 的展示名称和颜色由 [Admin 数据字典](../../joeable-logical-modules/joeable-logical-admin/_document/sys-dict.md) 维护，调整名称不改变授权。Provider 可返回 `null` 拒绝访问。缺少已认证的主体、Provider、范围类型，或者该范围所需的值缺失或非法时，受保护查询返回零行，分页总数为 `0`。

`DataScopeProvider.resolveExtraOrgCodes(String mappedStatementId, LoginUserDetails loginUser)` 默认读取 `LoginUserDetails.getSysOrgCodes()`。应用可覆盖该方法，按语句收窄额外组织范围，例如返回空集合。对有效的基础范围，Starter 按登录主体的组织编码原值匹配。仅本部门使用 `=`，额外组织使用 `IN`。查询条件为 `原查询条件 AND（基础范围 OR 额外组织）`，列表和分页计数使用同一条件。

本人、仅部门和额外组织的等值匹配接受 1–64 位 ASCII 字母、数字、下划线或连字符。部门及下级的前缀由 1–16 个三位数字段组成，每段为 `001` 至 `999`。业务表记录所属组织的完整编码，归属原路径的历史数据也参与前缀匹配。 [Admin 组织编码规则](../../joeable-logical-modules/joeable-logical-admin/_document/sys-org.md)

数据库按组织列的排序规则比较编码。组织编码应在该规则下唯一。如果应用允许仅大小写不同的组织编码，业务表的组织列须采用区分大小写的排序规则。

首版支持直接查表和普通的 `INNER JOIN`、`LEFT JOIN`，过滤主表，查询结果映射为扁平对象。关联表的数据权限和写入权限由业务处理。`ignoreTables` 仅用于单表查询，按 SQL 中的表名精确匹配，保留大小写、限定名和引用符。子查询、CTE、集合查询、游标和独立分页 `countId` 会被拒绝。分页使用 MyBatis-Plus 的自动计数。自建 `SqlSessionFactory` 时，应装配 Spring 容器中的 `MybatisPlusInterceptor`。
