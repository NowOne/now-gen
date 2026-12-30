package com.nowone.common.service.impl;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.util.DateUtil;
import com.nowone.common.dto.LoginCheck;
import com.nowone.common.inter.AuthInterService;
import com.nowone.common.inter.ConfigInterService;
import com.nowone.ct.inter.CtModelInterService;
import com.nowone.login.cmm.dto.LoginInUser;
import com.nowone.login.inter.LoginInfoInterService;
import com.nowone.login.inter.LoginUserInterService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.MockedStatic;

class DefaultLoginInterServiceTest {
    /** 마지막 갱신의 정확히 60초 후부터 유휴 만료를 연장하고 최대 시각은 유지한다. */
    @ParameterizedTest(name = "renewsAtSixtySeconds({index})")
    @CsvSource({"59999,0", "60000,1", "60001,1"})
    void renewsAtSixtySeconds(long elapsed, int calls) {
        LoginInfoInterService loginInfo = mock(LoginInfoInterService.class);
        DefaultLoginInterService login = new DefaultLoginInterService(
                mock(LoginUserInterService.class),
                loginInfo,
                mock(AuthInterService.class),
                mock(ConfigInterService.class),
                mock(CtModelInterService.class));
        LoginInUser.DTO session = LoginInUser.DTO
                .builder()
                .oid("sid")
                .expiredYn(CmConst.NO)
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .lastConnTime(1000L)
                .nextExpiredTime(70000L)
                .maxExpiredTime(90000L)
                .nextAge(60)
                .build();
        try (MockedStatic<DateUtil> time = mockStatic(DateUtil.class)) {
            time.when(DateUtil::currentTime).thenReturn(1000L + elapsed);
            assertTrue(login.checkLogin(LoginCheck.Request.builder().sid("sid").build(), session));
        }
        verify(loginInfo, times(calls)).changeNextExpiredTime("sid", 90000L);
        verifyNoMoreInteractions(loginInfo);
    }
}
