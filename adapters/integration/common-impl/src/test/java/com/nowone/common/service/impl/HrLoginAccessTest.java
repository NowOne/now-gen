package com.nowone.common.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.common.dto.AuthCheck;
import com.nowone.common.inter.PasswordInterService;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.inter.HrUserInfoInterService;
import com.nowone.login.cmm.dto.LoginUserInfo;
import com.nowone.login.inter.LoginInfoInterService;
import com.nowone.login.inter.LoginUserInterService;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class HrLoginAccessTest {

    private static final String OID = "employee-1";
    private static final String ID = "employee";
    private final LoginUserInterService loginUserInterService = mock(LoginUserInterService.class);
    private final PasswordInterService passwordInterService = mock(PasswordInterService.class);
    private final HrUserInfoInterService hrUserInfoInterService = mock(HrUserInfoInterService.class);
    private final DefaultAuthInterService auth =
            new DefaultAuthInterService(loginUserInterService, passwordInterService, hrUserInfoInterService);

    /** 휴직, 복직 후 관리자 잠금, 두 제한이 모두 해제된 경우의 인증 결과를 비교한다. */
    @Test
    void eachRestrictionMustBeReleasedIndependently() {
        LoginUserInfo.DTO unlocked = account(CmConst.NO);
        LoginUserInfo.DTO locked = account(CmConst.YES);
        when(loginUserInterService.getUserInfoByLoginId(ID)).thenReturn(unlocked, locked, unlocked);
        when(hrUserInfoInterService.getForAuthentication(OID)).thenReturn(user("LEAVE"), user("ACTIVE"));
        when(passwordInterService.checkPassword(any(LoginUserInfo.DTO.class), any(CharSequence.class)))
                .thenReturn(true);

        assertThat(assertThrows(CmException.class, () -> auth.authenticate(request()))
                        .getErrorId())
                .isEqualTo(CmErrorCode.NOT_USED.getErrorId());
        assertThat(assertThrows(CmException.class, () -> auth.authenticate(request()))
                        .getErrorId())
                .isEqualTo(CmErrorCode.USER_ACCOUNT_IS_LOCKED.getErrorId());
        assertThat(auth.authenticate(request()).isValid()).isTrue();
        verify(loginUserInterService, never()).unlock(any(), any());
    }

    /** 계정은 활성이고 비밀번호가 맞아도 연결된 HR 사용자 원본이 없으면 인증을 거부한다. */
    @Test
    void missingLinkedUserBlocksAuthentication() {
        when(loginUserInterService.getUserInfoByLoginId(ID)).thenReturn(account(CmConst.NO));

        assertThat(assertThrows(CmException.class, () -> auth.authenticate(request()))
                        .getErrorId())
                .isEqualTo(CmErrorCode.USER_NOT_FOUND.getErrorId());
        verify(passwordInterService, never()).checkPassword(any(LoginUserInfo.DTO.class), any(CharSequence.class));
    }

    /** HR 복직 통지가 로그인 계정의 HR 항목만 갱신하고 별도 잠금 필드를 건드리지 않는지 확인한다. */
    @Test
    void reinstatementOnlyUpdatesHrAccess() {
        LoginUserInfo.DTO locked =
                account(CmConst.YES).toBuilder().hrAccessYn(CmConst.NO).build();
        when(loginUserInterService.getUserInfo(OID)).thenReturn(locked);

        new HrLoginAccessListener(loginUserInterService, mock(LoginInfoInterService.class))
                .synchronize(new HrUser.Event(HrUser.Event.EDIT, user("ACTIVE"), user("LEAVE")));

        ArgumentCaptor<LoginUserInfo.DTO> patch = ArgumentCaptor.forClass(LoginUserInfo.DTO.class);
        verify(loginUserInterService).edit(patch.capture());
        assertThat(patch.getValue().getOid()).isEqualTo(OID);
        assertThat(patch.getValue().getHrAccessYn()).isEqualTo(CmConst.YES);
        assertThat(patch.getValue().getLockedYn()).isNull();
        assertThat(patch.getValue().getLockedTime()).isNull();
    }

    /** HR 비연결로 명시한 계정만 원본을 조회하지 않고 자격 증명으로 인증한다. */
    @Test
    void explicitlyStandaloneAccountUsesOnlyAccountStatus() {
        LoginUserInfo.DTO standalone =
                account(CmConst.NO).toBuilder().hrLinkedYn(CmConst.NO).build();
        when(loginUserInterService.getUserInfoByLoginId(ID)).thenReturn(standalone);
        when(passwordInterService.checkPassword(any(LoginUserInfo.DTO.class), any(CharSequence.class)))
                .thenReturn(true);

        AuthCheck.Response response = auth.authenticate(request());

        assertThat(response.isValid()).isTrue();
        assertThat(response.isStandalone()).isTrue();
        verifyNoInteractions(hrUserInfoInterService);
    }

    /** 등록하지 않은 수단은 계정·HR·비밀번호 조회 전에 거부하며 입력 자격 증명을 정리한다. */
    @Test
    void rejectsUnknownMethodBeforeAccountLookup() {
        AuthCheck.Request unsupported =
                request().toBuilder().authMethod("MISSING").build();
        assertThat(assertThrows(CmException.class, () -> auth.authenticate(unsupported))
                        .getErrorId())
                .isEqualTo(CmErrorCode.NOT_SUPPORTED_METHOD.getErrorId());
        assertThat(unsupported.getUserId()).isNull();
        verifyNoInteractions(loginUserInterService, passwordInterService, hrUserInfoInterService);
    }

    private AuthCheck.Request request() {
        return AuthCheck.Request.builder()
                .userId(ID)
                .passBytes("valid-password".getBytes(StandardCharsets.UTF_8))
                .authCheckOnly(true)
                .lockPeriod(1)
                .build();
    }

    private LoginUserInfo.DTO account(String locked) {
        return LoginUserInfo.DTO
                .builder()
                .oid(OID)
                .userId(ID)
                .compOid("company")
                .loginStatus("ACTIVE")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .loginStartTime(0L)
                .loginEndTime(0L)
                .lockedYn(locked)
                .lockedTime(1000L)
                .passFailTime(0L)
                .build();
    }

    private HrUser.DTO user(String status) {
        return HrUser.DTO
                .builder()
                .oid(OID)
                .userId(ID)
                .userStatus(status)
                .itemStatus("ACTIVE".equals(status) ? CmConst.ItemStatus.ENABLED : CmConst.ItemStatus.DISABLED)
                .build();
    }

    /** 인증 객체를 문자열로 변환해도 요청·응답의 인증정보와 사용자 입력을 남기지 않는다. */
    @Test
    void preventsAuthenticationLogDisclosure() {
        AuthCheck.Request request = AuthCheck.Request.builder()
                .userId("restricted")
                .password("restricted")
                .trsPassword("restricted")
                .alkId("restricted")
                .remoteIp("restricted")
                .passBytes(new byte[] {73, 74})
                .params(java.util.Map.of("token", "restricted"))
                .build();
        assertThat(request.toString()).doesNotContain("restricted", "73", "74");
        assertThat(AuthCheck.Response.builder()
                        .userId("restricted")
                        .params(java.util.Map.of("credential", "restricted"))
                        .build()
                        .toString())
                .doesNotContain("restricted");
    }

    /** 인증 상태를 읽은 객체에서도 로그인 자격 자료를 로그에 포함하지 않는다. */
    @Test
    void hidesStoredAccountCredentials() {
        var account = LoginUserInfo.DTO
                .builder()
                .password("restricted")
                .passwordSalt("restricted")
                .loginEncValue("restricted")
                .build();
        assertThat(account.toString()).doesNotContain("restricted");
    }
}
