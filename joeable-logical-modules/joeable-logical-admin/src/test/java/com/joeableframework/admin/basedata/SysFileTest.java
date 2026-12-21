package com.joeableframework.admin.basedata;

import cn.hutool.core.lang.Dict;
import com.joeableframework.admin.modules.basedata.convert.SysFileConvert;
import com.joeableframework.admin.modules.basedata.domain.dto.param.SysFilePageQuery;
import com.joeableframework.admin.modules.basedata.domain.entity.SysFile;
import com.joeableframework.admin.modules.basedata.domain.entity.SysFilePart;
import com.joeableframework.admin.modules.basedata.facade.impl.SysFileFacade;
import com.joeableframework.admin.modules.basedata.facade.impl.SysFileRecorder;
import com.joeableframework.admin.modules.basedata.file.SysFileUploadOptions;
import com.joeableframework.admin.modules.basedata.file.SysFileUploader;
import com.joeableframework.admin.modules.basedata.service.ISysFilePartService;
import com.joeableframework.admin.modules.basedata.service.ISysFileService;
import com.joeableframework.admin.modules.rights.domain.dto.result.SysUserDisplay;
import com.joeableframework.admin.modules.rights.service.ISysUserService;
import com.joeableframework.core.domain.page.PageResult;
import com.joeableframework.core.domain.result.ResultCode;
import com.joeableframework.core.exception.BusinessException;
import com.joeableframework.security.principal.LoginUserDetails;
import org.dromara.x.file.storage.core.Downloader;
import org.dromara.x.file.storage.core.FileInfo;
import org.dromara.x.file.storage.core.FileStorageService;
import org.dromara.x.file.storage.core.hash.HashInfo;
import org.dromara.x.file.storage.core.upload.FilePartInfo;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.OutputStream;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SysFileTest {

    private final ISysFileService files = mock(ISysFileService.class);
    private final ISysFilePartService parts = mock(ISysFilePartService.class);
    private final ISysUserService users = mock(ISysUserService.class);
    private final FileStorageService storage = mock(FileStorageService.class);
    private final SysFileConvert convert = Mappers.getMapper(SysFileConvert.class);
    private final JsonMapper json = JsonMapper.builder().build();
    private final SysFileRecorder recorder = new SysFileRecorder(files, parts, convert, json);
    private final SysFileFacade facade = new SysFileFacade(files, users, convert, json, storage, mock(SysFileUploader.class), List.of());
    private final FileInfo info = new FileInfo().setUrl("xfile://private/dir/object")
            .setPlatform("private").setFilename("object").setOriginalFilename("合同.pdf")
            .setExt("pdf").setContentType("application/pdf").setPath("dir/").setBasePath("old/").setSize(42L);

    @Test
    void rejectsDeletionOfReferencedBusinessFilesBeforeTouchingStorage() {
        SysFile file = convert.toEntity(info.setId("f"), json);
        when(files.getManageableFile("f", true)).thenReturn(Optional.of(file));
        var guarded = new SysFileFacade(files, users, convert, json, storage,
                mock(SysFileUploader.class), List.of("f"::equals));
        assertThat(guarded.doDeleteById("f").getCode()).isEqualTo(4009);
        verifyNoInteractions(storage);
    }

    @Test
    void resolvesOneHundredUploadersInOneBatchWithoutExposingCreateId() {
        var query = new SysFilePageQuery();
        var record = new SysFile();
        record.setCreateId("ABC");
        record.setObjectType("ORDER");
        when(files.listPage(query)).thenReturn(new PageResult<>(Collections.nCopies(100, record), 132));
        when(users.listDisplayByIds(any())).thenReturn(List.of(new SysUserDisplay("abc", "user", "姓名")));

        var page = facade.doPageGrid(query);
        assertThat(page.getTotal()).isEqualTo(132);
        assertThat(page.getItems()).hasSize(100).allSatisfy(row -> {
            assertThat(row.getUploaderName()).isEqualTo("姓名");
            assertThat(row.getObjectType()).isEqualTo("ORDER");
        });
        assertThat(json.writeValueAsString(page)).doesNotContain("createId", "sysUserCode", "referenced");
        verify(users).listDisplayByIds(any());
        verify(users, never()).getDisplayById(any());
    }

    @Test
    void restoresTheOriginalPlatformAndMetadataFromTheRecord() {
        info.setCreateTime(new Date()).setObjectType("ORDER").setObjectId("10")
                .setAttr(Dict.create().set("tag", "甲")).setHashInfo(new HashInfo(Map.of("SHA-256", "digest")))
                .setMetadata(Map.of("type", "A")).setUserMetadata(Map.of("label", "标签"))
                .setThMetadata(Map.of("format", "png")).setThUserMetadata(Map.of("label", "缩略图"))
                .setThUrl("xfile://private/dir/thumb").setThFilename("thumb").setThSize(8L)
                .setThContentType("image/png").setFileAcl("private").setThFileAcl("private");
        when(files.save(any())).thenAnswer(call -> {
            SysFile file = call.getArgument(0);
            file.setSysFileId("id");
            when(files.getByUrl(info.getUrl(), false)).thenReturn(Optional.of(file));
            return true;
        });
        assertThat(recorder.save(info)).isTrue();
        verify(files, never()).existsUploadIdIncludingDeleted(any());
        assertThat(info.getId()).isEqualTo("id");
        assertThat(recorder.getByUrl(info.getUrl())).usingRecursiveComparison().isEqualTo(info);
    }

    @Test
    void validatesOwnedFilesInOneQueryAndRejectsIncompleteOrMissingReferences() {
        var file = convert.toEntity(info.setId("first"), json);
        var options = SysFileUploadOptions.builder().allowedExtension("pdf").build();
        when(files.listReferencesForUpdate(Set.of("first"))).thenReturn(List.of(file));
        facade.validateReferences(List.of("first", "first"), options);
        verify(files).listReferencesForUpdate(Set.of("first"));
        assertThat(assertThrows(BusinessException.class, () -> facade.validateReference("other", options))
                .getCode()).isEqualTo(4114);
        file.setUploadId("session");
        file.setUploadStatus(1);
        assertThat(assertThrows(BusinessException.class, () -> facade.validateReference("first", options))
                .getCode()).isEqualTo(4123);
        file.setUploadStatus(2);
        facade.validateReference("first", options);
        file.setFileExt("zip");
        assertThat(assertThrows(BusinessException.class, () -> facade.validateReference("first", options))
                .getCode()).isEqualTo(4121);
    }

    @Test
    void distinguishesPersistenceAndLockFailures() {
        assertThat(assertThrows(BusinessException.class, () -> recorder.save(info)).getCode()).isEqualTo(5101);
        when(files.getManageableFile("f", true)).thenReturn(Optional.of(convert.toEntity(info, json)));
        when(storage.delete(any(FileInfo.class))).thenThrow(new CannotAcquireLockException("busy"))
                .thenThrow(new DataIntegrityViolationException("write"));
        assertThrows(CannotAcquireLockException.class, () -> facade.doDeleteById("f"));
        assertThat(assertThrows(BusinessException.class, () -> facade.doDeleteById("f")).getCode()).isEqualTo(5101);
        verify(files, never()).deleteById(any());
    }

    @Test
    void rejectsLiveUrlAndHistoricalUploadId() {
        when(files.existsByUrlForUpdate(info.getUrl())).thenReturn(true);
        assertThat(recorder.save(info)).isFalse();
        when(files.existsUploadIdIncludingDeleted("session")).thenReturn(true);
        assertThat(recorder.save(info.setUrl("other").setUploadId("session").setUploadStatus(1))).isFalse();
        verify(files, never()).save(any());
    }

    @Test
    void rejectsWrongSessionAndRetainsTheLockedRecordVersionOnCompletion() {
        var file = convert.toEntity(info.setId("existing").setUploadId("session").setUploadStatus(1), json);
        file.setVersion(7L);
        when(files.getByUrl(info.getUrl(), true)).thenReturn(Optional.of(file));
        info.setUploadStatus(2).setUploadId("other");
        assertThat(assertThrows(BusinessException.class, () -> recorder.update(info)).getCode()).isEqualTo(4009);
        info.setUploadId("session").setId("another");
        assertThat(assertThrows(BusinessException.class, () -> recorder.update(info)).getCode()).isEqualTo(4009);
        verify(files, never()).updateById(any());
        info.setId("existing");
        assertThat(assertThrows(BusinessException.class, () -> recorder.update(info)).getCode()).isEqualTo(4103);
        verify(files).updateById(org.mockito.ArgumentMatchers.argThat(entity ->
                entity.getVersion() == 7L && entity.getUploadStatus() == 2));
    }

    @Test
    void doesNotAcknowledgeFailedPartWritesOrRetransmissions() {
        var part = new FilePartInfo().setPlatform("private").setUploadId("session").setPartNumber(1);
        SysFile file = convert.toEntity(info.setUploadStatus(1).setUploadId("session"), json);
        when(files.getUploadForUpdate("session")).thenReturn(Optional.of(file));
        var stored = new SysFilePart();
        stored.setSysFilePartId("existing");
        when(parts.getPartForUpdate("session", 1)).thenReturn(Optional.empty()).thenReturn(Optional.of(stored));

        assertThat(assertThrows(BusinessException.class, () -> recorder.saveFilePart(part)).getCode()).isEqualTo(5101);
        verify(parts).save(any());
        assertThat(part.getId()).isNull();

        part.setETag("replacement");
        assertThat(assertThrows(BusinessException.class, () -> recorder.saveFilePart(part)).getCode()).isEqualTo(5101);
        verify(parts).updateById(stored);
        assertThat(part.getId()).isNull();
    }

    @Test
    void validatesUploadStatusAndReplacesOnlyTheMatchingPart() {
        var part = new FilePartInfo().setPlatform("private").setUploadId("session").setPartNumber(0);
        assertThrows(BusinessException.class, () -> recorder.saveFilePart(part));
        SysFile file = convert.toEntity(info.setUploadStatus(2).setUploadId("session"), json);
        when(files.getUploadForUpdate("session")).thenReturn(Optional.of(file));
        part.setPartNumber(1);
        assertThrows(BusinessException.class, () -> recorder.saveFilePart(part));
        verifyNoInteractions(parts);
        file.setUploadStatus(1);
        var stored = new SysFilePart();
        stored.setSysFilePartId("stored");
        stored.setVersion(3L);
        when(parts.getPartForUpdate("session", 1)).thenReturn(Optional.of(stored));
        when(parts.updateById(stored)).thenReturn(true);
        recorder.saveFilePart(part.setETag("replacement").setPartSize(99L)
                .setHashInfo(new HashInfo(Map.of("MD5", "digest")))
                .setCreateTime(new Date(1000)).setLastModified(new Date(2000)));
        assertThat(part.getId()).isEqualTo("stored");
        assertThat(stored.getETag()).isEqualTo("replacement");
        assertThat(stored.getPartSize()).isEqualTo(99L);
        assertThat(stored.getVersion()).isEqualTo(3L);
        assertThat(stored.getUploadId()).isEqualTo("session");
        assertThat(stored.getPartNumber()).isEqualTo(1);
        assertThat(stored.getPlatform()).isEqualTo("private");
        assertThat(stored.getHashInfo()).isEqualTo(json.writeValueAsString(part.getHashInfo()));
        assertThat(stored.getCreateTime()).isEqualTo(convert.toLocalTime(part.getCreateTime()));
        assertThat(stored.getUpdateTime()).isEqualTo(convert.toLocalTime(part.getLastModified()));
    }

    @Test
    void rejectsInvalidStoragePathsBeforeCallingTheStorageProvider() {
        SysFile file = convert.toEntity(info.setThFilename(""), json);
        when(files.getManageableFile("f", true)).thenReturn(Optional.of(file));
        assertThat(assertThrows(BusinessException.class, () -> facade.doDeleteById("f")).getCode()).isEqualTo(5105);
        file.setThFileName(null);
        file.setFilePath("old/../other/");
        assertThat(assertThrows(BusinessException.class, () -> facade.doDeleteById("f")).getCode()).isEqualTo(5105);
        verifyNoInteractions(storage);
    }

    @Test
    void ordinaryFileFailureDoesNotChangeAvatarsOrDeleteMetadataDirectly() {
        SysFile file = convert.toEntity(info.setId("f").setObjectType("ORDER"), json);
        when(files.getManageableFile("f", true)).thenReturn(Optional.of(file));
        assertThat(assertThrows(BusinessException.class, () -> facade.doDeleteById("f")).getResultCode())
                .isEqualTo(ResultCode.FILE_STORAGE_ERROR);
        verifyNoInteractions(users);
        verify(storage).delete(any(FileInfo.class));
        verify(files, never()).deleteById(any());
    }

    @Test
    void clearsReferencesBeforeDelegatingAvatarDeletionOnlyOnce() {
        SysFile file = convert.toEntity(info.setId("avatar").setPath("avatars/"), json);
        when(files.getManageableFile("avatar", true)).thenReturn(Optional.of(file));
        when(storage.delete(any(FileInfo.class))).thenReturn(true);
        var loginUser = LoginUserDetails.forSession("admin", "admin", "Admin", "id", "org", "001", "Org",
                Set.of(), "root", "001", "Admin", Set.of());
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(loginUser, null, loginUser.getAuthorities()));
        TransactionSynchronizationManager.initSynchronization();
        try {
            assertThat(facade.doDeleteById("avatar").getCode()).isZero();
            var order = inOrder(users, storage);
            order.verify(users).clearAvatarByFileId("avatar");
            order.verify(storage).delete(any(FileInfo.class));
            order.verifyNoMoreInteractions();
            verify(files, never()).deleteById(any());
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    void avatarStorageFailurePropagatesToTheTransaction() {
        SysFile file = convert.toEntity(info.setId("avatar").setPath("avatars/"), json);
        when(files.getManageableFile("avatar", true)).thenReturn(Optional.of(file));
        when(storage.delete(any(FileInfo.class))).thenThrow(new IllegalStateException("offline"));
        assertThat(assertThrows(BusinessException.class, () -> facade.doDeleteById("avatar")).getResultCode())
                .isEqualTo(ResultCode.FILE_STORAGE_ERROR);
        verify(users).clearAvatarByFileId("avatar");
        verify(files, never()).deleteById(any());
    }

    @Test
    void streamsThumbnailWithItsOwnLengthAndTypeAndChecksOwnership() throws IOException {
        var file = convert.toEntity(info.setThFilename("image.min.png").setThContentType("image/png").setThSize(5L), json);
        when(files.getManageableFile("mine", false)).thenReturn(Optional.of(file));
        var download = mock(Downloader.class);
        when(storage.downloadTh(any(FileInfo.class))).thenReturn(download);
        var response = new MockHttpServletResponse();
        facade.doThumbnail("mine", response);
        assertThat(response.getContentType()).isEqualTo("image/png");
        assertThat(response.getContentLength()).isEqualTo(5);
        assertThat(response.getHeader("Content-Disposition")).contains("thumbnail.png").doesNotContain("image.min.png");
        verify(download).outputStream(any());
        verify(storage, never()).download(any(FileInfo.class));
        file.setThFileName(null);
        for (String id : List.of("mine", "other")) {
            assertThat(assertThrows(BusinessException.class, () -> facade.doThumbnail(id, response)).getCode())
                    .isEqualTo(4004);
        }
    }

    @Test
    void streamsOnlyTheCurrentPngWithoutOpeningOrdinaryFilePreview() throws IOException {
        SysFile file = convert.toEntity(info.setExt("png").setContentType("image/png").setSize(3L)
                .setPath("avatars/").setOriginalFilename("avatar.png"), json);
        file.setCreateId("owner");
        when(users.getAvatarFileIdById("owner")).thenReturn(Optional.of("current"));
        when(files.getOptById("current")).thenReturn(Optional.of(file));
        var download = mock(Downloader.class);
        when(storage.download(any(FileInfo.class))).thenReturn(download);
        doAnswer(call -> {
            call.getArgument(0, OutputStream.class).write(new byte[]{1, 2, 3});
            return null;
        }).when(download).outputStream(any());
        var response = new MockHttpServletResponse();
        facade.doGetAvatar("owner", true, response);
        assertThat(response.getContentType()).isEqualTo("image/png");
        assertThat(response.getContentAsByteArray()).containsExactly(1, 2, 3);
        assertThat(response.getHeader("Cache-Control")).isEqualTo("private, no-store");
        verify(files, never()).getManageableFile(any(), eq(false));
    }

    @Test
    void avatarRejectsMissingUserUnrelatedFilesAndIncompleteUploads() {
        var response = new MockHttpServletResponse();
        assertThat(assertThrows(BusinessException.class, () -> facade.doGetAvatar("u", false, response)).getCode()).isEqualTo(4004);
        when(users.getAvatarFileIdById("u")).thenReturn(Optional.of("current"));
        assertThat(assertThrows(BusinessException.class, () -> facade.doGetAvatar("u", false, response)).getCode()).isEqualTo(4004);
        SysFile file = convert.toEntity(info.setExt("png").setContentType("image/png").setPath("avatars/"), json);
        when(files.getOptById("current")).thenReturn(Optional.of(file));
        file.setCreateId("other");
        assertThat(assertThrows(BusinessException.class, () -> facade.doGetAvatar("u", false, response)).getCode()).isEqualTo(4004);
        file.setCreateId("u");
        file.setFilePath("documents/");
        assertThat(assertThrows(BusinessException.class, () -> facade.doGetAvatar("u", false, response)).getCode()).isEqualTo(4004);
        file.setFilePath("avatars/");
        file.setContentType("application/pdf");
        assertThat(assertThrows(BusinessException.class, () -> facade.doGetAvatar("u", false, response)).getCode()).isEqualTo(4004);
        file.setContentType("image/png");
        file.setUploadStatus(1);
        assertThat(assertThrows(BusinessException.class, () -> facade.doGetAvatar("u", false, response)).getCode()).isEqualTo(4004);
        verifyNoInteractions(storage);
    }

    @Test
    void requiresOwnedRecordAndWhitelistedPreviewType() {
        var response = new MockHttpServletResponse();
        assertThat(assertThrows(BusinessException.class, () -> facade.doDownload("other", response)).getCode())
                .isEqualTo(4004);
        when(files.getManageableFile("f", false)).thenReturn(Optional.of(convert.toEntity(info.setExt("html"), json)));
        assertThat(assertThrows(BusinessException.class, () -> facade.doPreview("f", response)).getCode()).isEqualTo(4121);
        verifyNoInteractions(storage);
    }

    @Test
    void failedReadsReturnAnErrorWithoutDownloadHeaders() {
        var response = new MockHttpServletResponse();
        when(files.getManageableFile(eq("f"), eq(false))).thenReturn(Optional.of(convert.toEntity(info, json)));
        when(storage.download(any(FileInfo.class))).thenThrow(new IllegalStateException("offline"));
        assertThat(assertThrows(BusinessException.class, () -> facade.doDownload("f", response)).getCode()).isEqualTo(5105);
        assertThat(response.getHeader("Content-Disposition")).isNull();
        assertThat(response.getContentType()).isNull();
    }
}
