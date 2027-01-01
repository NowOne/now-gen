package com.nowone.hr.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmException;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.persistence.HrUserRepository;
import com.nowone.hr.service.HrContactPolicy.Channel;
import com.nowone.hr.service.HrContactVerification;
import com.nowone.hr.service.HrProfileApproval;
import com.nowone.hr.service.HrUserService;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class HrProfilePolicyTest {
    private final HrUserRepository repository = mock(HrUserRepository.class);
    private final HrUserService users = mock(HrUserService.class);
    private final HrProfileApproval approval = mock(HrProfileApproval.class);
    private final HrContactVerification verification = mock(HrContactVerification.class);
    private final MockEnvironment env = new MockEnvironment();
    private final DefaultHrProfileService profiles =
            new DefaultHrProfileService(repository, users, env, Optional.of(approval), Optional.of(verification));
    private final CmUserInfo actor =
            CmUserInfo.builder().oid("u1").userId("id").compOid("A").build();
    private final HrUser.DTO before = HrUser.DTO
            .builder()
            .oid("u1")
            .userId("id")
            .userStatus("ACTIVE")
            .userName("old")
            .updateTime(10L)
            .deptOid("sales")
            .build();

    /** 먼저 저장된 이름이 필수 입력으로 되돌아와도 버전이나 승인이 없으면 상태까지 보존한다. */
    @Test
    void requiresApprovalForUnversionedAdminChanges() {
        when(repository.getForUpdate("u1")).thenReturn(before);
        HrUser.DTO stale = before.toBuilder()
                .updateTime(null)
                .userName("stale")
                .userStatus("LEAVE")
                .build();
        CmException conflict = assertThrows(CmException.class, () -> profiles.change(actor, stale, true));
        assertEquals("UPDATE_CONFLICT", conflict.getErrorId());
        assertEquals("error.edit.reload", conflict.getMsgId());
        verifyNoInteractions(users);
        when(approval.approved("A", "u1", "u1", "userName", "stale")).thenReturn(true);
        profiles.change(actor, stale, true);
        verify(users).edit(any());
    }

    /** 다른 회사가 지정된 요청은 승인 정보와 잠긴 원본을 읽기 전에 차단한다. */
    @Test
    void rejectsForeignCompany() {
        assertThrows(
                CmException.class,
                () -> profiles.change(actor, before.toBuilder().compOid("B").build(), true));
        verifyNoInteractions(repository, approval, users);
    }

    /** 본인의 직접 변경 요청에 허용되지 않은 항목이 하나라도 있으면 전체 저장을 거절한다. */
    @Test
    void deniesIdentityStatusAndOrganizationChanges() {
        when(repository.getForUpdate("u1")).thenReturn(before);
        assertThrows(
                CmException.class,
                () -> profiles.change(actor, before.toBuilder().userId("other").build(), false));
        assertThrows(
                CmException.class,
                () -> profiles.change(actor, before.toBuilder().deptOid("other").build(), false));
        assertThrows(
                CmException.class,
                () -> profiles.change(
                        actor, before.toBuilder().userStatus("OUT").build(), false));
        assertThrows(
                CmException.class,
                () -> profiles.change(actor, before.toBuilder().oid("other").build(), false));
        verifyNoInteractions(users);
    }

    /** 같은 이름 변경을 회사마다 본인·관리자·승인 대상으로 구분하고 승인 전에는 저장하지 않는다. */
    @Test
    void appliesCompanyApprovalBeforeSaving() {
        when(repository.getForUpdate("u1")).thenReturn(before);
        HrUser.DTO input = before.toBuilder().userName("new").build();
        env.setProperty("ssx.profile.A.userName.access", "SELF");
        profiles.change(actor, input, false);
        CmUserInfo other = actor.toBuilder().compOid("B").build();
        assertThrows(CmException.class, () -> profiles.change(other, input, false));
        profiles.change(other, input, true);
        env.setProperty("ssx.profile.A.userName.approval", "true");
        assertThrows(CmException.class, () -> profiles.change(actor, input, false));
        verify(users, times(2)).edit(any());
        when(approval.approved("A", "u1", "u1", "userName", "new")).thenReturn(true);
        profiles.change(actor, input, false);
        verify(users, times(3)).edit(any());
    }

    /** 관리자에게도 회사별 금지 필드를 적용한다. 허용된 별칭과 함께 전송해도 전체 수정을 막는다. */
    @Test
    void checksEveryAdditionalAdminFieldBeforeSaving() {
        when(repository.getForUpdate("u1")).thenReturn(before);
        HrUser.DTO allowed = before.toBuilder().userAlias("alias").build();
        Map<String, HrUser.DTO> inputs = Map.ofEntries(
                Map.entry("familyName", allowed.toBuilder().familyName("김").build()),
                Map.entry("givenName", allowed.toBuilder().givenName("민수").build()),
                Map.entry("middleName", allowed.toBuilder().middleName("M").build()),
                Map.entry("userGender", allowed.toBuilder().userGender("F").build()),
                Map.entry("birthDay", allowed.toBuilder().birthDay("19900101").build()),
                Map.entry(
                        "personalEmail",
                        allowed.toBuilder().personalEmail("test@example.org").build()),
                Map.entry(
                        "homePhone", allowed.toBuilder().homePhone("0212345678").build()),
                Map.entry("userNote", allowed.toBuilder().userNote("비고").build()),
                Map.entry("syncYn", allowed.toBuilder().syncYn("Y").build()),
                Map.entry("syncSource", allowed.toBuilder().syncSource("hr").build()),
                Map.entry("firstStr", allowed.toBuilder().firstStr("1").build()),
                Map.entry("secondStr", allowed.toBuilder().secondStr("2").build()),
                Map.entry("thirdStr", allowed.toBuilder().thirdStr("3").build()));
        inputs.forEach((name, input) -> {
            env.setProperty("ssx.profile.A." + name + ".access", "DENY");
            assertThrows(CmException.class, () -> profiles.change(actor, input, true), name);
        });
        verifyNoInteractions(users);
    }

    /** 생년월일은 회사별 승인 대상으로 지정할 수 있다. 실제 변경값이 승인되기 전에 다른 필드도 저장하지 않는다. */
    @Test
    void requiresApprovalForTheExactAdminChange() {
        when(repository.getForUpdate("u1")).thenReturn(before);
        HrUser.DTO input =
                before.toBuilder().userAlias("alias").birthDay("19900101").build();
        env.setProperty("ssx.profile.A.birthDay.approval", "true");
        when(approval.approved("A", "u1", "u1", "birthDay", "19900102")).thenReturn(true);
        assertThrows(CmException.class, () -> profiles.change(actor, input, true));
        verifyNoInteractions(users);
        when(approval.approved("A", "u1", "u1", "birthDay", "19900101")).thenReturn(true);
        profiles.change(actor, input, true);
        verify(users).edit(argThat(dto -> "19900101".equals(dto.getBirthDay()) && "alias".equals(dto.getUserAlias())));
    }

    /** 필수 용도는 직접 변경과 잘못된 인증을 거절하고 인증된 신규 값만 반영한다. */
    @Test
    void requiresVerificationBeforeContactSwap() {
        when(repository.getForUpdate("u1")).thenReturn(before);
        String next = "new@example.org";
        env.setProperty("ssx.profile.A.userEmail.required", "true");
        assertThrows(
                CmException.class,
                () -> profiles.change(actor, before.toBuilder().userEmail(next).build(), false));
        assertThrows(CmException.class, () -> profiles.confirm(actor, Channel.EMAIL, next, "ticket", "bad"));
        verifyNoInteractions(users);
        when(verification.confirm("A", "u1", Channel.EMAIL, next, "ticket", "valid"))
                .thenReturn(true);
        when(users.edit(any()))
                .thenReturn(before.toBuilder().userEmail(next).emailVfYn("Y").build());
        assertEquals(
                "Y",
                profiles.confirm(actor, Channel.EMAIL, next, "ticket", "valid").getEmailVfYn());
        verify(users).edit(argThat(dto -> next.equals(dto.getUserEmail()) && dto.getEmailVfYn() == null));
    }
}
