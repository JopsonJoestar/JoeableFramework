package com.joeableframework.datascope.authorization;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;

import java.util.Set;
import java.util.regex.Pattern;

/** One data scope and its applicable authorization values. */
@Value
@Schema(description = "查询数据权限授权信息")
public class DataScopeGrant {

    private static final Pattern AUTHORIZATION_VALUE = Pattern.compile("[a-zA-Z0-9_-]{1,64}");

    @Schema(description = "数据权限范围类型", example = "DEPARTMENT")
    DataScopeEnum dataScope;

    @Schema(description = "授权查看的组织编码集合")
    Set<String> sysOrgCodes;

    @Schema(description = "本人数据范围对应的系统用户 ID", example = "1001")
    String sysUserId;

    public DataScopeGrant(DataScopeEnum dataScope, Set<String> sysOrgCodes, String sysUserId) {
        if (dataScope == null) {
            throw new IllegalArgumentException("Data scope type is required");
        }
        sysOrgCodes = sysOrgCodes == null ? Set.of() : Set.copyOf(sysOrgCodes);
        boolean matchesDataScope = switch (dataScope) {
            case SELF -> sysOrgCodes.isEmpty();
            case DEPARTMENT -> sysUserId == null && sysOrgCodes.size() <= 1;
            case SUBTREE -> sysUserId == null;
            case ALL -> sysUserId == null && sysOrgCodes.isEmpty();
        };
        if (!matchesDataScope) {
            throw new IllegalArgumentException("Authorization values do not match data scope " + dataScope);
        }
        sysOrgCodes.forEach(DataScopeGrant::validateValue);
        if (sysUserId != null) {
            validateValue(sysUserId);
        }
        this.dataScope = dataScope;
        this.sysOrgCodes = sysOrgCodes;
        this.sysUserId = sysUserId;
    }

    private static void validateValue(String value) {
        if (!AUTHORIZATION_VALUE.matcher(value).matches()) {
            throw new IllegalArgumentException("Data scope values must match [a-zA-Z0-9_-]{1,64}");
        }
    }
}
