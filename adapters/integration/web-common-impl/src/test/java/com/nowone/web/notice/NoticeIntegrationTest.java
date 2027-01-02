package com.nowone.web.notice;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cm.service.NoticeCenter;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.service.HrGroupService;
import com.nowone.hr.service.HrGroupUserService;
import com.nowone.hr.service.HrUserService;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class NoticeIntegrationTest {
    private final HrUserService users = mock();
    private final HrGroupService groups = mock();
    private final HrGroupUserService relations = mock();
    private final LoggedInfoService login = mock();
    private final NoticeCenter center = mock();

    private HrUser.DTO user(String company, String oid) {
        return HrUser.DTO
                .builder()
                .compOid(company)
                .oid(oid)
                .itemStatus("ENABLED")
                .userStatus("ACTIVE")
                .build();
    }

    /** 수신자 중복과 타사·퇴직·종료된 관계는 회사의 유효한 인사 정보로 걸러야 한다. */
    @Test
    void groupAndCompanyTargetsAreScoped() {
        HrUser.DTO member = user("corp", "member");
        HrUser.DTO outsider = user("other", "outsider");
        HrUser.DTO retired =
                user("corp", "former").toBuilder().userStatus("OUT").build();
        when(users.get("member")).thenReturn(member);
        when(users.get("outsider")).thenReturn(outsider);
        when(users.get("former")).thenReturn(retired);
        when(users.list(any())).thenReturn(List.of(member, outsider, retired));
        when(groups.get("group"))
                .thenReturn(HrGroup.DTO
                        .builder()
                        .oid("group")
                        .compOid("corp")
                        .itemStatus("ENABLED")
                        .build());
        HrGroupUser.DTO relation = HrGroupUser.DTO
                .builder()
                .groupOid("group")
                .userOid("member")
                .itemStatus("ENABLED")
                .startTime(1L)
                .build();
        when(relations.list(any()))
                .thenReturn(List.of(
                        relation,
                        relation.toBuilder().userOid("expired").endTime(1L).build()));
        HrNoticeAudience directory = new HrNoticeAudience(users, groups, relations);
        assertEquals(
                Set.of("member"),
                directory.resolve("corp", List.of("member", "outsider", "former"), List.of("group"), true));
        assertEquals(Set.of("member"), directory.resolve("corp", List.of(), List.of("group"), false));
        assertFalse(directory.eligible("corp", "outsider", "event"));
        when(users.get("member")).thenReturn(retired);
        assertFalse(directory.eligible("corp", "member", "event"));
    }

    /** 회사 없는 HR 행은 해당 스키마에 바인딩한 경우에만 같은 회사로 인정한다. */
    @Test
    void scopedDirectoryRequiresMatchingContext() {
        when(users.get("member")).thenReturn(user(null, "member"));
        HrNoticeAudience directory = new HrNoticeAudience(users, groups, relations);
        assertFalse(directory.eligible("corp", "member", "event"));
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("request", "session", "corp"))
                .run(() -> {
                    assertTrue(directory.eligible("corp", "member", "event"));
                    assertFalse(directory.eligible("other", "member", "event"));
                    assertEquals(Set.of(), directory.resolve("other", List.of("member"), List.of(), true));
                });
    }

    /** 본인의 활성 대표 부서 책임자만 선택하며 타사·본인·퇴직자는 보고 대상으로 쓰지 않는다. */
    @Test
    void supervisorMustBeAnActiveCompanyMember() {
        when(users.get("staff"))
                .thenReturn(user("A", "staff").toBuilder().deptOid("dept").build());
        HrGroup.DTO dept = HrGroup.DTO
                .builder()
                .oid("dept")
                .groupType("DEPT")
                .itemStatus("ENABLED")
                .compOid("A")
                .ownerOid("boss")
                .build();
        when(groups.get("dept")).thenReturn(dept);
        when(users.get("boss"))
                .thenReturn(
                        user("A", "boss"),
                        user("B", "boss"),
                        user("A", "boss").toBuilder().userStatus("OUT").build());
        HrNoticeAudience directory = new HrNoticeAudience(users, groups, relations);
        assertEquals("boss", directory.supervisor("A", "staff", "event").orElseThrow());
        assertTrue(directory.supervisor("A", "staff", "event").isEmpty());
        assertTrue(directory.supervisor("A", "staff", "event").isEmpty());
        when(groups.get("dept")).thenReturn(dept.toBuilder().ownerOid("staff").build());
        assertTrue(directory.supervisor("A", "staff", "event").isEmpty());
    }

    /** 로그인 전 상태 변경을 거절하고 로그인 후에는 서버의 회사·수신자만 사용한다. */
    @Test
    void scopedReceiptCommands() {
        NoticeInboxController http = new NoticeInboxController(login, center);
        assertThrows(ResponseStatusException.class, () -> http.read("event"));
        assertThrows(ResponseStatusException.class, () -> http.confirm("event"));
        assertThrows(ResponseStatusException.class, () -> http.pending(""));
        verifyNoInteractions(center);
        when(login.loginUser())
                .thenReturn(CmUserInfo.builder().oid("me").compOid("A").build());
        when(center.confirm("A", "me", "event")).thenThrow(new SecurityException());
        assertEquals(
                404,
                assertThrows(ResponseStatusException.class, () -> http.confirm("event"))
                        .getStatusCode()
                        .value());
        http.read("event");
        verify(center).markRead("A", "me", "event");
    }

    /** 비로그인 호출은 조회할 수 없고 로그인 후에도 자신의 회사·사용자만으로 조회한다. */
    @Test
    void onlyAuthenticatedRecipientCanRead() {
        NoticeInboxController http = new NoticeInboxController(login, center);
        assertThrows(ResponseStatusException.class, () -> http.inbox());
        verifyNoInteractions(center);
        when(login.loginUser())
                .thenReturn(CmUserInfo.builder().oid("me").compOid("corp").build());
        http.inbox();
        verify(center).inbox("corp", "me", 50);
    }
}
