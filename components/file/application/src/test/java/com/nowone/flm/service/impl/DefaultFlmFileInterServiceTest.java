package com.nowone.flm.service.impl;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.flm.cmm.dto.FlmFile;
import com.nowone.flm.cmm.dto.FlmFileItem;
import com.nowone.flm.service.FlmAttachService;
import com.nowone.flm.service.FlmFileService;
import org.junit.jupiter.api.Test;

class DefaultFlmFileInterServiceTest {
    private final FlmFileService files = mock(FlmFileService.class);
    private final FlmAttachService attachments = mock(FlmAttachService.class);
    private final DefaultFlmFileInterService service = new DefaultFlmFileInterService(files, attachments);
    private final FlmFile.DTO file = FlmFile.DTO.builder().oid("file1").build();
    private final FlmFileItem.DTO item = FlmFileItem.DTO.builder().oid("item1").build();

    @Test
    void savesFileWithFolderAndOriginalItem() {
        when(files.saveFile("folder1", item, false)).thenReturn(file);
        assertSame(file, service.saveFile("folder1", item, false));
        verify(files).saveFile("folder1", item, false);
    }

    @Test
    void getsAndRemovesFileByOid() {
        when(files.get("file1")).thenReturn(file);
        when(files.remove(argThat(value -> "file1".equals(value.getOid())))).thenReturn(file);
        assertSame(file, service.getFile("file1"));
        assertSame(file, service.removeFile("file1"));
        verify(files).remove(argThat(value -> "file1".equals(value.getOid())));
    }

    @Test
    void forwardsAttachmentOperationsAndReturnsTheirResults() {
        when(attachments.saveItem(item)).thenReturn(item);
        when(attachments.getItem("item1")).thenReturn(item);
        when(attachments.removeItem(item)).thenReturn(item);
        assertSame(item, service.saveAttach(item));
        assertSame(item, service.getAttachItem("item1"));
        assertSame(item, service.removeAttach(item));
        verify(attachments).saveItem(item);
        verify(attachments).getItem("item1");
        verify(attachments).removeItem(item);
    }
}
