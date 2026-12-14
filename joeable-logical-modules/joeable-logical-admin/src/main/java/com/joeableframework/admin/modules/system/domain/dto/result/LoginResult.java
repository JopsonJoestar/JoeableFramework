package com.joeableframework.admin.modules.system.domain.dto.result;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.joeableframework.admin.common.enums.LoginStatusEnum;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysRightsDetail;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.ToString;
import lombok.Value;

import java.util.List;

@Value
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "系统登录结果")
public class LoginResult {

    @Schema(description = "登录状态")
    LoginStatusEnum status;

    @Schema(description = "正式登录令牌")
    @ToString.Exclude
    String accessToken;

    @Schema(description = "正式登录令牌有效秒数")
    Long expiresIn;

    @Schema(description = "确认身份的一次性登录票据")
    @ToString.Exclude
    String loginTicket;

    @Schema(description = "候选权限身份")
    List<SysRightsDetail> rightsOptions;

    public static LoginResult authenticated(String accessToken, long expiresIn) {
        return new LoginResult(LoginStatusEnum.AUTHENTICATED, accessToken, expiresIn, null, null);
    }

    public static LoginResult selectRights(String loginTicket, List<SysRightsDetail> rightsOptions) {
        return new LoginResult(LoginStatusEnum.SELECT_RIGHTS, null, null, loginTicket, List.copyOf(rightsOptions));
    }
}
