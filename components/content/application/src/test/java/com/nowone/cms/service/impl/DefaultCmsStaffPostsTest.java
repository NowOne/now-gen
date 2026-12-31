package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsBoard;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentBoard;
import com.nowone.cms.persistence.CmsBoardRepository;
import com.nowone.cms.persistence.CmsContentRepository;
import com.nowone.cms.persistence.CmsContentRepository.StaffRow;
import com.nowone.cms.service.CmsContentBoardService;
import com.nowone.cms.service.CmsStaffAccess;
import com.nowone.cms.service.CmsStaffAccess.Item;
import com.nowone.cms.service.CmsStaffAccess.Rights;
import com.nowone.cms.service.CmsStaffFiles;
import com.nowone.cms.service.CmsStaffPosts;
import com.nowone.hr.inter.HrUserInfoInterService;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class DefaultCmsStaffPostsTest {
    private final CmsBoardRepository boards = mock(CmsBoardRepository.class);
    private final CmsContentRepository content = mock(CmsContentRepository.class);
    private final CmsContentBoardService posts = mock(CmsContentBoardService.class);
    private final CmsStaffAccess access = mock(CmsStaffAccess.class);
    private final LoggedInfoService login = mock(LoggedInfoService.class);
    private final HrUserInfoInterService users = mock(HrUserInfoInterService.class);
    private final CmsStaffFiles files = mock(CmsStaffFiles.class);
    private final CmsStaffPosts service =
            new DefaultCmsStaffPosts(boards, content, posts, access, Optional.of(login), Optional.of(users), files);
    private final StaffRow row = new StaffRow("post", "제목", "writer", 20L, "rev", "&lt;본문&gt;");

    /** 현재 게시본과 로그인 작성자를 준비한다. */
    @BeforeEach
    void setUp() {
        when(login.loginUser()).thenReturn(CmUserInfo.builder().oid("writer").build());
        when(users.listNames(List.of("writer"))).thenReturn(Map.of("writer", "김직원"));
        when(access.rights("team")).thenReturn(new Rights(true, true, false));
        when(access.requireCreate("team", Item.POST)).thenReturn("writer");
        when(access.requireOwner("team", Item.POST, "writer")).thenReturn("writer");
        when(content.staffPost("team", "post")).thenReturn(row);
        when(content.getForUpdate("post"))
                .thenReturn(CmsContent.DTO
                        .builder()
                        .ownerUserOid("writer")
                        .draftRevOid("rev")
                        .liveRevOid("rev")
                        .itemStatus("ENABLED")
                        .build());
    }

    /** 게시판 이름과 검색은 현재 소속과 권한을 반영한다. */
    @Test
    void currentScope() {
        CmsBoard.DTO board = CmsBoard.DTO
                .builder()
                .oid("team")
                .boardType("STAFF_DEPT")
                .boardName("소식")
                .deptOid("dev")
                .build();
        when(boards.list(any()))
                .thenReturn(List.of(board, board.toBuilder().oid("other").build()));
        when(access.rights("other")).thenReturn(new Rights(false, false, false));
        when(access.departments()).thenReturn(List.of(new CmsStaffAccess.Department("dev", "개발팀")));
        assertEquals(List.of(new CmsStaffPosts.Board("team", "개발팀 · 소식", "개발팀만", true, false)), service.boards());
        when(content.staffPosts("team", "제목", 15, 15)).thenReturn(new CmsContentRepository.StaffPage(List.of(row), 16));
        CmsStaffPosts.Page page = service.list("team", " 제목 ", 1);
        assertEquals(16, page.total());
        assertEquals("김직원", page.items().getFirst().author());
        assertEquals("<본문>", service.get("team", "post").body());
        when(access.rights("team")).thenReturn(new Rights(false, false, false));
        assertThrows(CmException.class, () -> service.list("team", "", 0));
        assertThrows(CmException.class, () -> service.get("team", "post"));
        assertThrows(CmException.class, () -> service.remove("team", "post", "rev"));
        verify(files, times(1)).info("team", "post", "rev");
    }

    /** 서버가 정한 작성자와 일반 텍스트로 새 글을 저장하고 첨부한다. */
    @Test
    void createAndBind() {
        when(posts.createPost(any(), eq("team"), eq("Y"), eq("writer")))
                .thenReturn(CmsContentBoard.DTO.builder().cntOid("post").build());
        when(files.info("team", "post", "rev")).thenReturn(new CmsStaffFiles.Info("file", "안내.pdf"));
        CmsStaffPosts.Post saved = service.save("team", null, null, "제목", "<본문>", "file");
        assertTrue(saved.mine());
        assertEquals("안내.pdf", saved.fileName());
        ArgumentCaptor<CmsContent.DTO> argument = ArgumentCaptor.forClass(CmsContent.DTO.class);
        verify(posts).createPost(argument.capture(), eq("team"), eq("Y"), eq("writer"));
        assertEquals("&lt;본문&gt;", argument.getValue().getCntBody());
        verify(files).bind("team", "post", "rev", "file");
    }

    /** 수정 시 새 게시본에만 첨부를 연결하고 삭제도 현재 버전으로 제한한다. */
    @Test
    void updateAndRemove() {
        StaffRow next = new StaffRow("post", "바뀐 제목", "writer", 20L, "next", "수정");
        when(content.staffPost("team", "post")).thenReturn(row, next);
        when(posts.updatePost(any(), eq("team"), eq("writer")))
                .thenReturn(CmsContentBoard.DTO.builder().cntOid("post").build());
        assertEquals(
                "next", service.save("team", "post", "rev", "바뀐 제목", "수정", null).revision());
        verify(files).bind("team", "post", "next", null);
        when(content.getForUpdate("post"))
                .thenReturn(CmsContent.DTO
                        .builder()
                        .ownerUserOid("writer")
                        .draftRevOid("next")
                        .liveRevOid("next")
                        .itemStatus("ENABLED")
                        .build());
        service.remove("team", "post", "next");
        verify(posts).deletePost("post", "team", "writer");
    }

    /** 잠금을 기다리는 사이 다른 요청이 게시를 중단하면 저장을 거부한다. */
    @Test
    void withdrawalDuringLock() {
        when(content.getForUpdate("post"))
                .thenReturn(CmsContent.DTO
                        .builder()
                        .ownerUserOid("writer")
                        .draftRevOid("rev")
                        .itemStatus("ENABLED")
                        .build());
        assertThrows(CmException.class, () -> service.save("team", "post", "rev", "제목", "본문", null));
        verifyNoInteractions(posts, files);
    }

    /** 다른 게시판, 낡은 버전, 다른 작성자는 현재 글과 파일을 바꾸지 못한다. */
    @Test
    void rejectForeignAndStale() {
        when(access.rights("other")).thenReturn(new Rights(true, true, false));
        assertThrows(CmException.class, () -> service.save("other", "post", "rev", "제목", "본문", null));
        assertThrows(CmException.class, () -> service.save("team", "post", "old", "제목", "본문", null));
        assertThrows(CmException.class, () -> service.remove("team", "post", "old"));
        assertThrows(CmException.class, () -> service.save("team", null, null, " ", "본문", null));
        when(access.requireOwner("team", Item.POST, "writer")).thenThrow(new CmException(CmErrorCode.ACCESS_DENIED));
        assertThrows(CmException.class, () -> service.save("team", "post", "rev", "제목", "본문", null));
        assertThrows(CmException.class, () -> service.remove("team", "post", "rev"));
        verifyNoInteractions(posts, files);
    }
}
