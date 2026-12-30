package com.nowone.login.inter.impl;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.login.cmm.constant.LoginConst;
import com.nowone.login.cmm.dto.LoginAlk;
import com.nowone.login.cmm.dto.LoginUserInfo;
import com.nowone.login.inter.LoginUserInterService;
import com.nowone.login.service.LoginAlkService;
import com.nowone.login.service.LoginUserInfoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

/** 로그인 정보와 연결 키의 조회·변경 및 create-only 위임을 공개 inter 계약으로 검증한다. DB 트랜잭션은 이 대역 테스트의 범위 밖이다. */
class DefaultLoginUserInterServiceTest {
    private LoginUserInfoService loginUserInfoService;
    private LoginAlkService loginAlkService;
    private DefaultLoginUserInterService defaultLoginUserInterService;

    @BeforeEach
    void prepareServiceBoundary() {
        loginUserInfoService = mock(LoginUserInfoService.class);
        loginAlkService = mock(LoginAlkService.class);
        defaultLoginUserInterService = new DefaultLoginUserInterService(loginUserInfoService, loginAlkService);
    }

    @Test
    void delegatesToCreateOnlyThenLoadsReturnedOwner() {
        // 소유자 정보 조회는 addIfAbsent 성공 뒤 수행하고 기존 add/upsert로 되돌아가지 않는다.
        LoginAlk.DTO requested = connection();
        LoginAlk.DTO persisted = requested.toBuilder().oid("persisted-alk").build();
        LoginUserInfo.DTO owner = LoginUserInfo.DTO.builder().oid("owner-1").build();
        when(loginAlkService.addIfAbsent(requested)).thenReturn(persisted);
        when(loginUserInfoService.get("owner-1")).thenReturn(owner);
        assertSame(owner, defaultLoginUserInterService.registerAlkIfAbsent(requested));
        InOrder inOrder = inOrder(loginAlkService, loginUserInfoService);
        inOrder.verify(loginAlkService).addIfAbsent(requested);
        inOrder.verify(loginUserInfoService).get("owner-1");
        verify(loginAlkService, never()).add(any(LoginAlk.DTO.class));
        verify(loginAlkService, never()).edit(any(LoginAlk.DTO.class));
    }

    @Test
    void propagatesConflictWithoutOwnerLookupOrLegacyFallback() {
        // 저장 실패를 잡아서 성공/조회로 바꾸지 않는다. 상위 트랜잭션에 동일 예외를 전달한다.
        LoginAlk.DTO requested = connection();
        IllegalStateException failure = new IllegalStateException("fixture conflict");
        when(loginAlkService.addIfAbsent(requested)).thenThrow(failure);
        assertSame(
                failure,
                assertThrows(
                        IllegalStateException.class,
                        () -> defaultLoginUserInterService.registerAlkIfAbsent(requested)));
        verifyNoInteractions(loginUserInfoService);
        verify(loginAlkService, never()).add(any(LoginAlk.DTO.class));
    }

    @Test
    void doesNotFallbackWhenInjectedCreateOnlyServiceIsUnsupported() {
        // 교체된 LoginAlkService가 신규 계약을 구현하지 않았으면 명시적 미지원 오류를 그대로 보낸다.
        LoginAlkService unsupportedService = mock(LoginAlkService.class, CALLS_REAL_METHODS);
        DefaultLoginUserInterService interService =
                new DefaultLoginUserInterService(loginUserInfoService, unsupportedService);
        assertThrows(UnsupportedOperationException.class, () -> interService.registerAlkIfAbsent(connection()));
        verifyNoInteractions(loginUserInfoService);
        verify(unsupportedService, never()).add(any(LoginAlk.DTO.class));
    }

    @Test
    void defaultInterContractRejectsUnsupportedImplementations() {
        // 인터페이스의 실제 default body가 옛 registerAlk/upsert를 대체 호출하지 않는지 확인한다.
        LoginUserInterService loginUserInterService = mock(LoginUserInterService.class, CALLS_REAL_METHODS);
        assertThrows(
                UnsupportedOperationException.class, () -> loginUserInterService.registerAlkIfAbsent(connection()));
        verify(loginUserInterService, never()).registerAlk(any(LoginAlk.DTO.class));
    }

