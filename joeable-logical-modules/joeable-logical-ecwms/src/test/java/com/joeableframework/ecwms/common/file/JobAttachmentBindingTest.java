package com.joeableframework.ecwms.common.file;

import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.ecwms.common.enums.LocinAttachmentEnum;
import com.joeableframework.ecwms.common.enums.LocoutAttachmentEnum;
import com.joeableframework.ecwms.modules.locin.convert.LocinJobAttachmentConvert;
import com.joeableframework.ecwms.modules.locin.domain.dto.param.LocinAttachmentParam;
import com.joeableframework.ecwms.modules.locin.domain.entity.LocinJobAttachment;
import com.joeableframework.ecwms.modules.locin.facade.support.LocinJobAttachmentBinding;
import com.joeableframework.ecwms.modules.locin.service.ILocinJobAttachmentService;
import com.joeableframework.ecwms.modules.locout.convert.LocoutJobAttachmentConvert;
import com.joeableframework.ecwms.modules.locout.domain.dto.param.LocoutAttachmentParam;
import com.joeableframework.ecwms.modules.locout.domain.entity.LocoutJobAttachment;
import com.joeableframework.ecwms.modules.locout.facade.support.LocoutJobAttachmentBinding;
import com.joeableframework.ecwms.modules.locout.service.ILocoutJobAttachmentService;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class JobAttachmentBindingTest {

    private final AttachmentFileAccess files = mock(AttachmentFileAccess.class);
    private final ILocinJobAttachmentService locin = mock(ILocinJobAttachmentService.class);
    private final ILocoutJobAttachmentService locout = mock(ILocoutJobAttachmentService.class);
    private final LocinJobAttachmentBinding incoming =
            new LocinJobAttachmentBinding(locin, Mappers.getMapper(LocinJobAttachmentConvert.class), files);
    private final LocoutJobAttachmentBinding outgoing =
            new LocoutJobAttachmentBinding(locout, Mappers.getMapper(LocoutJobAttachmentConvert.class), files);

    @Test
    void storesFileMetadataUnderEachJobsOwnKeyAndCategory() {
        var in = new LocinAttachmentParam();
        in.setSysFileId("in-file");
        in.setAttachmentType(LocinAttachmentEnum.RECEIVING);
        var out = new LocoutAttachmentParam();
        out.setSysFileId("out-file");
        out.setAttachmentType(LocoutAttachmentEnum.PICKING);
        when(files.lockUploads(List.of("in-file"))).thenReturn(Map.of("in-file",
                new AttachmentFileAccess.Metadata("in.png", "image/png", 123L)));
        when(files.lockUploads(List.of("out-file"))).thenReturn(Map.of("out-file",
                new AttachmentFileAccess.Metadata("out.png", "image/png", 456L)));
        when(locin.save(any())).thenReturn(true);
        when(locout.save(any())).thenReturn(true);

        incoming.store("in", List.of(in));
        outgoing.store("out", List.of(out));

        var received = ArgumentCaptor.forClass(LocinJobAttachment.class);
        var picked = ArgumentCaptor.forClass(LocoutJobAttachment.class);
        verify(locin).save(received.capture());
        verify(locout).save(picked.capture());
        assertThat(received.getValue()).extracting("locinJobId", "sysFileId", "attachmentType", "fileName", "fileSize")
                .containsExactly("in", "in-file", LocinAttachmentEnum.RECEIVING, "in.png", 123L);
        assertThat(picked.getValue()).extracting("locoutJobId", "sysFileId", "attachmentType", "fileName", "fileSize")
                .containsExactly("out", "out-file", LocoutAttachmentEnum.PICKING, "out.png", 456L);
    }

    @Test
    void preventsCrossJobDownloadBeforeAccessingTheFile() throws IOException {
        var row = new LocoutJobAttachment();
        row.setLocoutJobId("out");
        row.setSysFileId("file");
        when(locout.getOptById("attachment")).thenReturn(Optional.of(row));
        var response = mock(HttpServletResponse.class);
        assertThatThrownBy(() -> outgoing.download("other", "attachment", response))
                .isInstanceOf(BusinessException.class);
        verifyNoInteractions(files);
        outgoing.download("out", "attachment", response);
        verify(files).download("file", response);
    }

    @Test
    void rejectsDuplicatesAndModifiesExistingReferencesWithoutLockingNewUploads() {
        var row = new LocinJobAttachment();
        row.setSysFileId("file");
        row.setLocinJobAttachmentId("attachment");
        row.setAttachmentType(LocinAttachmentEnum.DOCUMENT);
        var input = new LocinAttachmentParam();
        input.setSysFileId("file");
        input.setAttachmentType(LocinAttachmentEnum.OTHER);
        when(locin.listByJobId("in")).thenReturn(List.of(row));
        when(locin.updateById(row)).thenReturn(true);
        when(locin.deleteByIds(List.of("attachment"))).thenReturn(true);

        assertThatThrownBy(() -> incoming.store("in", List.of(input, input))).isInstanceOf(BusinessException.class);
        incoming.store("in", List.of(input));
        assertThat(row.getAttachmentType()).isEqualTo(LocinAttachmentEnum.OTHER);
        incoming.store("in", List.of());

        verify(locin).updateById(row);
        verify(locin).deleteByIds(List.of("attachment"));
        verifyNoInteractions(files);
    }
}
