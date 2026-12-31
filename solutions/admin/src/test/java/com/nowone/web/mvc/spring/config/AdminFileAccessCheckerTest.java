package com.nowone.web.mvc.spring.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.flm.cmm.constant.FlmConst;
import com.nowone.flm.cmm.dto.FlmAttach;
import com.nowone.flm.cmm.dto.FlmFile;
import com.nowone.flm.cmm.dto.FlmFileFolder;
import com.nowone.flm.cmm.dto.FlmFileItem;
import com.nowone.flm.persistence.FlmAttachRepository;
import com.nowone.flm.persistence.FlmFileItemRepository;
import com.nowone.flm.service.FlmAttachService;
import com.nowone.flm.service.FlmFileFolderService;
import com.nowone.flm.service.FlmFileService;
import com.nowone.flm.service.impl.DefaultFlmAttachService;
import com.nowone.web.mvc.controller.AdminFileAccessChecker;
import com.nowone.web.mvc.upload.FileAccessChecker;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class AdminFileAccessCheckerTest {

    /** 개인 폴더 파일은 현재 소유자와 메뉴 권한이 모두 유효해야 하고 회수 직후에는 이전 URL도 거부한다. */
    @Test
    void fileReadsRequireCurrentOwnerAndMenuAccess() {
        LoggedInfoService loggedInfoService = mock(LoggedInfoService.class);
        CmAccessChecker cmAccessChecker = mock(CmAccessChecker.class);
        FlmFileService flmFileService = mock(FlmFileService.class);
        FlmFileFolderService flmFileFolderService = mock(FlmFileFolderService.class);
        FlmAttachService flmAttachService = mock(FlmAttachService.class);
        when(loggedInfoService.loginUser())
                .thenReturn(CmUserInfo.builder().oid("owner").compOid("company").build());
        when(cmAccessChecker.check("owner", "/adm/flm-file-manager")).thenReturn(true);
        when(flmFileService.get("file"))
                .thenReturn(FlmFile.DTO
                        .builder()
                        .oid("file")
                        .folderOid("folder")
                        .itemStatus(CmConst.ItemStatus.ENABLED)
                        .build());
        when(flmFileFolderService.get("folder"))
                .thenReturn(FlmFileFolder.DTO
                        .builder()
                        .oid("folder")
                        .ownerOid("owner")
                        .folderType("PERSONAL")
                        .itemStatus(CmConst.ItemStatus.ENABLED)
                        .build());

        AdminFileAccessChecker access = new AdminFileAccessChecker(
                loggedInfoService, cmAccessChecker, flmFileService, flmFileFolderService, flmAttachService);
        assertThat(access.check(FileAccessChecker.downloadType, Map.of("fileId", "file")))
                .isTrue();
        assertForbidden(() -> access.check("unknown", Map.of()));
        access.check(FileAccessChecker.uploadType, Map.of("folderOid", "folder"));
        access.check(FileAccessChecker.uploadType, Map.of("fileOid", "file"));
        assertForbidden(() -> access.check(FileAccessChecker.uploadType, Map.of()));
        assertThat(access.requireFileManager().getOid()).isEqualTo("owner");
        access.requireFolder("folder");
        assertForbidden(() -> access.requireFolder("other-folder"));
        assertForbidden(() ->
                access.check(FileAccessChecker.uploadType, Map.of("folderOid", "other-folder", "fileOid", "file")));
        when(cmAccessChecker.check("owner", "/adm/flm-file-manager")).thenReturn(false);
        assertForbidden(() -> access.requireFile("file"));

        when(cmAccessChecker.check("owner", "/adm/flm-attach")).thenReturn(true);
        FlmAttach.DTO temporaryGroup = FlmAttach.DTO
                .builder()
                .oid("temp-group")
                .bizType("TEMP")
                .insertUser("owner")
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();
        when(flmAttachService.get("temp-group")).thenReturn(temporaryGroup);
        FlmFileItem.DTO temporaryItem = FlmFileItem.DTO
                .builder()
                .oid("temp-item")
                .fileOid("temp-group")
                .insertUser("owner")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        when(flmAttachService.getItem("temp-item")).thenReturn(temporaryItem);
        access.check(FileAccessChecker.attachType, Map.of("fileOid", "temp-group"));
        access.check(FileAccessChecker.removeType, Map.of("itemOid", "temp-item"));
        access.check(FileAccessChecker.removeType, Map.of("itemOid", "pending-item", "fileOid", "temp-group"));
        assertForbidden(() -> access.check(
                FileAccessChecker.attachDownType, Map.of("fileId", "pending-item", "fileOid", "temp-group")));
        assertForbidden(() -> access.check(FileAccessChecker.removeType, Map.of("itemOid", "pending-item")));
        assertForbidden(
                () -> access.check(FileAccessChecker.removeType, Map.of("itemOid", "bad/id", "fileOid", "temp-group")));
        access.check(FileAccessChecker.attachDownType, Map.of("fileId", "temp-item"));
        assertForbidden(() -> access.check(
                FileAccessChecker.attachDownType, Map.of("fileId", "temp-item", "fileOid", "other-group")));
        when(flmAttachService.getItem("temp-item"))
                .thenReturn(temporaryItem.toBuilder()
                        .itemStatus(CmConst.ItemStatus.DISABLED)
                        .build());
        access.check(FileAccessChecker.removeType, Map.of("itemOid", "temp-item"));
        assertForbidden(() -> access.check(FileAccessChecker.attachDownType, Map.of("fileId", "temp-item")));
        when(flmFileService.get("temp-group"))
                .thenReturn(FlmFile.DTO.builder().oid("temp-group").build());
        assertForbidden(() -> access.check(FileAccessChecker.removeType, Map.of("itemOid", "temp-item")));
        when(flmFileService.get("temp-group")).thenReturn(null);

        when(flmAttachService.get("temp-group"))
                .thenReturn(temporaryGroup.toBuilder()
                        .bizType("BOARD.ATTACH")
                        .itemStatus(CmConst.ItemStatus.ENABLED)
                        .build());
        assertForbidden(() -> access.check(FileAccessChecker.removeType, Map.of("itemOid", "temp-item")));
    }

    /** 직원 첨부는 원작성자가 파일 관리자여도 일반 다운로드나 추가 업로드에 사용할 수 없다. */
    @Test
    void staffFilesCannotUseGenericFileRoutes() {
        LoggedInfoService login = mock(LoggedInfoService.class);
        CmAccessChecker menus = mock(CmAccessChecker.class);
        FlmAttachService attachments = mock(FlmAttachService.class);
        when(login.loginUser())
                .thenReturn(CmUserInfo.builder().oid("owner").compOid("company").build());
        when(menus.check("owner", "/adm/flm-attach")).thenReturn(true);
        AdminFileAccessChecker access = new AdminFileAccessChecker(
                login, menus, mock(FlmFileService.class), mock(FlmFileFolderService.class), attachments);
        FlmAttach.DTO pending = FlmAttach.DTO
                .builder()
                .oid("group")
                .bizType("TEMP")
                .bizOid(FlmConst.STAFF_UPLOAD)
                .insertUser("owner")
                .itemStatus("DISABLED")
                .build();
        when(attachments.getItem("item"))
                .thenReturn(FlmFileItem.DTO
                        .builder()
                        .oid("item")
                        .fileOid("group")
                        .insertUser("owner")
                        .itemStatus("ENABLED")
                        .build());
        when(attachments.get("group")).thenReturn(pending);
        assertForbidden(() -> access.check(FileAccessChecker.attachType, Map.of("fileOid", "group")));
        assertForbidden(() -> access.check(FileAccessChecker.attachDownType, Map.of("fileId", "item")));
        when(attachments.get("group"))
                .thenReturn(pending.toBuilder()
                        .bizType(FlmConst.STAFF_POST)
                        .bizOid("post")
                        .itemStatus("ENABLED")
                        .build());
        assertForbidden(() -> access.check(FileAccessChecker.attachDownType, Map.of("fileId", "item")));
    }

    private static void assertForbidden(Runnable call) {
        assertThatThrownBy(call::run)
                .isInstanceOfSatisfying(
                        ResponseStatusException.class,
                        failure -> assertThat(failure.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    /** 임시 첨부 그룹은 요청에서 확인한 사용자 소유로 저장하며 검사하지 않은 파일을 CLEAN으로 표시하지 않는다. */
    @Test
    void newTemporaryAttachmentRecordsOwnerAndUnscannedState() {
        IdGenerator idGenerator = mock(IdGenerator.class);
        FlmAttachRepository repository = mock(FlmAttachRepository.class);
        FlmFileItemRepository itemRepository = mock(FlmFileItemRepository.class);
        when(idGenerator.id()).thenReturn("biz-id", "item-id");
        when(repository.add(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(itemRepository.add(any())).thenAnswer(invocation -> invocation.getArgument(0));
        DefaultFlmAttachService service = new DefaultFlmAttachService(idGenerator, repository, itemRepository, null);
        FlmFileItem.DTO result = service.saveItem(FlmFileItem.DTO
                .builder()
                .fileOid("temp-group")
                .insertUser("owner")
                .itemName("sample.txt")
                .fileSize(10L)
                .build());
        ArgumentCaptor<FlmAttach.DTO> group = ArgumentCaptor.forClass(FlmAttach.DTO.class);
        verify(repository).add(group.capture());
        assertThat(group.getValue().getInsertUser()).isEqualTo("owner");
        assertThat(result.getFileOid()).isEqualTo("temp-group");
        assertThat(result.getScanStatus()).isEqualTo("SKIPPED");
    }

    /** 업로드보다 먼저 확정한 취소는 비활성 항목으로 남아 늦은 전송을 막는다. */
    @Test
    void cancellationBeforeStorageCreatesDisabledItemWithoutAnActiveFile() {
        IdGenerator idGenerator = mock(IdGenerator.class);
        FlmAttachRepository repository = mock(FlmAttachRepository.class);
        FlmFileItemRepository itemRepository = mock(FlmFileItemRepository.class);
        when(idGenerator.id()).thenReturn("biz-id");
        when(repository.add(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(itemRepository.add(any())).thenAnswer(invocation -> invocation.getArgument(0));
        DefaultFlmAttachService service = new DefaultFlmAttachService(idGenerator, repository, itemRepository, null);
        FlmFileItem.DTO marker = FlmFileItem.DTO
                .builder()
                .oid("pending-item")
                .fileOid("temp-group")
                .insertUser("owner")
                .itemName("Cancelled temporary upload")
                .fileSize(0L)
                .uploadStatus("FAILED")
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();
        FlmFileItem.DTO result = service.saveItem(marker);
        assertThat(result.getItemStatus()).isEqualTo(CmConst.ItemStatus.DISABLED);
        assertThat(result.getUploadStatus()).isEqualTo("FAILED");
        ArgumentCaptor<FlmAttach.DTO> group = ArgumentCaptor.forClass(FlmAttach.DTO.class);
        verify(repository).add(group.capture());
        assertThat(group.getValue().getFileCount()).isZero();
        when(repository.getForUpdate("temp-group")).thenReturn(group.getValue());
        when(itemRepository.get("pending-item")).thenReturn(result);
        assertThatThrownBy(() -> service.saveItem(marker.toBuilder()
                        .itemStatus(CmConst.ItemStatus.ENABLED)
                        .uploadStatus("READY")
                        .fileHash("hash")
                        .build()))
                .isInstanceOfSatisfying(
                        CmException.class,
                        error -> assertThat(error.getStatusCode()).isEqualTo(409));
    }

    /** 응답 유실로 동일한 임시 항목을 재전송하면 기존 동일 항목만 반환하고 다른 소유자·그룹은 거부한다. */
    @Test
    void attachmentRetryUsesExistingItemOnlyForSameOwnerAndGroup() {
        IdGenerator idGenerator = mock(IdGenerator.class);
        FlmAttachRepository repository = mock(FlmAttachRepository.class);
        FlmFileItemRepository itemRepository = mock(FlmFileItemRepository.class);
        DefaultFlmAttachService service = new DefaultFlmAttachService(idGenerator, repository, itemRepository, null);
        FlmFileItem.DTO existing = FlmFileItem.DTO
                .builder()
                .oid("temp-item")
                .fileOid("temp-group")
                .insertUser("owner")
                .fileHash("digest")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        when(repository.getForUpdate("temp-group"))
                .thenReturn(FlmAttach.DTO
                        .builder()
                        .oid("temp-group")
                        .bizType("TEMP")
                        .insertUser("owner")
                        .itemStatus(CmConst.ItemStatus.DISABLED)
                        .build());
        when(itemRepository.get("temp-item")).thenReturn(existing);
        assertThat(service.saveItem(existing)).isSameAs(existing);
        assertThatThrownBy(() -> service.saveItem(
                        existing.toBuilder().insertUser("other").build()))
                .isInstanceOf(IllegalArgumentException.class);
        verify(itemRepository, never()).add(any());
    }
}
