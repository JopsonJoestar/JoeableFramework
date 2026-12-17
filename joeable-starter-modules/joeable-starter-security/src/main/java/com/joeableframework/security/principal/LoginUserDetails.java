package com.joeableframework.security.principal;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.joeableframework.security.constant.SecurityConstant;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.ToString;
import lombok.Value;
import lombok.experimental.NonFinal;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.util.Assert;

import java.io.Serial;
import java.security.Principal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Value
@Schema(description = "密码认证或业务会话的系统用户主体")
public class LoginUserDetails implements UserDetails, Principal, CredentialsContainer {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "系统用户 ID")
    String sysUserId;

    @Schema(description = "用户代码")
    String sysUserCode;

    @Schema(description = "用户名称")
    String sysUserName;

    @Schema(description = "当前权限身份 ID")
    String sysRightsId;

    @Schema(description = "当前登录组织 ID")
    String sysOrgId;

    @Schema(description = "当前登录组织编码")
    String sysOrgCode;

    @Schema(description = "当前登录组织名称")
    String sysOrgName;

    @Schema(description = "当前权限身份的额外组织编码")
    Set<String> sysOrgCodes;

    @Schema(description = "当前登录角色 ID")
    String sysRoleId;

    @Schema(description = "当前登录角色编码")
    String sysRoleCode;

    @Schema(description = "当前登录角色显示名称")
    String sysRoleName;

    @Schema(description = "当前登录角色的业务权限码")
    Set<String> permissions;

    @JsonIgnore
    @Schema(hidden = true)
    @Nullable String dataScopeCode;

    @Getter(AccessLevel.NONE)
    @Schema(description = "账号是否启用")
    Boolean enabled;

    @Getter(AccessLevel.NONE)
    @Schema(description = "账号是否未锁定")
    Boolean accountNonLocked;

    @Getter(AccessLevel.NONE)
    @Schema(description = "是否为已确认身份的业务会话主体")
    Boolean sessionPrincipal;

    @NonFinal
    @ToString.Exclude
    @Getter(AccessLevel.NONE)
    @Schema(hidden = true)
    transient String passwordHash;

    private LoginUserDetails(String sysUserId, String sysUserCode, String sysUserName, String sysRightsId,
                             String sysOrgId, String sysOrgCode, String sysOrgName, Set<String> sysOrgCodes,
                             String sysRoleId, String sysRoleCode, String sysRoleName, Set<String> permissions,
                             boolean enabled, boolean accountNonLocked, boolean sessionPrincipal,
                             @Nullable String passwordHash, @Nullable String dataScopeCode) {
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
        this.sysRightsId = sysRightsId;
        this.sysOrgId = sysOrgId;
        this.sysOrgCode = sysOrgCode;
        this.sysOrgName = sysOrgName;
        this.sysOrgCodes = sysOrgCodes == null ? Set.of() : Set.copyOf(sysOrgCodes);
        this.sysRoleId = sysRoleId;
        this.sysRoleCode = sysRoleCode;
        this.sysRoleName = sysRoleName;
        this.permissions = permissions;
        this.dataScopeCode = dataScopeCode;
        this.enabled = enabled;
        this.accountNonLocked = accountNonLocked;
        this.sessionPrincipal = sessionPrincipal;
        this.passwordHash = passwordHash;
    }

    public static LoginUserDetails forPasswordAuthentication(String sysUserId, String sysUserCode, String sysUserName,
                                                             String passwordHash, boolean enabled,
                                                             boolean accountNonLocked) {
        Assert.hasText(passwordHash, "passwordHash is required");
        return new LoginUserDetails(sysUserId, sysUserCode, sysUserName, null, null, null, null, Set.of(),
                null, null, null, Set.of(), enabled, accountNonLocked, false, passwordHash, null);
    }

    public static LoginUserDetails forSession(String sysUserId, String sysUserCode, String sysUserName,
                                              @Nullable String sysRightsId, String sysOrgId, String sysOrgCode,
                                              String sysOrgName, Set<String> sysOrgCodes, String sysRoleId,
                                              String sysRoleCode, String sysRoleName, Set<String> permissions) {
        return forSession(sysUserId, sysUserCode, sysUserName, sysRightsId, sysOrgId, sysOrgCode,
                sysOrgName, sysOrgCodes, sysRoleId, sysRoleCode, sysRoleName, permissions, null);
    }

    public static LoginUserDetails forSession(String sysUserId, String sysUserCode, String sysUserName,
                                              @Nullable String sysRightsId, String sysOrgId, String sysOrgCode,
                                              String sysOrgName, Set<String> sysOrgCodes, String sysRoleId,
                                              String sysRoleCode, String sysRoleName, Set<String> permissions,
                                              @Nullable String dataScopeCode) {
        return new LoginUserDetails(sysUserId, sysUserCode, sysUserName, sysRightsId, sysOrgId, sysOrgCode,
                sysOrgName, sysOrgCodes, sysRoleId, sysRoleCode, sysRoleName, permissions, true, true, true, null, dataScopeCode);
    }

    public static LoginUserDetails forSession(String sysUserId, String sysUserCode, String sysUserName) {
        return forSession(sysUserId, sysUserCode, sysUserName, null, null, null, null, Set.of(),
                null, null, null, Set.of());
    }

    @Override
    public String getName() {
        return getUsername();
    }

    @Override
    public String getUsername() {
        return sysUserCode;
    }

    @Override
    @JsonIgnore
    public @Nullable String getPassword() {
        return passwordHash;
    }

    @Override
    public void eraseCredentials() {
        passwordHash = null;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public boolean isAccountNonLocked() {
        return accountNonLocked;
    }

    public boolean isSessionPrincipal() {
        return sessionPrincipal;
    }

    @Override
    public List<GrantedAuthority> getAuthorities() {
        List<GrantedAuthority> authorities = new ArrayList<>(permissions.size() + 1);
        if (sysRoleCode != null) {
            authorities.add(new SimpleGrantedAuthority(SecurityConstant.ROLE_PREFIX + sysRoleCode));
        }
        permissions.forEach(permission -> authorities.add(new SimpleGrantedAuthority(permission)));
        return List.copyOf(authorities);
    }
}
