package com.joeableframework.admin.modules.designer.application;

import com.joeableframework.admin.modules.designer.domain.dto.record.ExpandedReport;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import com.joeableframework.security.principal.LoginUserDetails;
import com.joeableframework.security.util.SecurityUtil;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class ReportSnapshotStoreTest {
    @Test
    @SuppressWarnings("unchecked")
    void expiresAfterTenMinutesAndBindsUserRightsAndOrganization() {
        String id = "a".repeat(32);
        String key = "joeable:admin:designer:run:" + id;
        var redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        var store = new ReportSnapshotStore(redis);
        var principal = mock(LoginUserDetails.class);
        when(principal.getSysUserId()).thenReturn("user");
        when(principal.getSysOrgId()).thenReturn("org");
        when(principal.getSysRightsId()).thenReturn("rights");
        var report = new ExpandedReport(id, "report", 1, "测试模板", List.of(), Map.of());
        try (var security = mockStatic(SecurityUtil.class)) {
            security.when(SecurityUtil::requireLoginUser).thenReturn(principal);
            store.save(new ReportDefinition(), report, Map.of(), List.of("PREVIEW", "PRINT"));
            var json = ArgumentCaptor.forClass(String.class);
            verify(values).set(eq(key), json.capture(), eq(Duration.ofMinutes(10)));
            when(values.get(key)).thenReturn(json.getValue());
            assertThat(store.snapshot(id).report()).isEqualTo(report);
            when(principal.getSysRightsId()).thenReturn("other");
            assertThatThrownBy(() -> store.snapshot(id)).hasMessageContaining("身份");
            when(principal.getSysRightsId()).thenReturn("rights");
            when(principal.getSysOrgId()).thenReturn("other");
            assertThatThrownBy(() -> store.snapshot(id)).hasMessageContaining("组织");
            when(principal.getSysUserId()).thenReturn("other");
            assertThatThrownBy(() -> store.snapshot(id)).hasMessageContaining("无权访问");
            when(values.get(key)).thenReturn(null);
            assertThatThrownBy(() -> store.snapshot(id)).hasMessageContaining("已过期");
        }
    }
}
