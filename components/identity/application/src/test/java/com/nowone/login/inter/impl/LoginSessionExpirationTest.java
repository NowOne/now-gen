package com.nowone.login.inter.impl;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.nowone.login.cmm.dto.LoginInUser;
import com.nowone.login.service.LoginInUserService;
import com.nowone.login.service.LoginUserInfoService;
import org.junit.jupiter.api.Test;

class LoginSessionExpirationTest {

    /** 같은 접속 만료가 반복돼도 실제 계정 집계를 최초 전환에만 감소시킨다. */
    @Test
    void reducesOwnerCountOnceWhenExpirationIsRepeated() {
        LoginInUserService loginInUserService = mock(LoginInUserService.class);
        LoginUserInfoService loginUserInfoService = mock(LoginUserInfoService.class);
        DefaultLoginInfoInterService service =
                new DefaultLoginInfoInterService(loginInUserService, loginUserInfoService);
        when(loginInUserService.get("connection"))
                .thenReturn(LoginInUser.DTO
                        .builder()
                        .oid("connection")
                        .userOid("owner")
                        .build());
        when(loginInUserService.expire("connection", "LOGOUT", "owner")).thenReturn("connection", (String) null);

        service.expire("connection", "LOGOUT", "owner");
        service.expire("connection", "LOGOUT", "owner");

        verify(loginUserInfoService, times(2)).lockAccount("owner");
        verify(loginUserInfoService).plusLoggedCount("owner", -1);
        verifyNoMoreInteractions(loginUserInfoService);
    }
}
