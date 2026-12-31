package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentBoard;
import com.nowone.cms.cmm.dto.CmsContentMediaRef;
import com.nowone.cms.persistence.CmsContentBoardRepository;
import com.nowone.cms.service.CmsContentMediaRefService;
import com.nowone.cms.service.CmsContentService;
import com.nowone.cms.service.CmsStaffAccess;
import com.nowone.cms.service.CmsStaffFiles;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DefaultCmsStaffFilesTest {
    private final CmsStaffAccess access = mock(CmsStaffAccess.class);
    private final CmsContentService contents = mock(CmsContentService.class);
    private final CmsContentBoardRepository links = mock(CmsContentBoardRepository.class);
    private final CmsContentMediaRefService refs = mock(CmsContentMediaRefService.class);
    private final CmsStaffFiles.Storage storage = mock(CmsStaffFiles.Storage.class);
    private final CmsStaffFiles files = new DefaultCmsStaffFiles(access, contents, links, refs, Optional.of(storage));

    @BeforeEach
    void setup() {
        when(access.rights("team")).thenReturn(new CmsStaffAccess.Rights(true, false, false));
        when(contents.getLiveContent("post"))
                .thenReturn(CmsContent.DTO
                        .builder()
                        .oid("post")
                        .cntType("POST")
                        .ownerUserOid("author")
                        .liveRevOid("rev")
                        .build());
        when(links.getFirst(any(SearchParam.class)))
                .thenReturn(CmsContentBoard.DTO
                        .builder()
                        .cntOid("post")
                        .boardOid("team")
                        .build());
    }

    /** 글 저장 시 서버의 원작성자와 현재 게시본만 허용하고 공개용 파일 참조는 생성하지 않는다. */
    @Test
    void confirmsOnlyForPostOwner() {
        when(access.requireOwner("team", CmsStaffAccess.Item.POST, "author")).thenReturn("author");
        files.bind("team", "post", "rev", "file");
        verify(storage).confirm("team", "post", "file", "author");
        verify(refs).bindFile("post", "rev", "editor_private_file", "file");
        assertThrows(CmException.class, () -> files.bind("team", "post", "old", "file"));
        when(access.requireOwner("team", CmsStaffAccess.Item.POST, "author")).thenThrow(CmException.class);
        assertThrows(CmException.class, () -> files.bind("team", "post", "rev", "second"));
        verifyNoMoreInteractions(storage, refs);
    }

    /** 읽기 전용 동료는 현재 파일만 읽고 게시판 혼합과 권한 회수 직후에는 조회가 차단된다. */
    @Test
    void readRevocation() {
        CmsStaffFiles.Info file = new CmsStaffFiles.Info("file", "자료.pdf");
        when(refs.listByField("post", "rev", "editor_private_file"))
                .thenReturn(List.of(
                        CmsContentMediaRef.DTO.builder().mediaOid("file").build()));
        when(storage.info("team", "post", "file")).thenReturn(file);
        assertEquals(file, files.info("team", "post", "rev"));
        assertThrows(CmException.class, () -> files.info("team", "post", "old"));
        when(links.conflictsWithStaffBoard("post", "team", true)).thenReturn(true);
        assertThrows(CmException.class, () -> files.info("team", "post", "rev"));
        when(links.conflictsWithStaffBoard("post", "team", true)).thenReturn(false);
        when(access.rights("team")).thenReturn(new CmsStaffAccess.Rights(false, false, false));
        assertThrows(CmException.class, () -> files.info("team", "post", "rev"));
        verify(storage, times(1)).info(anyString(), anyString(), anyString());
    }

    /** 파일 미설치 상태에서도 일반 글을 저장하고 조회할 수 있으나 첨부를 위조할 수 없다. */
    @Test
    void optionalFiles() {
        CmsStaffFiles plain = new DefaultCmsStaffFiles(access, contents, links, refs, Optional.empty());
        plain.bind("team", "post", "rev", null);
        assertNull(plain.info("team", "post", "rev"));
        assertThrows(CmException.class, () -> plain.bind("team", "post", "rev", "foreign"));
    }
}
