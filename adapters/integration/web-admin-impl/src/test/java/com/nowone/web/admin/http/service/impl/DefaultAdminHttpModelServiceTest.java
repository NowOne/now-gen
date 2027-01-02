package com.nowone.web.admin.http.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.dto.CmUserInfo;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.Environment;

class DefaultAdminHttpModelServiceTest {
    /** 같은 Client 식별자를 사용하는 두 회사 중 현재 회사 배치만 조회하고 빈 문맥에서는 설정을 읽지 않는다. */
    @Test
    void clientViewScope() {
        Environment env = mock();
        CmUserInfo actor = CmUserInfo.builder().oid("user").compOid("A").build();
        assertEquals("", DefaultAdminHttpModelService.clientViews(env, actor, ""));
        assertEquals("", DefaultAdminHttpModelService.clientViews(env, null, "web"));
        verifyNoInteractions(env);
        when(env.getProperty("ssx.web.views.client.A.web", "")).thenReturn("a");
        when(env.getProperty("ssx.web.views.client.B.web", "")).thenReturn("b");
        assertEquals("a", DefaultAdminHttpModelService.clientViews(env, actor, "web"));
        verify(env, never()).getProperty("ssx.web.views.client.B.web", "");
    }

    /** 같은 Client 이름을 쓰는 두 회사와 비로그인 요청에 현재 회사에 등록된 형식만 제공한다. */
    @Test
    void scopedFormats() {
        Environment env = mock();
        when(env.getProperty("ssx.web.formats.company.A", "")).thenReturn("A");
        when(env.getProperty("ssx.web.formats.client.A.web", "")).thenReturn("aw");
        when(env.getProperty("ssx.web.formats.company.B", "")).thenReturn("B");
        when(env.getProperty("ssx.web.formats.client.B.web", "")).thenReturn("bw");
        assertEquals(Map.of(), DefaultAdminHttpModelService.formats(env, null, "web"));
        verifyNoInteractions(env);
        for (String id : new String[] {"A", "B"}) {
            CmUserInfo actor = CmUserInfo.builder().oid("user").compOid(id).build();
            assertEquals(
                    Map.of("companyFormats", id, "clientFormats", id.toLowerCase() + "w"),
                    DefaultAdminHttpModelService.formats(env, actor, "web"));
        }
    }
}
