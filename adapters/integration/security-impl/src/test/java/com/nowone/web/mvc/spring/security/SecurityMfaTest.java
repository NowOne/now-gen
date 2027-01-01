package com.nowone.web.mvc.spring.security;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.crypto.service.KeyPairService;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.http.service.HttpLoginFailService;
import com.nowone.cm.http.service.HttpLoginSuccessService;
import com.nowone.cm.service.CmClientResolver;
import com.nowone.common.inter.LoginInterService;
import com.nowone.common.inter.LoginSessionInterService;
import com.nowone.common.inter.PasswordInterService;
import com.nowone.common.inter.SchemaInterService;
import com.nowone.common.inter.TwoFactorInterService;
import com.nowone.common.inter.UserInfoInterService;
import com.nowone.web.cm.service.WebScriptCrypto;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SecurityMfaTest {
    private final TwoFactorInterService twoFactorInterService = mock(TwoFactorInterService.class);
    private final SecurityWebAuthenticationDetails details = mock(SecurityWebAuthenticationDetails.class);
    private final CmUserInfo user =
            CmUserInfo.builder().compOid("c1").oid("u1").userId("alice").build();

    private SecurityAuthenticationProvider provider() {
        return new SecurityAuthenticationProvider(
                mock(WebScriptCrypto.class),
                mock(KeyPairService.class),
                mock(LoginInterService.class),
                mock(LoginSessionInterService.class),
                mock(PasswordInterService.class),
                twoFactorInterService,
                mock(UserInfoInterService.class),
                mock(HttpLoginSuccessService.class),
                mock(HttpLoginFailService.class),
                mock(SchemaInterService.class),
                mock(CmClientResolver.class));
    }

    /** 입력한 값과 사용자 식별자를 기존 계약으로 전달하고 주입된 검증기가 허용할 때만 통과한다. */
    @Test
    void delegatesToTwoFactorService() {
        when(details.getParameter(CmParam.TWO_FACTOR_VALUE)).thenReturn("sample");
        when(twoFactorInterService.checkValue(any())).thenReturn(true);
        provider().checkTwoFactor(user, Map.of(), details, false);
        verify(twoFactorInterService)
                .checkValue(argThat(request -> "u1".equals(request.get(CmParam.USER_OID))
                        && "alice".equals(request.get(CmParam.USER_ID))
                        && "sample".equals(request.get(CmParam.TWO_FACTOR_VALUE))
                        && Boolean.FALSE.equals(request.get(CmParam.IS_ADMIN))));
    }

    /** 입력이 없으면 호출 전에 차단하고 입력이 있어도 검증기가 거절하면 로그인을 중단한다. */
    @Test
    void rejectsMissingAndInvalidValues() {
        SecurityAuthenticationProvider provider = provider();
        assertThatThrownBy(() -> provider.checkTwoFactor(user, Map.of(), details, false))
                .isInstanceOf(SecurityAuthenticationException.class);
        verifyNoInteractions(twoFactorInterService);
        when(details.getParameter(CmParam.TWO_FACTOR_VALUE)).thenReturn("sample");
        assertThatThrownBy(() -> provider.checkTwoFactor(user, Map.of(), details, false))
                .isInstanceOf(SecurityAuthenticationException.class);
        verify(twoFactorInterService).checkValue(any());
    }
}
