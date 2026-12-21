package com.joeableframework.admin.modules.designer.service.support;

import com.joeableframework.admin.modules.designer.domain.entity.SysReportSheet;
import com.joeableframework.admin.modules.designer.engine.ReportException;
import com.joeableframework.admin.modules.designer.service.ISysReportSheetService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class SysReportDetailSynchronizerTest {

    private final ISysReportSheetService sheets = mock(ISysReportSheetService.class);

    @Test
    void savesOnlyChangesWithinTheSnapshotAndUsesStoredVersion() {
        var original = sheet("A", "first");
        original.setVersion(7L);
        var incoming = sheet("A", "first");
        incoming.setVersion(1L);
        var created = sheet("A", "new");
        when(sheets.listByIds(List.of("new"))).thenReturn(List.of());
        when(sheets.saveBatch(List.of(created))).thenReturn(true);
        when(sheets.updateById(incoming)).thenReturn(true);
        when(sheets.deleteByIds(Set.of("removed"))).thenReturn(true);

        synchronize(List.of(original, sheet("A", "removed")), List.of(incoming, created));

        assertThat(incoming.getVersion()).isEqualTo(7L);
        verify(sheets).updateById(incoming);
        verify(sheets).saveBatch(List.of(created));
        verify(sheets).deleteByIds(Set.of("removed"));
    }

    @Test
    void rejectsUnrelatedOwnersAndReparentingBeforeWriting() {
        assertThatThrownBy(() -> synchronize(List.of(), List.of(sheet("C", "foreign"))))
                .isInstanceOf(ReportException.class).hasMessageContaining("归属无效");
        assertThatThrownBy(() -> synchronize(List.of(sheet("A", "old")), List.of(sheet("B", "old"))))
                .isInstanceOf(ReportException.class).hasMessageContaining("禁止改变");
        verifyNoInteractions(sheets);
    }

    @Test
    void refusesToCreateAnIdAlreadyOwnedByAnotherReport() {
        when(sheets.listByIds(List.of("foreign"))).thenReturn(List.of(sheet("C", "foreign")));
        assertThatThrownBy(() -> synchronize(List.of(), List.of(sheet("A", "foreign"))))
                .isInstanceOf(ReportException.class).hasMessageContaining("其他报表");
        verify(sheets).listByIds(List.of("foreign"));
        verifyNoMoreInteractions(sheets);
    }

    @Test
    void staleUpdateStopsRemovalOfOtherSheets() {
        var changed = sheet("A", "old");
        when(sheets.updateById(changed)).thenReturn(false);
        assertThatThrownBy(() -> synchronize(List.of(sheet("A", "old"), sheet("A", "removed")), List.of(changed)))
                .isInstanceOf(ReportException.class).hasMessageContaining("已变化");
        verify(sheets).updateById(changed);
        verifyNoMoreInteractions(sheets);
    }

    @Test
    void emptySnapshotRemovesOnlyLoadedDetails() {
        when(sheets.deleteByIds(Set.of("old"))).thenReturn(true);
        synchronize(List.of(sheet("A", "old")), List.of());
        verify(sheets).deleteByIds(Set.of("old"));
        verifyNoMoreInteractions(sheets);
    }

    private void synchronize(List<SysReportSheet> stored, List<SysReportSheet> incoming) {
        SysReportDetailSynchronizer.synchronize(sheets, List.of("A", "B"), stored, incoming,
                SysReportSheet::getSysReportSheetId, SysReportSheet::getSysReportId);
    }

    private static SysReportSheet sheet(String reportId, String id) {
        var sheet = new SysReportSheet();
        sheet.setSysReportId(reportId);
        sheet.setSysReportSheetId(id);
        return sheet;
    }
}
