package com.nowone.web.mvc.spring.security;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.CmParam;
import com.nowone.cm.crypto.service.KeyPairService;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.http.service.HttpLoginFailService;
import com.nowone.cm.http.service.HttpLoginSuccessService;
import com.nowone.cm.service.CmClientResolver;
import com.nowone.common.inter.LoginInterService;
import com.nowone.common.inter.LoginSessionInterService;
import com.nowone.common.inter.MfaInterService;
import com.nowone.common.inter.MfaRequest;
import com.nowone.common.inter.MfaResult;
import com.nowone.common.inter.PasswordInterService;
import com.nowone.common.inter.SchemaInterService;
import com.nowone.common.inter.TwoFactorInterService;
import com.nowone.common.inter.UserInfoInterService;
import com.nowone.web.cm.service.WebScriptCrypto;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SecurityMfaTest {
    private final TwoFactorInterService legacy = mock(TwoFactorInterService.class);
    private final SecurityWebAuthenticationDetails details = mock(SecurityWebAuthenticationDetails.class);
    private final CmUserInfo user =
            CmUserInfo.builder().compOid("c1").oid("u1").userId("alice").build();

    private SecurityAuthenticationProvider provider(MfaInterService mfaInterService) {
        return new SecurityAuthenticationProvider(
                mock(WebScriptCrypto.class),
                mock(KeyPairService.class),
                mock(LoginInterService.class),
                mock(LoginSessionInterService.class),
                mock(PasswordInterService.class),
                legacy,
                mock(UserInfoInterService.class),
                mock(HttpLoginSuccessService.class),
                mock(HttpLoginFailService.class),
                mock(SchemaInterService.class),
                mock(CmClientResolver.class),
                mfaInterService);
    }

    /** 요청하지 않은 로그인은 주입된 제공자를 호출하지 않고 요청한 로그인만 회사·사용자·작업을 전달한다. */
    @Test
    void onlyRequestedLoginInvokesProvider() {
        MfaInterService mfaInterService = mock(MfaInterService.class);
        SecurityAuthenticationProvider provider = provider(mfaInterService);
        provider.checkRequestedMfa(user, Map.of(), details, false);
        verifyNoInteractions(mfaInterService);
        when(details.getParameter(CmParam.TWO_FACTOR_CHECK)).thenReturn(CmConst.YES);
        when(mfaInterService.request(new MfaRequest("c1", "u1", "login"))).thenReturn(MfaResult.SUCCESS);
        provider.checkRequestedMfa(user, Map.of(), details, false);
        verifyNoInteractions(legacy);
    }

    /** 필수 인증은 실패·만료·미연결 또는 응답 누락 시 기존 검증기로 우회하지 않고 로그인 전에 중단한다. */
    @Test
    void onlyExplicitSuccessPasses() {
        when(details.getParameter(CmParam.TWO_FACTOR_CHECK)).thenReturn(CmConst.YES);
        for (MfaResult result : new MfaResult[] {MfaResult.FAILED, MfaResult.EXPIRED, MfaResult.UNAVAILABLE, null}) {
            SecurityAuthenticationProvider provider = provider(request -> result);
            assertThatThrownBy(() -> provider.checkRequestedMfa(user, Map.of(), details, false))
                    .isInstanceOf(SecurityAuthenticationException.class);
        }
        verifyNoInteractions(legacy);
    }

    /** 새 제공자가 없는 기존 구성은 사용자가 입력한 값을 기존 검증기에 전달하고 거절 결과를 유지한다. */
    @Test
    void legacyCheckStillApplies() {
        when(details.getParameter(CmParam.TWO_FACTOR_CHECK)).thenReturn(CmConst.YES);
        when(details.getParameter(CmParam.TWO_FACTOR_VALUE)).thenReturn("sample");
        SecurityAuthenticationProvider provider = provider(null);
        assertThatThrownBy(() -> provider.checkRequestedMfa(user, Map.of(), details, false))
                .isInstanceOf(SecurityAuthenticationException.class);
        verify(legacy).checkValue(any());
    }
}
