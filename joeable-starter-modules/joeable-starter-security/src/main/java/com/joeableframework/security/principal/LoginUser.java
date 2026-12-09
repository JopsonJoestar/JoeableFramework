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

    @Schema(description = "当前登录组织 ID")
    String sysOrgId;

    @Schema(description = "当前登录组织编码", example = "001")
    String sysOrgCode;

    @Schema(description = "当前登录组织名称", example = "总部")
    String sysOrgName;

    @Schema(description = "当前权限身份的额外组织编码集合")
    Set<String> sysOrgCodes;

    @Schema(description = "当前登录角色 ID")
    String sysRoleId;

    @Schema(description = "当前登录角色编码", example = "OPERATOR")
    String sysRoleCode;

    @Schema(description = "当前登录角色显示名称", example = "操作员")
    String sysRoleName;

    @Schema(description = "当前用户的业务权限码集合")
    Set<String> permissions;

    public LoginUser(String sysUserId, String sysUserCode, String sysUserName,
                     String sysOrgId, String sysOrgCode, String sysOrgName, Set<String> sysOrgCodes,
                     String sysRoleId, String sysRoleCode, String sysRoleName, Set<String> permissions) {
        Assert.hasText(sysUserId, "sysUserId is required");
        Assert.hasText(sysUserCode, "sysUserCode is required");
        if (sysRoleCode != null) {
            Assert.hasText(sysRoleCode, "sysRoleCode must not be blank");
            Assert.isTrue(!sysRoleCode.startsWith(SecurityConstant.ROLE_PREFIX), "sysRoleCode must be unprefixed");
        }
        permissions = Set.copyOf(permissions);
        for (String permission : permissions) {
            Assert.hasText(permission, "Permission codes must not be blank");
            Assert.isTrue(!permission.startsWith(SecurityConstant.ROLE_PREFIX), "ROLE_ is reserved for roles");
        }
        this.sysUserId = sysUserId;
        this.sysUserCode = sysUserCode;
        this.sysUserName = sysUserName;
        this.sysOrgId = sysOrgId;
        this.sysOrgCode = sysOrgCode;
        this.sysOrgName = sysOrgName;
        this.sysOrgCodes = sysOrgCodes == null ? Set.of() : Set.copyOf(sysOrgCodes);
        this.sysRoleId = sysRoleId;
        this.sysRoleCode = sysRoleCode;
        this.sysRoleName = sysRoleName;
        this.permissions = permissions;
    }

    public LoginUser(String sysUserId, String sysUserCode, String sysUserName,
                     String sysOrgId, String sysOrgCode, String sysOrgName,
                     String sysRoleId, String sysRoleCode, String sysRoleName, Set<String> permissions) {
        this(sysUserId, sysUserCode, sysUserName, sysOrgId, sysOrgCode, sysOrgName, Set.of(),
                sysRoleId, sysRoleCode, sysRoleName, permissions);
    }

    public LoginUser(String sysUserId, String sysUserCode, String sysUserName, String sysOrgCode,
                     String roleIdentifier, Set<String> permissions) {
        this(sysUserId, sysUserCode, sysUserName, null, sysOrgCode, null,
                null, roleIdentifier, roleIdentifier, permissions);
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
        if (sysRoleCode != null) {
            authorities.add(new SimpleGrantedAuthority(SecurityConstant.ROLE_PREFIX + sysRoleCode));
        }
        permissions.forEach(permission -> authorities.add(new SimpleGrantedAuthority(permission)));
        return List.copyOf(authorities);
    }
}
