package com.joeableframework.datascope.interceptor;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.ParameterUtils;
import com.baomidou.mybatisplus.core.toolkit.PluginUtils;
import com.baomidou.mybatisplus.extension.parser.JsqlParserGlobal;
import com.baomidou.mybatisplus.extension.plugins.inner.InnerInterceptor;
import com.joeableframework.datascope.annotation.DataScope;
import com.joeableframework.datascope.aop.DataScopeContext;
import com.joeableframework.datascope.authorization.DataScopeEnum;
import com.joeableframework.datascope.authorization.DataScopeProvider;
import com.joeableframework.datascope.authorization.SysOrgCodePath;
import com.joeableframework.mybatisplus.util.MyBatisUtil;
import com.joeableframework.security.principal.LoginUserDetails;
import com.joeableframework.security.util.SecurityUtil;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.StringValue;
import net.sf.jsqlparser.expression.operators.conditional.AndExpression;
import net.sf.jsqlparser.expression.operators.conditional.OrExpression;
import net.sf.jsqlparser.expression.operators.relational.EqualsTo;
import net.sf.jsqlparser.expression.operators.relational.InExpression;
import net.sf.jsqlparser.expression.operators.relational.LikeExpression;
import net.sf.jsqlparser.expression.operators.relational.ParenthesedExpressionList;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.parser.Node;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.select.Join;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.Select;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.executor.statement.StatementHandler;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.SqlCommandType;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.util.CollectionUtils;

import java.sql.Connection;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

public final class DataScopeInnerInterceptor implements InnerInterceptor {

    private static final Pattern COLUMN_NAME = Pattern.compile("[a-zA-Z_][a-zA-Z0-9_]*");
    private static final Pattern AUTHORIZATION_VALUE = Pattern.compile("[a-zA-Z0-9_-]{1,64}");
    private static final String PROCESSED_PARAMETER = "__joeableDataScopeProcessed";
    private static final Object PROCESSED = new Object();

    private final DataScopeContext dataScopeContext;
    private final ObjectProvider<DataScopeProvider> dataScopeProviders;

    public DataScopeInnerInterceptor(DataScopeContext dataScopeContext,
                                     ObjectProvider<DataScopeProvider> dataScopeProviders) {
        this.dataScopeContext = dataScopeContext;
        this.dataScopeProviders = dataScopeProviders;
    }

    @Override
    public boolean willDoQuery(Executor executor, MappedStatement statement, Object parameter, RowBounds rowBounds,
                               ResultHandler resultHandler, BoundSql boundSql) {
        DataScope rule = dataScopeContext.getCurrentScope();
        if (rule == null) {
            return true;
        }

        var page = ParameterUtils.findPage(parameter);
        if (page.map(IPage::countId).filter(countId -> !countId.isBlank()).isPresent()) {
            throw new IllegalStateException("Data-scoped queries cannot use a custom countId");
        }
        if (statement.getResultMaps().stream().anyMatch(resultMap -> resultMap.hasNestedQueries()
                || resultMap.hasNestedResultMaps() || resultMap.getDiscriminator() != null)) {
            throw new IllegalStateException("Data-scoped queries require flat result mappings");
        }

        PlainSelect select = parseSelect(boundSql.getSql(), statement.getId());
        Table mainTable = (Table) select.getFromItem();
        boolean publicTable = CollectionUtils.isEmpty(select.getJoins())
                && Arrays.asList(rule.ignoreTables()).contains(mainTable.getFullyQualifiedName());
        if (!publicTable && !applyScope(select, mainTable, rule, statement.getId())) {
            page.ifPresent(result -> result.setTotal(0));
            return false;
        }

        PluginUtils.mpBoundSql(boundSql).sql(select.toString());
        // MyBatis-Plus copies the marker into the generated pagination count's BoundSql.
        boundSql.setAdditionalParameter(PROCESSED_PARAMETER, PROCESSED);
        return true;
    }

    private boolean applyScope(PlainSelect select, Table mainTable, DataScope rule, String mappedStatementId) {
        LoginUserDetails loginUser = SecurityUtil.getLoginUser().orElse(null);
        if (loginUser == null) {
            return false;
        }
        DataScopeProvider scopeProvider = dataScopeProviders.getIfAvailable();
        DataScopeEnum scope = scopeProvider == null ? null : scopeProvider.resolve(mappedStatementId, loginUser);
        if (scope == null) {
            return false;
        }
        Expression filter = scopeFilter(rule, mainTable, scope, loginUser);
        if (filter == null) {
            return scope == DataScopeEnum.ALL;
        }
        var extraOrgCodes = scopeProvider.resolveExtraOrgCodes(mappedStatementId, loginUser);
        List<StringValue> extraOrgValues = extraOrgCodes == null ? List.of() : extraOrgCodes.stream()
                .filter(DataScopeInnerInterceptor::isAuthorizationValue)
                .map(StringValue::new)
                .toList();
        if (!extraOrgValues.isEmpty()) {
            var extraOrgFilter = new InExpression(
                    MyBatisUtil.buildColumn(mainTable, validateColumn(rule.orgColumn())),
                    new ParenthesedExpressionList<>(extraOrgValues));
            filter = new OrExpression(filter, extraOrgFilter);
        }
        Expression where = select.getWhere();
        select.setWhere(where == null ? filter
                : new AndExpression(new ParenthesedExpressionList<>(where), new ParenthesedExpressionList<>(filter)));
        return true;
    }

