package com.nowone.web.mvc.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.AttachmentLink;
import com.nowone.cms.service.CmsStaffFiles;
import com.nowone.flm.cmm.constant.FlmConst;
import com.nowone.flm.cmm.dto.FlmAttach;
import com.nowone.flm.cmm.dto.FlmFileItem;
import com.nowone.flm.persistence.FlmAttachRepository;
import com.nowone.flm.service.FlmAttachService;
import com.nowone.web.mvc.upload.FileDownInfo;
import com.nowone.web.mvc.upload.FileUploadService;
import java.util.List;
import org.junit.jupiter.api.Test;

class StaffFileStoreTest {
    private final FlmAttachRepository groups = mock(FlmAttachRepository.class);
    private final FlmAttachService attachments = mock(FlmAttachService.class);
    private final AttachmentLink link = mock(AttachmentLink.class);
    private final FileUploadService uploads = mock(FileUploadService.class);
    private final StaffFileStore store = new StaffFileStore(groups, attachments, link, uploads);
    private final FlmAttach.DTO pending = FlmAttach.DTO
            .builder()
            .oid("group")
            .bizType("TEMP")
            .bizOid(FlmConst.STAFF_UPLOAD)
            .bizTitle("team")
            .insertUser("author")
            .itemStatus("DISABLED")
            .build();
    private final FlmAttach.DTO bound = pending.toBuilder()
            .bizType(FlmConst.STAFF_POST)
            .bizOid("post")
            .itemStatus("ENABLED")
            .build();

    /** 임의 그룹, 다른 게시판, 타인 소유, 다른 글에 확정된 파일은 연결할 수 없다. */
    @Test
    void rejectsMismatchedUpload() {
        when(groups.getForUpdate("group")).thenReturn(pending);
        assertThrows(CmException.class, () -> store.confirm("other", "post", "group", "author"));
        assertThrows(CmException.class, () -> store.confirm("team", "post", "group", "other"));
        when(groups.getForUpdate("group"))
                .thenReturn(pending.toBuilder().bizOid("other").build(), bound);
        assertThrows(CmException.class, () -> store.confirm("team", "post", "group", "author"));
        assertThrows(CmException.class, () -> store.confirm("team", "other", "group", "author"));
        verifyNoInteractions(link, uploads);
    }

    /** 본인의 예약 파일 한 건만 확정하고 감염 판정이나 게시판 불일치 시 즉시 감춘다. */
    @Test
    void checksBindingAndScanAtReadTime() {
        when(groups.getForUpdate("group")).thenReturn(pending);
        when(attachments.get("group")).thenReturn(bound);
        FlmFileItem.DTO item = FlmFileItem.DTO
                .builder()
                .oid("item")
                .fileOid("group")
                .insertUser("author")
                .uploadStatus("READY")
                .scanStatus("CLEAN")
                .build();
        when(attachments.activeItems("group")).thenReturn(List.of(item));
        when(uploads.getAttachDownInfo("item"))
                .thenReturn(
                        new FileDownInfo("item", "demo.txt", "txt", "LOCAL", null, "key", null, null, "text/plain", 5));
        store.confirm("team", "post", "group", "author");
        verify(link).confirm("group", FlmConst.STAFF_POST, "post", "author");
        assertEquals(new CmsStaffFiles.Info("group", "demo.txt"), store.info("team", "post", "group"));
        assertNull(store.info("team", "other", "group"));
        assertNull(store.info("other", "post", "group"));
        when(attachments.activeItems("group"))
                .thenReturn(List.of(item.toBuilder().scanStatus("INFECTED").build()));
        assertNull(store.info("team", "post", "group"));
    }
}
