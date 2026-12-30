package com.nowone.web.mvc.spring.config;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.ct.cmm.dto.CtClient;
import com.nowone.ct.inter.CtInterService;
import com.nowone.ct.inter.CtModelInterService;
import com.nowone.hr.service.HrProfileService;
import com.nowone.web.mvc.controller.AdminProfileController;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.context.support.TestPropertySourceUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

class AdminClientAdmissionTest {
    @TestConfiguration(proxyBeanMethods = false)
    @EnableWebMvc
    static class ProfileConfiguration {
        @Bean
        HrProfileService hrProfileService() {
            return mock(HrProfileService.class);
        }

        @Bean
        AdminProfileController adminProfileController(
                LoggedInfoService loggedInfoService, HrProfileService hrProfileService) {
            return new AdminProfileController(loggedInfoService, hrProfileService, Optional.empty());
        }
    }

    /** 한 앱의 필수 소속을 회수하면 프로필 조회와 변경을 거부하고 같은 세션에서 다른 앱의 접근은 유지한다. */
    @Test
    void rejectsProfileReadAndChangeAfterClientMembershipRevocation() throws Exception {
        try (AnnotationConfigWebApplicationContext context = new AnnotationConfigWebApplicationContext()) {
            context.setServletContext(new MockServletContext());
            TestPropertySourceUtils.addInlinedPropertiesToEnvironment(
                    context,
                    "ssx.default.client.oid=app",
                    "ssx.client.mappings[0].host=other.example.org",
                    "ssx.client.mappings[0].oid=other");
            context.register(ProfileConfiguration.class);
            AdminSecurityTestContext.register(context);
            context.refresh();
            CmUserInfo actor = CmUserInfo.builder()
                    .oid("user")
                    .compOid("company")
                    .role("ADMIN")
                    .build();
            when(context.getBean(LoggedInfoService.class).loginUser()).thenReturn(actor);
            when(context.getBean(CtModelInterService.class).getClient("app"))
                    .thenReturn(CtClient.DTO
                            .builder()
                            .oid("app")
                            .checkUserYn("Y")
                            .itemStatus(CmConst.ItemStatus.ENABLED)
                            .build());
            when(context.getBean(CtModelInterService.class).getClient("other"))
                    .thenReturn(CtClient.DTO
                            .builder()
                            .oid("other")
                            .checkUserYn("N")
                            .itemStatus(CmConst.ItemStatus.ENABLED)
                            .build());
            CtInterService members = context.getBean(CtInterService.class);
            when(members.isExistUser("app", "user")).thenReturn(true);
            MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).build();
            MockHttpSession session = new MockHttpSession();
            String path = "/adm/api/profile";
            mvc.perform(get(path).session(session)).andExpect(status().isOk());
            when(members.isExistUser("app", "user")).thenReturn(false);
            mvc.perform(get(path).session(session)).andExpect(status().isForbidden());
            mvc.perform(put(path)
                            .session(session)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"userAlias\":\"changed\"}"))
                    .andExpect(status().isForbidden());
            mvc.perform(get("https://other.example.org" + path).session(session))
                    .andExpect(status().isOk());
            HrProfileService profiles = context.getBean(HrProfileService.class);
            verify(profiles, times(2)).current(actor);
            verifyNoMoreInteractions(profiles);
        }
    }
}