    @Test
    void keepsLegacyRegisterAlkDelegationUnchanged() {
        // 기존 API 사용자의 동작은 유지하되 신규 SNS 소비자가 사용하는 경로와 명확히 구분한다.
        LoginAlk.DTO requested = connection();
        LoginUserInfo.DTO owner = LoginUserInfo.DTO.builder().oid("owner-1").build();
        when(loginUserInfoService.get("owner-1")).thenReturn(owner);
        assertSame(owner, defaultLoginUserInterService.registerAlk(requested));
        verify(loginAlkService).add(requested);
        verify(loginAlkService, never()).addIfAbsent(any(LoginAlk.DTO.class));
    }

    private LoginAlk.DTO connection() {
        return LoginAlk.DTO
                .builder()
                .alkType("SNS")
                .alkSite("google")
                .alkId("subject-hash")
                .userOid("owner-1")
                .build();
    }

    /** 로그인 ID와 내부 식별자를 구별하고 SNS 연결은 저장된 소유자의 로그인 정보를 반환한다. */
    @Test
    void resolvesLoginAndLinkedOwnerByTheirOwnKeys() {
        LoginUserInfo.DTO owner = LoginUserInfo.DTO.builder().oid("owner-1").build();
        LoginAlk.DTO link = connection();
        when(loginUserInfoService.get("owner-1")).thenReturn(owner);
        when(loginUserInfoService.getByLoginId("member")).thenReturn(owner);
        when(loginAlkService.getByAlk("SNS", "google", "subject-hash")).thenReturn(link);

        assertSame(owner, defaultLoginUserInterService.getUserInfo("owner-1"));
        assertSame(owner, defaultLoginUserInterService.getUserInfoByLoginId("member"));
        assertSame(link, defaultLoginUserInterService.getAlk("SNS", "google", "subject-hash"));
        assertSame(owner, defaultLoginUserInterService.getUserInfoByAlk("SNS", "google", "subject-hash"));
    }

    /** 연결이 없거나 등록 정보가 누락되면 조회나 추가 요청 없이 null을 돌려준다. */
    @Test
    void missingConnectionOrInputDoesNotLoadOrCreateAUser() {
        assertNull(defaultLoginUserInterService.getUserInfoByAlk("SNS", "google", "unknown"));
        assertNull(defaultLoginUserInterService.registerLoginInfo(null));
        verifyNoInteractions(loginUserInfoService);
    }

    /** 저장 전후 DTO를 구별해 신규 등록과 수정 및 잠금 해제가 실제 처리 결과를 반환하는지 확인한다. */
    @Test
    void returnsTheResultOfEachAccountChange() {
        LoginUserInfo.DTO request = LoginUserInfo.DTO.builder().build();
        LoginUserInfo.DTO added = LoginUserInfo.DTO.builder().oid("owner-1").build();
        LoginUserInfo.DTO updated = added.toBuilder().userId("member").build();
        when(loginUserInfoService.add(request)).thenReturn(added);
        when(loginUserInfoService.edit(added)).thenReturn(updated);
        when(loginUserInfoService.unlock("owner-1", "operator")).thenReturn(updated);

        assertSame(added, defaultLoginUserInterService.registerLoginInfo(request));
        assertSame(updated, defaultLoginUserInterService.edit(added));
        assertSame(updated, defaultLoginUserInterService.unlock("owner-1", "operator"));
    }

    /** 서로 다른 초기화·변경 인자와 처리자를 사용해 변경 요청이 누락되거나 뒤바뀌지 않도록 한다. */
    @Test
    void forwardsPasswordAndStatusChangesToTheRequestedAccount() {
        defaultLoginUserInterService.delayChangePassword("owner-1", 7);
        defaultLoginUserInterService.initPassword("owner-1", "initial", "salt-a", "operator");
        defaultLoginUserInterService.changePassword("owner-1", "updated", "salt-b", "owner-1");
        defaultLoginUserInterService.changeLoginStatus("owner-1", LoginConst.Status.ACTIVE, "operator");

        verify(loginUserInfoService).delayChangePassword("owner-1", 7);
        verify(loginUserInfoService).initPassword("owner-1", "initial", "salt-a", "operator");
        verify(loginUserInfoService).changePassword("owner-1", "updated", "salt-b", "owner-1");
        verify(loginUserInfoService).changeLoginStatus("owner-1", LoginConst.Status.ACTIVE, "operator");
    }
}
