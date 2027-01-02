package com.nowone.web.admin.http.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.dto.CmUserInfo;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.Environment;

class DefaultAdminHttpModelServiceTest {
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
