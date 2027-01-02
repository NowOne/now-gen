package com.nowone.web.mvc.controller.a2ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.web.admin.http.action.impl.DefaultAdminTemplateHtmlHttpAction;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import com.nowone.web.mvc.controller.AdminTemplateController;
import jakarta.servlet.http.HttpServletRequest;
import java.io.InputStream;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.PropertiesPropertySource;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.ui.Model;
import org.springframework.web.method.HandlerMethod;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class A2uiPageControllerTest {
    /** 명령을 찾은 뒤 메뉴 또는 작업 권한이 회수되면 다음 판정에 즉시 반영한다. */
    @Test
    void commands() throws Exception {
        when(http.getLoginInfo(any()))
                .thenReturn(CmUserInfo.builder().oid("reader").compOid("A").build());
        ScopedValue.where(
                        com.nowone.cm.context.CmScopedHelper.CTX,
                        new com.nowone.cm.context.CmRequestContext("r", "sid", "A", "schema"))
                .call(() -> {
                    String path = "/adm/api/a2ui/commands";
                    String permission = "GQL:ShareCodeMutation.add";
                    assertEquals(
                            "[\"GQL:ShareCodeMutation.add\"]",
                            mvc.perform(post(path)
                                            .with(request -> {
                                                request.addUserRole("ADMIN");
                                                return request;
                                            })
                                            .param("path", "/adm/share-code")
                                            .param("access", permission))
                                    .andReturn()
                                    .getResponse()
                                    .getContentAsString());
                    when(access.check("reader", permission)).thenReturn(false);
                    assertEquals(
                            "[]",
                            mvc.perform(post(path)
                                            .with(request -> {
                                                request.addUserRole("ADMIN");
                                                return request;
                                            })
                                            .param("path", "/adm/share-code")
                                            .param("access", permission))
                                    .andReturn()
                                    .getResponse()
                                    .getContentAsString());
                    when(access.check("reader", "/adm/share-code")).thenReturn(false);
                    assertEquals(
                            403,
                            mvc.perform(post(path)
                                            .with(request -> {
                                                request.addUserRole("ADMIN");
                                                return request;
                                            })
                                            .param("path", "/adm/share-code")
                                            .param("access", permission))
                                    .andReturn()
                                    .getResponse()
                                    .getStatus());
                    when(http.getLoginInfo(any()))
                            .thenReturn(CmUserInfo.builder()
                                    .oid("reader")
                                    .compOid("B")
                                    .build());
                    when(access.check("reader", "/adm/share-code")).thenReturn(true);
                    assertEquals(
                            403,
                            mvc.perform(post(path)
                                            .with(request -> {
                                                request.addUserRole("ADMIN");
                                                return request;
                                            })
                                            .param("path", "/adm/share-code")
                                            .param("access", permission))
                                    .andReturn()
                                    .getResponse()
                                    .getStatus());
                    return null;
                });
    }

    private final JsonMapper mapper = new JsonMapper();
    private final HttpModelService http = mock(HttpModelService.class);
    private final CmAccessChecker access = mock(CmAccessChecker.class);
    private final Properties views = new Properties();
    private final MockMvc mvc;

    A2uiPageControllerTest() throws Exception {
        for (String folder : List.of("/config/", "/config/optional/")) {
            try (InputStream xml = getClass().getResourceAsStream(folder + "cfg.template.mappings.xml")) {
                if (xml != null) views.loadFromXML(xml);
            }
        }
        when(http.isLogin(any())).thenReturn(true);
        when(http.getLoginInfo(any()))
                .thenReturn(CmUserInfo.builder().oid("reader").build());
        when(access.check(eq("reader"), any())).thenReturn(true);
        MockEnvironment environment = new MockEnvironment();
        environment.getPropertySources().addLast(new PropertiesPropertySource("templates", views));
        when(http.getProperty(any(), isNull())).thenAnswer(call -> environment.getProperty(call.getArgument(0)));
        when(http.getPath(eq("/adm"), any())).thenAnswer(call -> {
            HttpServletRequest request = call.getArgument(1);
            return request.getRequestURI()
                    .substring(request.getContextPath().length())
                    .replaceFirst("^/adm/?", "");
        });
        DefaultAdminTemplateHtmlHttpAction action =
                new DefaultAdminTemplateHtmlHttpAction(http, null, null, null, null, "/adm", "ttpl.admin.", access) {
                    @Override
                    protected void setPageModel(Model model, String pageId, HttpServletRequest request) {
                        model.addAttribute("userInfo", "private");
                        if (pageId.equals("ttpl.admin.share-code"))
                            model.addAttribute("jsJsonData", "{\"group\":\"sample\"}");
                    }
                };
        A2uiPageController a2ui = new A2uiPageController(null, null, http, action, access, access, mapper);
        mvc = MockMvcBuilders.standaloneSetup(new AdminTemplateController(action), a2ui)
                .addPlaceholderValue("url.admin.tpl.url", "/adm/**")
                .build();
    }

    /** 인터셉터 없이 컨텍스트 경로의 메뉴를 요청해 초기값만 JSON 본문으로 전달하고 사용자 모델을 제외하는지 확인한다. */
    @Test
    void returnsOnlyMenuData() throws Exception {
        MvcResult result = mvc.perform(
                        post("/demo/adm/api/a2ui/pageinfo").contextPath("/demo").param("path", "/adm/share-code"))
                .andReturn();
        assertNull(result.getModelAndView());
        MockHttpServletResponse response = result.getResponse();
        assertEquals(200, response.getStatus());
        assertEquals("application/json", response.getContentType());
        assertEquals("no-store", response.getHeader("Cache-Control"));
        assertEquals(mapper.readTree("""
                        {"kind":"a2ui-page","version":1,"view":"admin/adminShareCode",
                          "data":{"group":"sample"},"readOnly":false}
                        """), mapper.readTree(response.getContentAsByteArray()));
    }

    /** 로그인 만료와 권한 회수 시 메뉴 데이터가 반환되지 않고 각각 401과 403을 유지한다. */
    @Test
    void preservesAccessDecisions() throws Exception {
        when(access.check("reader", "/adm/hr-user")).thenReturn(false);
        assertEquals(
                403,
                mvc.perform(post("/adm/api/a2ui/pageinfo").param("path", "/adm/hr-user"))
                        .andReturn()
                        .getResponse()
                        .getStatus());
        when(http.isLogin(any())).thenReturn(false);
        when(http.getLoginUrl()).thenReturn("/login");
        assertEquals(
                401,
                mvc.perform(post("/adm/api/a2ui/pageinfo").param("path", "/adm/hr-user"))
                        .andReturn()
                        .getResponse()
                        .getStatus());
        assertEquals(
                "/login",
                mvc.perform(get("/adm/hr-user")).andReturn().getResponse().getRedirectedUrl());
    }

    /** 미등록 메뉴를 요청해도 홈 화면을 반환하지 않는다. */
    @Test
    void rejectsUnmappedPages() throws Exception {
        assertEquals(
                404,
                mvc.perform(post("/adm/api/a2ui/pageinfo").param("path", "/adm/not-registered"))
                        .andReturn()
                        .getResponse()
                        .getStatus());
    }

    /** 메뉴별 POST가 기존 HTML 처리로 넘어가지 않고, JSON 주소도 관리자 메뉴 경로만 허용한다. */
    @Test
    void rejectsOldPostAndInvalidPath() throws Exception {
        for (String path : List.of("/adm", "/adm/hr-user", "/adm/a2ui/team")) {
            assertEquals(405, mvc.perform(post(path)).andReturn().getResponse().getStatus());
        }
        for (String path : List.of(
                "/adm/hr-user.js",
                "/public",
                "/adm/../hr-user",
                "/adm/api/a2ui/pages",
                "https://example.org/adm/hr-user")) {
            assertEquals(
                    400,
                    mvc.perform(post("/adm/api/a2ui/pageinfo").param("path", path))
                            .andReturn()
                            .getResponse()
                            .getStatus());
        }
    }

    /** 관리자 메뉴가 아닌 하위 경로는 기존 템플릿 컨트롤러가 그대로 받는다. */
    @Test
    void leavesOtherPathsToTemplateController() throws Exception {
        MvcResult result = mvc.perform(get("/adm/other/detail")).andReturn();
        assertEquals(AdminTemplateController.class, ((HandlerMethod) result.getHandler()).getBeanType());
        assertEquals("fragments/blank", result.getModelAndView().getViewName());
    }

    /** 이전 UI25D 선택값을 보내도 예제 화면과 편집기 JSON의 읽기 전용 모드가 바뀌지 않는다. */
    @Test
    void ignoresLegacyUi25dParameterForPageAndEditor() throws Exception {
        MvcResult page = mvc.perform(get("/adm/a2ui-test").param("ui25d", "1")).andReturn();
        assertEquals(200, page.getResponse().getStatus());
        assertEquals("a2ui/admin", page.getModelAndView().getViewName());
        assertEquals(false, page.getModelAndView().getModel().get("a2uiReadOnly"));

        MockHttpServletResponse response = mvc.perform(
                        post("/adm/api/a2ui/pageinfo?editor=json&ui25d=1").param("path", "/adm/a2ui-test"))
                .andReturn()
                .getResponse();
        assertEquals(200, response.getStatus());
        JsonNode value = mapper.readTree(response.getContentAsByteArray());
        assertEquals("admin/adminHrDeptUser", value.required("view").asString());
        assertEquals(false, value.required("readOnly").asBoolean());
    }

    /** 배포된 모든 메뉴에서 첫 GET은 공통 문서, 이전 UI 선택값이 섞인 POST도 해당 메뉴 JSON만 반환한다. */
    @Test
    void opensAllMappedMenus() throws Exception {
        int count = 0;
        for (String key : views.stringPropertyNames()) {
            if (!key.startsWith("ttpl.admin.") || key.endsWith(".js") || key.equals("ttpl.admin.a2ui-test")) continue;
            String original = views.getProperty(key);
            String path = "ttpl.admin.index".equals(key) ? "/adm" : "/adm/" + key.substring(11);
            MvcResult first = mvc.perform(get(path).param("ui", "classic")).andReturn();
            assertEquals(A2uiPageController.class, ((HandlerMethod) first.getHandler()).getBeanType());
            assertEquals("a2ui/admin", first.getModelAndView().getViewName());
            assertEquals(original, first.getModelAndView().getModel().get("a2uiView"));
            assertNull(first.getModelAndView().getModel().get("pageJs"), key);
            for (String ui : List.of("", "classic", "a2ui", "nowjs")) {
                MvcResult result = mvc.perform(post("/adm/api/a2ui/pageinfo")
                                .param("path", path)
                                .param("ui", ui)
                                .param("a2uiView", "admin/notAllowed"))
                        .andReturn();
                assertEquals(A2uiPageController.class, ((HandlerMethod) result.getHandler()).getBeanType());
                assertNull(result.getModelAndView(), key);
                MockHttpServletResponse response = result.getResponse();
                assertEquals("application/json", response.getContentType(), key);
                assertEquals("no-store", response.getHeader("Cache-Control"));
                assertEquals(
                        original,
                        mapper.readTree(response.getContentAsByteArray())
                                .required("view")
                                .asString());
            }
            count++;
        }
        assertEquals(views.containsKey("ttpl.admin.flm-attach") ? 58 : 42, count);
    }
}
