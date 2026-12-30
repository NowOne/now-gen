package com.nowone.web.mvc.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.share.service.ShareMessageService;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class AdminMessageControllerTest {
    private final LoggedInfoService logged = mock(LoggedInfoService.class);
    private final CmAccessChecker access = mock(CmAccessChecker.class);
    private final ShareMessageService messages = mock(ShareMessageService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new AdminMessageController(logged, access, messages))
            .build();

    private MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder request) {
        when(logged.loginUser())
                .thenReturn(CmUserInfo.builder().oid("operator").compOid("A").build());
        return request.with(req -> {
            req.addUserRole("ADMIN");
            return req;
        });
    }

    @Test
    void usesAuthenticatedCompanyAndRequiresConfigurationAccessForWrites() throws Exception {
        String path = "/adm/api/messages/ko";
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        when(messages.messages("A", "ko")).thenReturn(Map.of("action.save", "기록"));
        mvc.perform(admin(get(path).param("company", "B")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messages['action.save']").value("기록"))
                .andExpect(jsonPath("$.canManage").value(false))
                .andExpect(header().string("Cache-Control", "no-store"));
        String body = """
            {"key":"action.save","value":"기록"}
            """;
        mvc.perform(admin(put(path).contentType("application/json").content(body)))
                .andExpect(status().isForbidden());
        verify(messages, never()).change(anyString(), anyString(), anyString(), anyString());
        when(access.check("operator", "/adm/share-config")).thenReturn(true);
        mvc.perform(admin(put(path)
                        .param("company", "B")
                        .contentType("application/json")
                        .content(body)))
                .andExpect(status().isNoContent());
        verify(messages).change("A", "ko", "action.save", "기록");
    }
}
