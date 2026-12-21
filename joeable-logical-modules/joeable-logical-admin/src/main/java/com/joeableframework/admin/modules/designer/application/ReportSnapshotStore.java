package com.joeableframework.admin.modules.designer.application;

import com.joeableframework.admin.modules.designer.dto.record.Snapshot;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.joeableframework.admin.modules.designer.domain.dto.record.ExpandedReport;
import com.joeableframework.admin.modules.designer.domain.model.ReportDefinition;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.security.util.SecurityUtil;
import org.springframework.data.redis.core.StringRedisTemplate;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import static com.joeableframework.admin.modules.designer.engine.ReportDefinitionValidator.require;

/** 正式运行的所有者、组织、格式和有效期检查集中在同一边界。 */
final class ReportSnapshotStore {
    private static final String PREFIX = "joeable:admin:designer:run:";
    private final ObjectMapper json = ReportJson.createMapper();
    private final StringRedisTemplate redis;

    ReportSnapshotStore(StringRedisTemplate redis) { this.redis = redis; }

    void save(ReportDefinition definition, ExpandedReport report, Map<String, Map<String, Object>> normalized, List<String> allowedActions) {
        String userId = SecurityUtil.requireLoginUser().getSysUserId();
        String runId = report.runId();
        try {
            var login = SecurityUtil.requireLoginUser();
            String value = json.writeValueAsString(new Snapshot(3, userId, login.getSysRightsId(), login.getSysOrgId(), definition, report, normalized, allowedActions));
            require(value.getBytes(StandardCharsets.UTF_8).length <= 20 * 1024 * 1024, "报表运行结果超过 20MB 上限");
            redis.opsForValue().set(PREFIX + runId, value, Duration.ofMinutes(10));
        } catch (JacksonException ex) { throw new IllegalStateException("报表运行快照序列化失败", ex); }
    }

    public Snapshot snapshot(String runId) {
        require(runId != null && runId.matches("[a-f0-9]{32}"), "运行标识无效");
        String value = redis.opsForValue().get(PREFIX + runId);
        require(value != null, "报表运行已过期，请重新预览");
        try {
            Snapshot snapshot = json.readValue(value, Snapshot.class);
            require(snapshot.formatVersion() == 3 && snapshot.parameters() != null, "报表运行快照版本已失效，请重新运行");
            require(SecurityUtil.requireLoginUser().getSysUserId().equals(snapshot.userId()), "无权访问该报表运行");
            var login = SecurityUtil.requireLoginUser();
            require(Objects.equals(login.getSysRightsId(), snapshot.sysRightsId()) && Objects.equals(login.getSysOrgId(), snapshot.sysOrgId()),
                    "报表运行的身份或组织已切换，请重新运行");
            return snapshot;
        } catch (JacksonException ex) { throw new IllegalStateException("报表运行快照损坏", ex); }
    }

    public long expiresIn(String runId) {
        Long seconds = redis.getExpire(PREFIX + runId, TimeUnit.SECONDS);
        require(seconds != null && seconds > 0, "报表运行已过期，请重新运行");
        return seconds;
    }

}
