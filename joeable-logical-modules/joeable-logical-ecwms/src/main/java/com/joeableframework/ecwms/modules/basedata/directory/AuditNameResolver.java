package com.joeableframework.ecwms.modules.basedata.directory;

import com.joeableframework.core.domain.result.AuditResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

@Component
@RequiredArgsConstructor
public class AuditNameResolver {

    private final BusinessDirectory businessDirectory;

    public void fillAudit(List<? extends AuditResult> rows) {
        var ids = rows.stream().flatMap(row -> Stream.of(row.getCreateId(), row.getUpdateId()))
                .filter(Objects::nonNull).distinct().toList();
        if (!ids.isEmpty()) {
            var names = businessDirectory.listUserNames(ids);
            for (var row : rows) {
                row.setCreateName(names.get(row.getCreateId()));
                row.setUpdateName(names.get(row.getUpdateId()));
            }
        }
    }
}
