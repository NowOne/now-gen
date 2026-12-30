package com.nowone.login.graphql.service.impl;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.action.CmDataMap;
import com.nowone.cm.action.InterAction;
import com.nowone.cm.dto.CharArrayTime;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.common.action.PasswordGenCmAction;
import com.nowone.common.inter.ConfigInterService;
import com.nowone.common.inter.CryptoUtilInterService;
import com.nowone.common.inter.PasswordInterService;
import com.nowone.login.service.LoginUserInfoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DefaultLoginUserInfoGqlServiceTest {
    private final LoggedInfoService loggedInfoService = mock(LoggedInfoService.class);
    private final PasswordInterService passwordInterService = mock(PasswordInterService.class);
    private final CryptoUtilInterService cryptoUtilInterService = mock(CryptoUtilInterService.class);
    private final ConfigInterService configInterService = mock(ConfigInterService.class);
    private final PasswordGenCmAction passwordGenCmAction = mock(PasswordGenCmAction.class);
    private final DefaultLoginUserInfoGqlService service = new DefaultLoginUserInfoGqlService(
            mock(LoginUserInfoService.class),
            loggedInfoService,
            passwordInterService,
            cryptoUtilInterService,
            configInterService,
            passwordGenCmAction,
            mock(InterAction.class));

    @BeforeEach
    void setUp() {
        when(loggedInfoService.loginUser())
                .thenReturn(CmUserInfo.builder().compOid("company").build());
    }

    /** 새 입력이 없으면 두 자동 초기화 방식 모두 해당 생성값을 정책 검사 없이 저장하도록 요청한다. */
    @ParameterizedTest(name = "skipsValidationForGeneratedPasswords({index})")
    @ValueSource(strings = {"fixed", "random"})
    void skipsValidationForGeneratedPasswords(String method) {
        when(configInterService.get("password.init.method", "random")).thenReturn(method);
        char[] generated = "generated".toCharArray();
        when(passwordGenCmAction.perform(any(CmDataMap.class))).thenReturn(generated);

        service.initPassword("account", null, "admin");

        verify(passwordGenCmAction).perform(argThat(data -> method.equals(data.getString("type"))));
        verify(passwordInterService).initPassword(eq("account"), same(generated), eq("admin"), eq(false));
        verifyNoInteractions(cryptoUtilInterService);
    }

    /** 자동 초기화 설정에서도 관리자가 값을 보내면 직접 입력이므로 복호화 후 정책 검사를 요청한다. */
    @ParameterizedTest(name = "validatesExplicitPasswordRegardlessOfMethod({index})")
    @ValueSource(strings = {"input", "fixed", "random"})
    void validatesExplicitPasswordRegardlessOfMethod(String method) {
        when(configInterService.get("password.init.method", "random")).thenReturn(method);
        when(cryptoUtilInterService.decryptWebPki("company", "encrypted"))
                .thenReturn(new CharArrayTime("input".toCharArray(), new char[0]));

        service.initPassword("account", "encrypted", "admin");

        verify(passwordInterService).initPassword(eq("account"), any(char[].class), eq("admin"), eq(true));
        verifyNoInteractions(passwordGenCmAction);
    }
}
