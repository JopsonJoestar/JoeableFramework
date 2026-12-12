package com.joeableframework.admin.modules.system.session;

import cn.hutool.crypto.digest.DigestUtil;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.joeableframework.admin.common.constant.AdminLoginProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.json.JsonMapper;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@RequiredArgsConstructor
public class LoginSessionStore {

    private static final String KEY_PREFIX = "joeable:admin:login:";
    private static final String SESSION_FIELD = "session:";
    private static final String TICKET_FIELD = "ticket:";
    private static final Pattern TOKEN = Pattern.compile("([0-9a-f]{64})\\.([A-Za-z0-9_-]{43})");
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Base64.Encoder TOKEN_ENCODER = Base64.getUrlEncoder().withoutPadding();

    private static final RedisScript<Long> STORE = RedisScript.of("""
            if redis.call('HSETNX', KEYS[1], ARGV[1], ARGV[2]) == 0 then
                return 0
            end
            local expiry = redis.pcall('HEXPIRE', KEYS[1], ARGV[3], 'FIELDS', 1, ARGV[1])
            if expiry[1] == 1 then
                return 1
            end
            redis.call('HDEL', KEYS[1], ARGV[1])
            return redis.error_reply('Could not set login credential expiry')
            """, Long.class);

    private static final RedisScript<Long> CONSUME_TICKET = RedisScript.of("""
            if redis.call('HGET', KEYS[1], ARGV[1]) then
                return redis.call('HDEL', KEYS[1], ARGV[1])
            end
            return 0
            """, Long.class);

    private final StringRedisTemplate redis;
    private final JsonMapper jsonMapper;
    private final AdminLoginProperties properties;

    public String issueSession(String sysUserId, String sysRightsId) {
        String value = jsonMapper.writeValueAsString(new LoginSession(sysUserId, sysRightsId));
        return issue(sysUserId, SESSION_FIELD, value, properties.getSessionTtl());
    }

    public Optional<LoginSession> getSession(String accessToken) {
        return read(accessToken, SESSION_FIELD, LoginSession.class);
    }

    public String issueTicket(String sysUserId, Set<String> sysRightsIds) {
        String value = jsonMapper.writeValueAsString(new LoginTicket(sysUserId, sysRightsIds));
        return issue(sysUserId, TICKET_FIELD, value, properties.getTicketTtl());
    }

    public Optional<LoginTicket> getTicket(String loginTicket) {
        return read(loginTicket, TICKET_FIELD, LoginTicket.class);
    }

    private <T> Optional<T> read(String token, String fieldPrefix, Class<T> type) {
        TokenReference reference = reference(token, fieldPrefix);
        if (reference == null) {
            return Optional.empty();
        }
        String value = executeRedis(() -> redis.<String, String>opsForHash().get(reference.getKey(), reference.getField()));
        return Optional.ofNullable(value).map(json -> jsonMapper.readValue(json, type));
    }

    public boolean consumeTicket(String loginTicket) {
        TokenReference reference = reference(loginTicket, TICKET_FIELD);
        return reference != null && Long.valueOf(1).equals(executeRedis(
                () -> redis.execute(CONSUME_TICKET, List.of(reference.getKey()), reference.getField())));
    }

    public boolean revokeSession(@Nullable String accessToken) {
        TokenReference reference = reference(accessToken, SESSION_FIELD);
        if (reference == null) {
            return false;
        }
        executeRedis(() -> redis.opsForHash().delete(reference.getKey(), reference.getField()));
        return true;
    }

    public void revokeAllByUserId(String sysUserId) {
        executeRedis(() -> redis.delete(KEY_PREFIX + DigestUtil.sha256Hex(sysUserId)));
    }

    private String issue(String sysUserId, String fieldPrefix, String value, Duration ttl) {
        byte[] randomBytes = new byte[32];
        RANDOM.nextBytes(randomBytes);
        String nonce = TOKEN_ENCODER.encodeToString(randomBytes);
        String accountKey = DigestUtil.sha256Hex(sysUserId);
        String key = KEY_PREFIX + accountKey;
        String field = fieldPrefix + DigestUtil.sha256Hex(nonce);
        Long stored = executeRedis(() -> redis.execute(STORE, List.of(key), field, value, Long.toString(ttl.toSeconds())));
        if (!Long.valueOf(1).equals(stored)) {
            throw new LoginSessionUnavailableException("Could not create a Redis login credential");
        }
        // The credential reaches the client only after the enclosing login transaction commits.
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    try {
                        redis.opsForHash().delete(key, field);
                    } catch (DataAccessException failure) {
                        log.warn("Redis login credential cleanup failed after a rollback", failure);
                    }
                }
            }
        });
        return accountKey + "." + nonce;
    }

    private static @Nullable TokenReference reference(@Nullable String token, String fieldPrefix) {
        if (token == null) {
            return null;
        }
        Matcher matcher = TOKEN.matcher(token);
        if (!matcher.matches()) {
            return null;
        }
        return new TokenReference(KEY_PREFIX + matcher.group(1), fieldPrefix + DigestUtil.sha256Hex(matcher.group(2)));
    }

    private static <T> T executeRedis(Supplier<T> operation) {
        try {
            return operation.get();
        } catch (DataAccessException failure) {
            throw new LoginSessionUnavailableException(failure);
        }
    }

    @Value
    @Schema(description = "Redis 中已确认身份的登录会话")
    public static class LoginSession {

        @Schema(description = "用户 ID")
        String sysUserId;

        @Schema(description = "当前权限身份 ID")
        String sysRightsId;

        @JsonCreator
        public LoginSession(@JsonProperty("sysUserId") String sysUserId,
                            @JsonProperty("sysRightsId") String sysRightsId) {
            this.sysUserId = sysUserId;
            this.sysRightsId = sysRightsId;
        }
    }

    @Value
    @Schema(description = "Redis 中待确认的登录身份")
    public static class LoginTicket {

        @Schema(description = "已通过密码认证的用户 ID")
        String sysUserId;

        @Schema(description = "已提供的候选权限身份 ID")
        Set<String> sysRightsIds;

        @JsonCreator
        public LoginTicket(@JsonProperty("sysUserId") String sysUserId,
                           @JsonProperty("sysRightsIds") Set<String> sysRightsIds) {
            this.sysUserId = sysUserId;
            this.sysRightsIds = Set.copyOf(sysRightsIds);
        }
    }

    @Value
    @Schema(description = "Redis 登录凭证位置")
    private static class TokenReference {

        @Schema(description = "账号登录凭证的 Redis 键")
        String key;

        @Schema(description = "存放凭证数据的散列字段")
        String field;
    }
}
