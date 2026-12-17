package com.joeableframework.admin.system;

import cn.hutool.crypto.digest.DigestUtil;
import com.joeableframework.admin.common.constant.AdminLoginProperties;
import com.joeableframework.admin.modules.system.domain.session.LoginSession;
import com.joeableframework.admin.modules.system.domain.session.LoginTicket;
import com.joeableframework.admin.modules.system.session.LoginCredentialStore;
import com.joeableframework.admin.modules.system.session.LoginCredentialStore.SessionRevocation;
import com.joeableframework.core.exception.ServiceUnavailableException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionSynchronizationUtils;
import tools.jackson.databind.json.JsonMapper;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class LoginCredentialStoreTest {

    private static final String USER_ID = "user-1";
    private static final String ACCOUNT_KEY = DigestUtil.sha256Hex(USER_ID);
    private static final String KEY = "joeable:admin:login:" + ACCOUNT_KEY;
    private static final String NONCE = "a".repeat(43);
    private static final String TOKEN = ACCOUNT_KEY + "." + NONCE;
    private static final String SESSION_FIELD = "session:" + DigestUtil.sha256Hex(NONCE);
    private static final String TICKET_FIELD = "ticket:" + DigestUtil.sha256Hex(NONCE);

    private final StringRedisTemplate stringRedisTemplate = mock(StringRedisTemplate.class);
    private final HashOperations<String, String, String> hashOperations = mock();
    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final LoginCredentialStore loginCredentialStore =
            new LoginCredentialStore(stringRedisTemplate, jsonMapper, new AdminLoginProperties());

    @BeforeEach
    void startSynchronization() {
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void clearSynchronization() {
        TransactionSynchronizationManager.clearSynchronization();
    }

    @Test
    void issuesSessionWithOriginalTokenFormatAndKeepsItOnCommit() {
        ArgumentCaptor<RedisScript<Boolean>> script = ArgumentCaptor.captor();
        ArgumentCaptor<String> field = ArgumentCaptor.captor();
        ArgumentCaptor<String> value = ArgumentCaptor.captor();
        when(stringRedisTemplate.execute(script.capture(), eq(List.of(KEY)), field.capture(), value.capture(),
                eq("28800"))).thenReturn(true);

        String token = loginCredentialStore.issueSession(USER_ID, "r1");
        assertThat(token).matches(ACCOUNT_KEY + "\\.[A-Za-z0-9_-]{43}");
        String nonce = token.substring(ACCOUNT_KEY.length() + 1);
        assertThat(field.getValue()).isEqualTo("session:" + DigestUtil.sha256Hex(nonce));
        assertThat(jsonMapper.readTree(value.getValue())).isEqualTo(jsonMapper.readTree("""
                {"sysUserId":"user-1","sysRightsId":"r1"}
                """));
        assertThat(script.getValue().getResultType()).isEqualTo(Boolean.class);
        assertThat(script.getValue().getScriptAsString()).isNotBlank();
        TransactionSynchronizationUtils.triggerAfterCompletion(TransactionSynchronization.STATUS_COMMITTED);
        verify(stringRedisTemplate, never()).opsForHash();
    }

    @Test
    void removesOnlyTheIssuedTicketOnRollback() {
        ArgumentCaptor<String> value = ArgumentCaptor.captor();
        when(stringRedisTemplate.execute(any(), eq(List.of(KEY)), anyString(), value.capture(),
                eq("300"))).thenReturn(true);
        when(stringRedisTemplate.<String, String>opsForHash()).thenReturn(hashOperations);

        String ticket = loginCredentialStore.issueTicket(USER_ID, Set.of("r1", "r2"));
        assertThat(ticket).matches(ACCOUNT_KEY + "\\.[A-Za-z0-9_-]{43}");
        assertThat(jsonMapper.readValue(value.getValue(), LoginTicket.class))
                .isEqualTo(new LoginTicket(USER_ID, Set.of("r1", "r2")));
        TransactionSynchronizationUtils.triggerAfterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
        String nonce = ticket.substring(ACCOUNT_KEY.length() + 1);
        verify(hashOperations).delete(KEY, "ticket:" + DigestUtil.sha256Hex(nonce));
        verify(stringRedisTemplate, never()).delete(KEY);
    }

    @Test
    void ticketKeepsAnImmutableSnapshotOfCandidateRights() {
        var sysRightsIds = new HashSet<>(Set.of("r1", "r2"));
        var ticket = new LoginTicket(USER_ID, sysRightsIds);
        sysRightsIds.clear();

        assertThat(ticket.getSysRightsIds()).containsExactlyInAnyOrder("r1", "r2");
        assertThatThrownBy(() -> ticket.getSysRightsIds().add("r3"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void readsExistingJsonByCredentialTypeAndTreatsMissingFieldsAsExpired() {
        when(stringRedisTemplate.<String, String>opsForHash()).thenReturn(hashOperations);
        when(hashOperations.get(KEY, SESSION_FIELD)).thenReturn("""
                {"sysUserId":"user-1","sysRightsId":"r1"}
                """).thenReturn(null);
        when(hashOperations.get(KEY, TICKET_FIELD)).thenReturn("""
                {"sysUserId":"user-1","sysRightsIds":["r1","r2"]}
                """).thenReturn(null);

        assertThat(loginCredentialStore.getSession(TOKEN)).contains(new LoginSession(USER_ID, "r1"));
        assertThat(loginCredentialStore.getTicket(TOKEN)).contains(new LoginTicket(USER_ID, Set.of("r1", "r2")));
        assertThat(loginCredentialStore.getSession(TOKEN)).isEmpty();
        assertThat(loginCredentialStore.getTicket(TOKEN)).isEmpty();
    }

    @Test
    void rejectsMalformedCredentialsBeforeRedisAccess() {
        assertThat(loginCredentialStore.getSession(TOKEN + "=")).isEmpty();
        assertThat(loginCredentialStore.getTicket(NONCE)).isEmpty();
        assertThat(loginCredentialStore.consumeTicket("invalid")).isFalse();
        assertThat(loginCredentialStore.revokeSession(null).accepted()).isFalse();
        verifyNoInteractions(stringRedisTemplate);
    }

    @Test
    void consumesTicketOnceAndRevokesSessionsIdempotently() {
        ArgumentCaptor<RedisScript<Boolean>> script = ArgumentCaptor.captor();
        when(stringRedisTemplate.execute(script.capture(), eq(List.of(KEY)), eq(TICKET_FIELD)))
                .thenReturn(true, false);
        ArgumentCaptor<RedisScript<String>> revoke = ArgumentCaptor.captor();
        when(stringRedisTemplate.execute(revoke.capture(), eq(List.of(KEY)), eq(SESSION_FIELD)))
                .thenReturn(jsonMapper.writeValueAsString(new LoginSession(USER_ID, "r1")), null);

        assertThat(loginCredentialStore.consumeTicket(TOKEN)).isTrue();
        assertThat(loginCredentialStore.consumeTicket(TOKEN)).isFalse();
        assertThat(script.getValue().getResultType()).isEqualTo(Boolean.class);
        assertThat(script.getValue().getScriptAsString()).isNotBlank();
        assertThat(loginCredentialStore.revokeSession(TOKEN))
                .isEqualTo(new SessionRevocation(true, new LoginSession(USER_ID, "r1")));
        assertThat(loginCredentialStore.revokeSession(TOKEN)).isEqualTo(new SessionRevocation(true, null));
        assertThat(revoke.getValue().getScriptAsString()).isNotBlank();
        loginCredentialStore.revokeAllByUserId(USER_ID);
        verify(stringRedisTemplate).delete(KEY);
    }

    @Test
    void failedIssuanceDoesNotScheduleRemovalOfAnExistingCredential() {
        when(stringRedisTemplate.execute(any(), eq(List.of(KEY)), anyString(), anyString(),
                eq("28800"))).thenReturn(false);
        assertThatThrownBy(() -> loginCredentialStore.issueSession(USER_ID, "r1"))
                .isInstanceOf(ServiceUnavailableException.class);
        assertThat(TransactionSynchronizationManager.getSynchronizations()).isEmpty();
    }

    @Test
    void wrapsRedisFailuresButPreservesTheCause() {
        var offline = new RedisConnectionFailureException("offline");
        when(stringRedisTemplate.delete(KEY)).thenThrow(offline);
        assertThatThrownBy(() -> loginCredentialStore.revokeAllByUserId(USER_ID))
                .isInstanceOf(ServiceUnavailableException.class).hasCause(offline);
    }
}
