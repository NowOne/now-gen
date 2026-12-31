package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsBoard;
import com.nowone.cms.persistence.CmsBoardRepository;
import com.nowone.cms.service.CmsStaffAccess;
import com.nowone.cms.service.CmsStaffAccess.Department;
import com.nowone.cms.service.CmsStaffAccess.Item;
import com.nowone.cms.service.CmsStaffAccess.Rights;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.inter.HrGroupInterService;
import com.nowone.hr.inter.HrUserInfoInterService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DefaultCmsStaffAccessTest {
    private final CmsBoardRepository boards = mock(CmsBoardRepository.class);
    private final LoggedInfoService login = mock(LoggedInfoService.class);
    private final CmAccessChecker am = mock(CmAccessChecker.class);
    private final HrUserInfoInterService hr = mock(HrUserInfoInterService.class);
    private final HrGroupInterService groups = mock(HrGroupInterService.class);
    private final CmsStaffAccess access = new DefaultCmsStaffAccess(
            boards, Optional.of(login), Optional.of(am), Optional.of(hr), Optional.of(groups));
    private final CmRequestContext context = new CmRequestContext("test", "session", "company", "schema");
    private final HrUser.DTO employee = HrUser.DTO
            .builder()
            .oid("author")
            .userId("id")
            .division("EMPLOYEE")
            .userStatus("ACTIVE")
            .itemStatus("ENABLED")
            .build();
    private final HrGroup.DTO dept = HrGroup.DTO
            .builder()
            .oid("dev")
            .groupName("개발팀")
            .groupType("DEPT")
            .itemStatus("ENABLED")
            .build();
    private final CmsBoard.DTO board = CmsBoard.DTO
            .builder()
            .oid("team")
            .boardType("STAFF_DEPT")
            .deptOid("dev")
            .itemStatus("ENABLED")
            .writeYn("Y")
            .commentYn("Y")
            .build();

    @BeforeEach
    void arrange() {
        when(login.isLogin()).thenReturn(true);
        when(login.loginUser())
                .thenReturn(CmUserInfo.builder()
                        .oid("author")
                        .userId("id")
                        .compOid("company")
                        .build());
        when(am.check("author", "/staff/boards")).thenReturn(true);
        when(hr.getForAuthentication("author")).thenReturn(employee);
        when(groups.activeDepartments(null)).thenReturn(List.of(dept));
        when(groups.activeDepartments("dev")).thenReturn(List.of(dept));
        when(groups.hasActiveMembership(eq("author"), eq(List.of("dev")), anyLong()))
                .thenReturn(true);
        when(boards.get("team")).thenReturn(board);
        when(boards.get("all"))
                .thenReturn(board.toBuilder()
                        .oid("all")
                        .boardType("STAFF")
                        .deptOid(null)
                        .build());
    }

    /** 두 허용 항목의 네 가지 조합에서 본인만 허용된 글 또는 대화를 등록·수정·삭제할 수 있다. */
    @Test
    void independentSwitches() {
        ScopedValue.where(CmScopedHelper.CTX, context).run(() -> {
            for (String post : List.of("Y", "N"))
                for (String comment : List.of("Y", "N")) {
                    when(boards.get("team"))
                            .thenReturn(board.toBuilder()
                                    .writeYn(post)
                                    .commentYn(comment)
                                    .build());
                    assertEquals(new Rights(true, post.equals("Y"), comment.equals("Y")), access.rights("team"));
                    assertTrue(access.rights("all").write());
                    for (Item item : Item.values()) {
                        assertThrows(CmException.class, () -> access.requireOwner("team", item, "friend"));
                        if ((item == Item.POST ? post : comment).equals("Y")) {
                            assertEquals("author", access.requireCreate("team", item));
                            assertEquals("author", access.requireOwner("team", item, "author"));
                        } else {
                            assertThrows(CmException.class, () -> access.requireCreate("team", item));
                            assertThrows(CmException.class, () -> access.requireOwner("team", item, "author"));
                        }
                    }
                }
        });
    }

    /** 현재 부서와 재직 상태, 계정 권한이 바뀌면 세션을 유지해도 원작성자의 다음 요청을 차단한다. */
    @Test
    void revocation() {
        ScopedValue.where(CmScopedHelper.CTX, context).run(() -> {
            assertEquals(List.of(new Department("dev", "개발팀")), access.departments());
            assertTrue(access.isDepartment("dev"));
            assertTrue(access.rights("team").read());
            when(groups.hasActiveMembership(eq("author"), eq(List.of("dev")), anyLong()))
                    .thenReturn(false);
            assertFalse(access.rights("team").read());
            assertTrue(access.rights("all").read());
            assertThrows(CmException.class, () -> access.requireOwner("team", Item.REPLY, "author"));
            when(hr.getForAuthentication("author"))
                    .thenReturn(employee.toBuilder().userStatus("OUT").build());
            assertFalse(access.rights("all").read());
            when(hr.getForAuthentication("author")).thenReturn(employee);
            assertTrue(access.rights("all").read());
            when(am.check("author", "/staff/boards")).thenReturn(false);
            assertThrows(CmException.class, () -> access.requireOwner("all", Item.POST, "author"));
        });
    }

    /** 회사 불일치, 미로그인, 설정 누락, HR 장애와 미설치 구성에서 사내 접근을 허용하지 않는다. */
    @Test
    void failClosed() {
        assertFalse(access.rights("team").read());
        ScopedValue.where(CmScopedHelper.CTX, context).run(() -> {
            context.setCompOid("other");
            assertFalse(access.rights("all").read());
            context.setCompOid("company");
            when(login.isLogin()).thenReturn(false);
            assertFalse(access.rights("all").read());
            when(login.isLogin()).thenReturn(true);
            when(boards.get("team"))
                    .thenReturn(
                            board.toBuilder().deptOid(null).build(),
                            board.toBuilder().writeYn(null).build(),
                            board.toBuilder().boardType("NOTICE").build(),
                            board.toBuilder().itemStatus("DISABLED").build());
            for (int index = 0; index < 4; index++)
                assertFalse(access.rights("team").read());
            when(hr.getForAuthentication("author"))
                    .thenReturn(
                            employee.toBuilder().division("EXTERNAL").build(),
                            employee.toBuilder().compOid("other").build())
                    .thenThrow(new IllegalStateException());
            for (int index = 0; index < 3; index++)
                assertFalse(access.rights("all").read());
            CmsStaffAccess missing = new DefaultCmsStaffAccess(
                    boards, Optional.of(login), Optional.of(am), Optional.empty(), Optional.empty());
            assertFalse(missing.rights("all").read());
            assertTrue(missing.departments().isEmpty());
            assertFalse(missing.isDepartment("dev"));
        });
    }
}
