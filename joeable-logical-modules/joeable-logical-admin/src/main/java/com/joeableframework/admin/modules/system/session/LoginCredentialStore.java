package com.joeableframework.admin.modules.system.session;

import cn.hutool.crypto.digest.DigestUtil;
import com.joeableframework.admin.common.constant.AdminLoginProperties;
import com.joeableframework.admin.modules.rights.credential.AccountCredentialRevoker;
import com.joeableframework.admin.modules.system.domain.session.LoginSession;
import com.joeableframework.admin.modules.system.domain.session.LoginTicket;
import com.joeableframework.core.exception.ServiceUnavailableException;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.security.crypto.keygen.Base64StringKeyGenerator;
import org.springframework.security.crypto.keygen.StringKeyGenerator;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Component
@RequiredArgsConstructor
public class LoginCredentialStore implements AccountCredentialRevoker {

    private static final String KEY_PREFIX = "joeable:admin:login:";
    private static final String SESSION_FIELD = "session:";
    private static final String TICKET_FIELD = "ticket:";
    private static final Pattern CREDENTIAL_PATTERN = Pattern.compile("([0-9a-f]{64})\\.([A-Za-z0-9_-]{43})");
    private static final StringKeyGenerator NONCE_GENERATOR =
            new Base64StringKeyGenerator(Base64.getUrlEncoder().withoutPadding(), 32);

    private static final RedisScript<Boolean> ISSUE_CREDENTIAL_SCRIPT =
            RedisScript.of(new ClassPathResource("lua/admin/issue-login-credential.lua"), Boolean.class);
    private static final RedisScript<Boolean> CONSUME_TICKET_SCRIPT =
            RedisScript.of(new ClassPathResource("lua/admin/consume-login-ticket.lua"), Boolean.class);

    private static final RedisScript<String> REVOKE_SESSION_SCRIPT =
            RedisScript.of(new ClassPathResource("lua/admin/revoke-login-session.lua"), String.class);

    private final StringRedisTemplate stringRedisTemplate;
    private final JsonMapper jsonMapper;
    private final AdminLoginProperties adminLoginProperties;

    public String issueSession(String sysUserId, String sysRightsId) {
        return issueCredential(sysUserId, SESSION_FIELD, new LoginSession(sysUserId, sysRightsId),
                adminLoginProperties.getSessionTtl());
    }

    public Optional<LoginSession> getSession(String accessToken) {
        return readCredential(accessToken, SESSION_FIELD, LoginSession.class);
    }

    public String issueTicket(String sysUserId, Set<String> sysRightsIds) {
        return issueCredential(sysUserId, TICKET_FIELD, new LoginTicket(sysUserId, sysRightsIds),
                adminLoginProperties.getTicketTtl());
    }

    public Optional<LoginTicket> getTicket(String loginTicket) {
        return readCredential(loginTicket, TICKET_FIELD, LoginTicket.class);
    }

    public boolean consumeTicket(String loginTicket) {
        CredentialLocation location = parseCredentialLocation(loginTicket, TICKET_FIELD);
        return location != null && Boolean.TRUE.equals(executeRedis(() -> stringRedisTemplate.execute(
                CONSUME_TICKET_SCRIPT, List.of(location.getKey()), location.getField())));
    }

    // 格式有效但已过期或已撤销时仍返回成功，只有实际删除的一次会携带会话。
    public record SessionRevocation(boolean accepted, @Nullable LoginSession session) {
    }

    public SessionRevocation revokeSession(@Nullable String accessToken) {
        CredentialLocation location = parseCredentialLocation(accessToken, SESSION_FIELD);
        if (location == null) {
            return new SessionRevocation(false, null);
        }
        String value = executeRedis(() -> stringRedisTemplate.execute(
                REVOKE_SESSION_SCRIPT, List.of(location.getKey()), location.getField()));
        if (value != null) {
            try {
                return new SessionRevocation(true, jsonMapper.readValue(value, LoginSession.class));
            } catch (tools.jackson.core.JacksonException invalid) {
                log.warn("Revoked a session with unreadable identity data");
            }
        }
        return new SessionRevocation(true, null);
    }

    @Override
    public void revokeAllByUserId(String sysUserId) {
        executeRedis(() -> stringRedisTemplate.delete(KEY_PREFIX + DigestUtil.sha256Hex(sysUserId)));
    }

    private String issueCredential(String sysUserId, String fieldPrefix, Object credential, Duration ttl) {
        String nonce = NONCE_GENERATOR.generateKey();
        String accountKey = DigestUtil.sha256Hex(sysUserId);
        String key = KEY_PREFIX + accountKey;
        String field = fieldPrefix + DigestUtil.sha256Hex(nonce);
        String value = jsonMapper.writeValueAsString(credential);
        Boolean stored = executeRedis(() -> stringRedisTemplate.execute(
                ISSUE_CREDENTIAL_SCRIPT, List.of(key), field, value, Long.toString(ttl.toSeconds())));
        if (!Boolean.TRUE.equals(stored)) {
            throw new ServiceUnavailableException("Could not create a Redis login credential");
        }
        registerRollbackCleanup(key, field);
        return accountKey + "." + nonce;
    }

    private <T> Optional<T> readCredential(String token, String fieldPrefix, Class<T> type) {
        CredentialLocation location = parseCredentialLocation(token, fieldPrefix);
        if (location == null) {
            return Optional.empty();
        }
        String value = executeRedis(() -> stringRedisTemplate.<String, String>opsForHash()
                .get(location.getKey(), location.getField()));
        return Optional.ofNullable(value).map(json -> jsonMapper.readValue(json, type));
    }

    private void registerRollbackCleanup(String key, String field) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    try {
                        stringRedisTemplate.opsForHash().delete(key, field);
                    } catch (DataAccessException failure) {
                        log.warn("Redis login credential cleanup failed after a rollback", failure);
                    }
                }
            }
        });
    }

    private static @Nullable CredentialLocation parseCredentialLocation(@Nullable String token, String fieldPrefix) {
        if (token == null) {
            return null;
        }
        Matcher matcher = CREDENTIAL_PATTERN.matcher(token);
        if (!matcher.matches()) {
            return null;
        }
        return new CredentialLocation(KEY_PREFIX + matcher.group(1), fieldPrefix + DigestUtil.sha256Hex(matcher.group(2)));
    }

    private static <T> T executeRedis(Supplier<T> operation) {
        try {
            return operation.get();
        } catch (DataAccessException failure) {
            throw new ServiceUnavailableException("Redis login credential operation failed", failure);
        }
    }

    @Value
    @Schema(description = "Redis 登录凭证位置")
    private static class CredentialLocation {

        @Schema(description = "账号登录凭证的 Redis 键")
        String key;

        @Schema(description = "存放凭证数据的散列字段")
        String field;
    }
}
