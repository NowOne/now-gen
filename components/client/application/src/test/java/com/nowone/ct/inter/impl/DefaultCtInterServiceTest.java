package com.nowone.ct.inter.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.ct.cmm.dto.CtClientUser;
import com.nowone.ct.service.CtClientService;
import com.nowone.ct.service.CtClientUriService;
import com.nowone.ct.service.CtClientUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultCtInterServiceTest {
    @Mock
    private CtClientService ctClientService;

    @Mock
    private CtClientUriService ctClientUriService;

    @Mock
    private CtClientUserService ctClientUserService;

    private DefaultCtInterService service;

    @BeforeEach
    void setUp() {
        service = new DefaultCtInterService(ctClientService, ctClientUriService, ctClientUserService);
    }

    /** 같은 사용자라도 활성 연결이 있는 클라이언트만 허용한다. */
    @Test
    void requiresRegistrationForTheRequestedClient() {
        when(ctClientUserService.get("client-a", "user")).thenReturn(link(CmConst.ItemStatus.ENABLED));

        assertThat(service.isExistUser("client-a", "user")).isTrue();
        assertDenied("client-b");
    }

    /** 비활성 연결이 존재해도 사용자를 허용하지 않는다. */
    @Test
    void rejectsDisabledLink() {
        when(ctClientUserService.get("client-a", "user")).thenReturn(link(CmConst.ItemStatus.DISABLED));

        assertDenied("client-a");
    }

    private CtClientUser.DTO link(String status) {
        return CtClientUser.DTO
                .builder()
                .clientOid("client-a")
                .userOid("user")
                .itemStatus(status)
                .build();
    }

    private void assertDenied(String client) {
        CmException error = assertThrows(CmException.class, () -> service.isExistUser(client, "user"));
        assertThat(error.getErrorId()).isEqualTo(CmErrorCode.CLIENT_USER_NOT_ALLOWED.getErrorId());
    }
}
