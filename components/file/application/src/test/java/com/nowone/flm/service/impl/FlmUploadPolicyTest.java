package com.nowone.flm.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.nowone.flm.cmm.constant.FlmConst;
import com.nowone.flm.cmm.dto.FlmAttach;
import com.nowone.flm.cmm.dto.FlmFile;
import com.nowone.flm.cmm.dto.FlmFileItem;
import com.nowone.flm.persistence.FlmAttachRepository;
import com.nowone.flm.persistence.FlmFileItemRepository;
import com.nowone.flm.persistence.FlmFileRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class FlmUploadPolicyTest {
    private final FlmFileItemRepository items = mock();
    private final FlmFileRepository files = mock();
    private final FlmAttachRepository attachments = mock();
    private final DefaultFlmFileService ordinary = new DefaultFlmFileService(() -> "id", files, items, null);
    private final DefaultFlmAttachService temporary = new DefaultFlmAttachService(() -> "id", attachments, items, null);

    private FlmFileItem.DTO upload(String scan) {
        return FlmFileItem.DTO
                .builder()
                .itemName("example.txt")
                .sourceType(FlmConst.SourceType.UPLOAD)
                .fileSize(2L)
                .scanStatus(scan)
                .build();
    }

    /** 해시가 바뀌면 현재 버전만 2로 바꾸고 과거 참조에서 사용할 1번 항목을 남긴다. */
    @Test
    void retainsOldVersion() {
        FlmFile.DTO file = FlmFile.DTO
                .builder()
                .oid("file")
                .fileName("example.txt")
                .currentVersionNo(1)
                .currentItemOid("old")
                .itemStatus("ENABLED")
                .build();
        when(files.get("file")).thenReturn(file);
        when(items.get("old"))
                .thenReturn(upload("CLEAN").toBuilder()
                        .oid("old")
                        .fileOid("file")
                        .versionNo(1)
                        .fileHash("one")
                        .build());
        when(items.add(any())).thenAnswer(call -> call.getArgument(0));
        when(files.edit(any())).thenAnswer(call -> call.getArgument(0));
        FlmFile.DTO updated = ordinary.saveFile(
                "folder",
                upload("CLEAN").toBuilder().fileOid("file").fileHash("two").build(),
                false);
        assertEquals(2, updated.getCurrentVersionNo());
        assertEquals("id", updated.getCurrentItemOid());
        verify(items, never()).remove(any(FlmFileItem.DTO.class));
    }

    /** 100 시점에 등록한 원본은 경계에서 포함하며 다른 파일 항목이나 미래 항목으로 대체하지 않는다. */
    @Test
    void exactReference() {
        when(files.get("file"))
                .thenReturn(FlmFile.DTO
                        .builder()
                        .oid("file")
                        .fileStatus("ACTIVE")
                        .itemStatus("ENABLED")
                        .build());
        FlmFileItem.DTO old = upload("CLEAN").toBuilder()
                .oid("old")
                .fileOid("file")
                .versionNo(1)
                .insertTime(100L)
                .itemStatus("ENABLED")
                .build();
        when(items.getFirst(any())).thenReturn(old);
        assertEquals(old, ordinary.revision("file", 1, null));
        assertEquals(old, ordinary.revision("file", null, 100L));
        assertNull(ordinary.revision("file", null, 99L));
        assertNull(ordinary.revision("file", 2, null));
        assertNull(ordinary.revision("file", 1, 100L));
        when(items.getFirst(any())).thenReturn(old.toBuilder().fileOid("other").build());
        assertNull(ordinary.revision("file", 1, null));
    }

    /** 검사기가 없는 파일은 정상 판정으로 바꾸지 않고 내용 추출도 예약하지 않는다. */
    @Test
    void unscannedFileRemainsSkipped() {
        when(items.add(any())).thenAnswer(call -> call.getArgument(0));
        ordinary.saveFile("folder", upload(null), false);
        ArgumentCaptor<FlmFileItem.DTO> captured = ArgumentCaptor.forClass(FlmFileItem.DTO.class);
        verify(items).add(captured.capture());
        assertEquals("SKIPPED", captured.getValue().getScanStatus());
        assertEquals("SKIPPED", captured.getValue().getParseStatus());
    }

    /** 정상 판정이 있는 임시 첨부는 저장 과정에서 그 결과를 지우지 않는다. */
    @Test
    void inspectedAttachmentKeepsResult() {
        when(items.add(any())).thenAnswer(call -> call.getArgument(0));
        assertEquals("CLEAN", temporary.saveItem(upload("CLEAN")).getScanStatus());
    }

    /** 위험·검사 실패·대기·알 수 없는 상태는 파일과 첨부를 등록하기 전에 거부한다. */
    @Test
    void unsafeResultsCannotCreateVersions() {
        for (String result : new String[] {"FAILED", "INFECTED", "PENDING", "FOO"}) {
            assertThrows(IllegalArgumentException.class, () -> ordinary.saveFile("folder", upload(result), false));
            assertThrows(IllegalArgumentException.class, () -> temporary.saveItem(upload(result)));
        }
        verifyNoInteractions(items, files, attachments);
    }

    /** 전송 DTO의 임의 입력으로 정상 판정을 저장하거나 기존 판정을 덮어쓰지 못한다. */
    @Test
    void rejectsExternalScanVerdict() {
        FlmFileItem.Input input = new FlmFileItem.Input();
        input.setScanStatus("CLEAN");
        assertThrows(IllegalArgumentException.class, input::toDTO);
        input.setScanStatus(null);
        assertNull(input.toDTO().getScanStatus());
    }

    /** 업무 첨부가 확정된 뒤 도착한 임시 취소 요청은 파일 항목을 비활성화하면 안 된다. */
    @Test
    void lateCancellationCannotRemoveConfirmedAttachment() {
        FlmFileItem.DTO item = upload("SKIPPED").toBuilder()
                .fileOid("group")
                .oid("item")
                .insertUser("actor")
                .updateUser("actor")
                .build();
        when(attachments.getForUpdate("group"))
                .thenReturn(FlmAttach.DTO
                        .builder()
                        .oid("group")
                        .bizType("CMS")
                        .bizOid("content")
                        .itemStatus("ENABLED")
                        .insertUser("actor")
                        .build());
        assertThrows(IllegalArgumentException.class, () -> temporary.removeItem(item));
        verify(items, never()).remove(any(FlmFileItem.DTO.class));
    }
}
