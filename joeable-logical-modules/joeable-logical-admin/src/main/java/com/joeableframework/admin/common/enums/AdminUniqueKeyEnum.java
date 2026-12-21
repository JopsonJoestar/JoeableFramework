package com.joeableframework.admin.common.enums;

import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;

import java.sql.SQLException;
import java.util.function.BooleanSupplier;
import java.util.regex.Pattern;

@RequiredArgsConstructor
public enum AdminUniqueKeyEnum {

    USER_CODE("uk_sys_user_code_deleted", "用户代码已存在"),
    ROLE_CODE("uk_sys_role_code_deleted", ResultCode.CONCURRENT_MODIFICATION, "角色编码已被分配，请刷新后重试"),
    ORG_CODE("uk_sys_org_code_deleted", ResultCode.CONCURRENT_MODIFICATION, "组织编码已被分配，请刷新后重试"),
    RIGHTS("uk_sys_rights_user_org_role_deleted", "相同组织和角色的身份已存在"),
    RIGHTS_EXTRA("uk_sys_rights_extra_rights_org_deleted", "额外组织重复"),
    RES_ROUTE_NAME("uk_sys_res_app_route_name_deleted", "当前资源树已存在该路由名称"),
    RES_PERMISSION("uk_sys_res_permission_deleted", "权限码已被占用"),
    ROLE_AUTH("uk_sys_role_auth_role_res_deleted", ResultCode.CONCURRENT_MODIFICATION, "角色授权已变化，请刷新后重试"),
    REPORT_CODE("uk_sys_report_code_deleted", "模板编码已存在"),
    DICT_CODE("uk_sys_dict_code_deleted", "字典编码已存在或已由枚举定义"),
    DICT_ITEM_CODE("uk_sys_dict_item_dict_code_deleted", "字典明细编码已存在");

    // MySQL 1062 的键名可能带表名前缀。只匹配末尾键名，避免误认重复值中的文本。
    private static final Pattern DUPLICATE_KEY = Pattern.compile("for key '(?:\\w+\\.)*(\\w+)'\\z");

    private final String indexName;
    private final ResultCode resultCode;
    @Getter
    private final String message;

    AdminUniqueKeyEnum(String indexName, String message) {
        this(indexName, ResultCode.DUPLICATE_RECORD, message);
    }

    public boolean matches(DuplicateKeyException failure) {
        if (!(failure.getMostSpecificCause() instanceof SQLException sql)
                || sql.getErrorCode() != 1062 || sql.getMessage() == null) {
            return false;
        }
        var match = DUPLICATE_KEY.matcher(sql.getMessage());
        return match.find() && indexName.equals(match.group(1));
    }

    public boolean write(BooleanSupplier statement) {
        try {
            return statement.getAsBoolean();
        } catch (DuplicateKeyException failure) {
            if (!matches(failure)) {
                throw failure;
            }
            throw new BusinessException(resultCode, message);
        }
    }
}
