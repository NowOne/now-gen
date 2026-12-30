package com.nowone.web.mvc.controller;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.web.mvc.spring.config.ClientRules;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.web.csrf.DefaultCsrfToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

class AdminSessionControllerTest {
    private final LoggedInfoService loggedInfoService = mock(LoggedInfoService.class);
    private final CmAccessChecker cmAccessChecker = mock(CmAccessChecker.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new AdminSessionController(
                    loggedInfoService,
                    cmAccessChecker,
                    (user, oid) -> "east",
                    new ClientRules(Map.of(
                            "east",
                            new ClientRules.Rule(false, null, null, null, null, null, null, "dark", "compact")))))
            .build();
    private final MockHttpSession session = new MockHttpSession();

    private MockHttpServletRequestBuilder request() {
        return get("/sample/adm/api/session")
                .contextPath("/sample")
                .session(session)
                .with(request -> {
                    request.addUserRole("ADMIN");
                    return request;
                });
    }

    private MockHttpServletRequestBuilder authenticated() {
        when(loggedInfoService.loginUser())
                .thenReturn(CmUserInfo.builder()
                        .oid("operator")
                        .compOid("company")
                        .loginTime(42)
                        .userName("internal")
                        .build());
        return request().requestAttr("_csrf", new DefaultCsrfToken("X-XSRF-TOKEN", "_csrf", "example"));
    }

    /** 비로그인 요청과 CSRF가 없는 요청은 세션 정보를 반환하거나 캐시하지 않아야 한다. */
    @Test
    void rejectsIncompleteAuthentication() throws Exception {
        mvc.perform(request())
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(content().string(""));
        mvc.perform(authenticated()).andExpect(status().isUnauthorized());
        session.setAttribute(CmParam.SID, "login-one");
        mvc.perform(request())
                .andExpect(status().isForbidden())
                .andExpect(content().string(""));
    }

    /** 같은 관리자에게 다른 메뉴만 허용해 HR 권한과 세션 확인이 독립적인지 비교한다. */
    @Test
    void enforcesPageAccessWithinContext() throws Exception {
        session.setAttribute(CmParam.SID, "login-one");
        session.setMaxInactiveInterval(1800);
        when(cmAccessChecker.check("operator", "/adm/am-menu")).thenReturn(true);
        mvc.perform(authenticated().param("page", "hr-dept-user"))
                .andExpect(status().isForbidden())
                .andExpect(content().string(""));
        mvc.perform(authenticated().param("page", "am-menu"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.clientOid").value("east"))
                .andExpect(jsonPath("$.expiresInSeconds").value(1800))
                .andExpect(jsonPath("$.theme").value("dark"))
                .andExpect(jsonPath("$.layout").value("compact"))
                .andExpect(jsonPath("$.owner").value("operator:company:42"))
                .andExpect(jsonPath("$.csrfHeader").value("X-XSRF-TOKEN"))
                .andExpect(jsonPath("$.csrfToken").value("example"))
                .andExpect(jsonPath("$.userName").doesNotExist())
                .andExpect(jsonPath("$.sid").doesNotExist());
    }

    /** 같은 회사의 같은 사용자도 재로그인 시 구분값이 바뀌고 원본 SID는 노출되지 않아야 한다. */
    @Test
    void separatesRepeatedLogin() throws Exception {
        String first = generation("login-one");
        assertTrue(first.matches("[0-9a-f]{64}"));
        assertNotEquals(first, generation("login-two"));
    }

    private String generation(String sid) throws Exception {
        session.setAttribute(CmParam.SID, sid);
        String response = mvc.perform(authenticated())
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return new JsonMapper().readTree(response).get("generation").asString();
    }
}