    @Override
    public void beforePrepare(StatementHandler handler, Connection connection, Integer transactionTimeout) {
        requireProcessedQuery(handler);
    }

    @Override
    public void beforeGetBoundSql(StatementHandler handler) {
        requireProcessedQuery(handler);
    }

    private void requireProcessedQuery(StatementHandler handler) {
        if (dataScopeContext.getCurrentScope() == null) {
            return;
        }
        PluginUtils.MPStatementHandler statementHandler = PluginUtils.mpStatementHandler(handler);
        MappedStatement statement = statementHandler.mappedStatement();
        if (statement.getSqlCommandType() == SqlCommandType.SELECT
                && statementHandler.mPBoundSql().additionalParameters().get(PROCESSED_PARAMETER) != PROCESSED) {
            throw new IllegalStateException("Query did not pass data scope filtering: " + statement.getId());
        }
    }

    private static PlainSelect parseSelect(String sql, String mappedStatementId) {
        try {
            if (CCJSqlParserUtil.parse(sql, JsqlParserGlobal.getExecutorService(), null) instanceof PlainSelect select
                    && select.getFromItem() instanceof Table table
                    && isDirectTable(table)
                    && CollectionUtils.isEmpty(select.getWithItemsList())
                    && CollectionUtils.isEmpty(select.getIntoTables())
                    && select.getIntoTempTable() == null
                    && select.getOracleHierarchical() == null
                    && (CollectionUtils.isEmpty(select.getJoins())
                            || select.getJoins().stream().allMatch(DataScopeInnerInterceptor::isSupportedJoin))
                    && select.getASTNode() != null
                    && !containsNestedSelect(select.getASTNode(), select)) {
                return select;
            }
        } catch (JSQLParserException ignored) {
            // Report the mapper identifier without including the SQL or its values.
        }
        throw new IllegalStateException("Unsupported data-scoped query: " + mappedStatementId);
    }

    private static boolean isSupportedJoin(Join join) {
        return join.getFromItem() instanceof Table table
                && isDirectTable(table)
                && (join.isInnerJoin() || join.isLeft())
                && !join.isNatural()
                && !join.isAsOf()
                && !join.isStraight()
                && !join.isApply()
                && !join.isSemi()
                && !join.isAny()
                && !join.isAll()
                && !join.isGlobal()
                && !join.isSimple()
                && !join.isFetch()
                && !join.isWindowJoin()
                && !join.getOnExpressions().isEmpty()
                && CollectionUtils.isEmpty(join.getUsingColumns());
    }

    private static boolean isDirectTable(Table table) {
        String name = table.getName();
        return name != null && !name.isBlank() && !table.isTableVariable()
                && table.getPivot() == null && table.getUnPivot() == null;
    }

    private static boolean containsNestedSelect(Node node, PlainSelect root) {
        if (node.jjtGetValue() instanceof Select select && select != root) {
            return true;
        }
        for (int index = 0; index < node.jjtGetNumChildren(); index++) {
            if (containsNestedSelect(node.jjtGetChild(index), root)) {
                return true;
            }
        }
        return false;
    }

    private static Expression scopeFilter(DataScope rule, Table table, DataScopeEnum scope, LoginUserDetails loginUser) {
        String sysUserId = loginUser.getSysUserId();
        String sysOrgCode = loginUser.getSysOrgCode();
        return switch (scope) {
            case SELF -> {
                if (!isAuthorizationValue(sysUserId) || rule.selfWithinOrg() && !isAuthorizationValue(sysOrgCode)) {
                    yield null;
                }
                var owner = new EqualsTo(MyBatisUtil.buildColumn(table, validateColumn(rule.userColumn())),
                        new StringValue(sysUserId));
                yield rule.selfWithinOrg() ? new AndExpression(owner, new EqualsTo(
                        MyBatisUtil.buildColumn(table, validateColumn(rule.orgColumn())), new StringValue(sysOrgCode))) : owner;
            }
            case DEPARTMENT -> !isAuthorizationValue(sysOrgCode) ? null : new EqualsTo(
                    MyBatisUtil.buildColumn(table, validateColumn(rule.orgColumn())),
                    new StringValue(sysOrgCode));
            case SUBTREE -> !SysOrgCodePath.isValid(sysOrgCode) ? null
                    : new LikeExpression()
                            .withLeftExpression(MyBatisUtil.buildColumn(table, validateColumn(rule.orgColumn())))
                            .withRightExpression(new StringValue(sysOrgCode + "%"));
            case ALL -> null;
        };
    }

    private static boolean isAuthorizationValue(String value) {
        return value != null && AUTHORIZATION_VALUE.matcher(value).matches();
    }

    private static String validateColumn(String columnName) {
        if (!COLUMN_NAME.matcher(columnName).matches()) {
            throw new IllegalArgumentException("Data scope columns must be simple SQL identifiers");
        }
        return columnName;
    }
}
