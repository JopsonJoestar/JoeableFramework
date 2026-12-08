package com.joeableframework.security.principal;

import com.joeableframework.security.constant.SecurityConstant;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.util.Assert;

import java.io.Serial;
import java.io.Serializable;
import java.security.Principal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Value
@Schema(description = "当前已认证的登录主体")
public class LoginUser implements Principal, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "系统用户 ID", example = "1001")
    String sysUserId;

    @Schema(description = "登录账号", example = "alice")
    String sysUserCode;

    @Schema(description = "用户显示名称", example = "Alice")
    String sysUserName;

    @Schema(description = "当前用户的组织编码", example = "ORG1")
    String sysOrgCode;

    @Schema(description = "当前角色名称", example = "OPERATOR")
    String sysRoleName;

    @Schema(description = "当前用户的业务权限码集合")
    Set<String> permissions;

    public LoginUser(String sysUserId, String sysUserCode, String sysUserName, String sysOrgCode,
                     String sysRoleName, Set<String> permissions) {
        Assert.hasText(sysUserId, "sysUserId is required");
        Assert.hasText(sysUserCode, "sysUserCode is required");
        if (sysRoleName != null) {
            Assert.hasText(sysRoleName, "sysRoleName must not be blank");
            Assert.isTrue(!sysRoleName.startsWith(SecurityConstant.ROLE_PREFIX), "sysRoleName must be unprefixed");
        }
        permissions = Set.copyOf(permissions);
        for (String permission : permissions) {
            Assert.hasText(permission, "Permission codes must not be blank");
            Assert.isTrue(!permission.startsWith(SecurityConstant.ROLE_PREFIX), "ROLE_ is reserved for roles");
        }
        this.sysUserId = sysUserId;
        this.sysUserCode = sysUserCode;
        this.sysUserName = sysUserName;
        this.sysOrgCode = sysOrgCode;
        this.sysRoleName = sysRoleName;
        this.permissions = permissions;
    }

    public LoginUser(String sysUserId, String sysUserCode, String sysUserName) {
        this(sysUserId, sysUserCode, sysUserName, null, null, Set.of());
    }

    @Override
    public String getName() {
        return sysUserCode;
    }

    public List<GrantedAuthority> getAuthorities() {
        List<GrantedAuthority> authorities = new ArrayList<>(permissions.size() + 1);
        if (sysRoleName != null) {
            authorities.add(new SimpleGrantedAuthority(SecurityConstant.ROLE_PREFIX + sysRoleName));
        }
        permissions.forEach(permission -> authorities.add(new SimpleGrantedAuthority(permission)));
        return List.copyOf(authorities);
    }
}
