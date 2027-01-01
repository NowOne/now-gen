package com.nowone.web.mvc.controller.a2ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nowone.cm.a2ui.A2uiPageCatalog;
import com.nowone.cm.a2ui.A2uiPageCommand;
import com.nowone.cm.a2ui.A2uiPageException;
import com.nowone.cm.a2ui.A2uiPageException.Reason;
import com.nowone.cm.a2ui.A2uiPageService;
import com.nowone.cm.a2ui.impl.DefaultA2uiPageCatalog;
import com.nowone.cm.a2ui.impl.DefaultA2uiPageService;
import com.nowone.cm.a2ui.impl.FileA2uiPageRepository;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.web.admin.http.action.impl.DefaultAdminTemplateHtmlHttpAction;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.ui.ExtendedModelMap;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

class A2uiPageStoreTest {
    private static final Path NOW_JS = Path.of("../../ui/runtime");
    private static final Path CATALOG = NOW_JS.resolveSibling("catalog/a2ui-admin.catalog.json");

    @TempDir
    Path directory;

    private final ObjectMapper mapper = new ObjectMapper();

    private JsonNode fixture(String name) {
        return mapper.readTree(
                NOW_JS.resolve("test/fixtures/a2ui/" + name + ".page.json").toFile());
    }

    /** 저장 화면의 문서 GET과 pageinfo POST는 같은 게시본을 제공해야 한다. */
    @Test
    void returnsSameSavedPageInMvcViewAndPageInfo() throws Exception {
        HttpModelService http = mock(HttpModelService.class);
        CmAccessChecker access = mock(CmAccessChecker.class);
        A2uiPageService service = open();
        A2uiPageCatalog catalog = new A2uiPageStore().a2uiPageCatalog(mapper);
        DefaultAdminTemplateHtmlHttpAction action =
                new DefaultAdminTemplateHtmlHttpAction(http, null, null, null, null, "/adm", "ttpl.admin.", access);
        A2uiPageController controller = new A2uiPageController(service, catalog, http, action, access, access, mapper);
        when(http.isLogin(any())).thenReturn(true);
        when(http.getPath(eq("/adm"), any())).thenAnswer(call -> {
            HttpServletRequest original = call.getArgument(1);
            assertEquals("/adm/hr-dept-user", original.getRequestURI());
            return "hr-dept-user";
        });
        when(http.getProperty("ttpl.admin.hr-dept-user", null)).thenReturn("admin/adminHrDeptUser");
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addUserRole("ADMIN");
        when(http.getLoginInfo(any()))
                .thenReturn(CmUserInfo.builder().oid("reader").compOid("a").build());
        when(access.check("reader", "/adm/hr-dept-user")).thenReturn(true);
        JsonNode spec = fixture("hr-dept-user");
        service.save(new A2uiPageCommand("a", "team", "hr-dept-user", 0, spec));
        request.setMethod("GET");
        ExtendedModelMap model = new ExtendedModelMap();
        assertEquals("a2ui/admin", controller.open("team", model, request, new MockHttpServletResponse()));
        assertEquals("admin/adminHrDeptUser", model.get("a2uiView"));
        JsonNode saved = mapper.readTree((String) model.get("savedPage"));
        assertEquals("team", saved.required("slug").asString());
        MockMvc mvc = MockMvcBuilders.standaloneSetup(controller).build();
        MockHttpServletResponse response = mvc.perform(post("/adm/api/a2ui/pageinfo")
                        .param("path", "/adm/a2ui/team")
                        .with(post -> {
                            post.addUserRole("ADMIN");
                            return post;
                        }))
                .andReturn()
                .getResponse();
        assertEquals(200, response.getStatus());
        assertEquals("application/json", response.getContentType());
        assertEquals("no-store", response.getHeader("Cache-Control"));
        JsonNode menu = mapper.readTree(response.getContentAsByteArray());
        assertEquals("admin/adminHrDeptUser", menu.required("view").asString());
        assertEquals(saved, menu.required("savedPage"));
    }

    /** 같은 주소의 두 회사와 두 편집자를 사용해 초안과 충돌이 일반 관리자의 게시 응답에 섞이지 않는지 확인한다. */
    @Test
    void readsOnlyAuthorizedPublication() throws Exception {
        HttpModelService http = mock(HttpModelService.class);
        CmAccessChecker access = mock(CmAccessChecker.class);
        A2uiPageService service = open();
        A2uiPageCatalog catalog = new A2uiPageStore().a2uiPageCatalog(mapper);
        A2uiPageController controller = new A2uiPageController(service, catalog, http, null, access, access, mapper);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(controller).build();
        String url = "/adm/api/a2ui/pages/team/published";
        MockHttpServletRequestBuilder reader = get(url).with(request -> {
            request.addUserRole("ADMIN");
            return request;
        });
        CmUserInfo user = mock(CmUserInfo.class);
        when(http.getLoginInfo(any())).thenAnswer(invocation -> {
            MockHttpServletRequest request = invocation.getArgument(0);
            CmUserInfo editor = (CmUserInfo) request.getSession().getAttribute("editor");
            return editor == null ? user : editor;
        });
        when(user.getOid()).thenReturn("reader");
        when(user.getCompOid()).thenReturn("a");
        when(access.check("reader", "/adm/hr-dept-user")).thenReturn(true);
        ObjectNode first = (ObjectNode) fixture("hr-dept-user");
        first.put("title", "first");
        JsonNode next = first.deepCopy().put("title", "next");
        service.draft(new A2uiPageCommand("a", "team", "hr-dept-user", 0, first));
        mvc.perform(reader).andExpect(status().isNotFound());
        service.save(new A2uiPageCommand("a", "team", "hr-dept-user", 1, first));
        for (String id : List.of("editor1", "editor2")) {
            when(access.check(id, "/adm/am-menu")).thenReturn(true);
            when(access.check(id, "/adm/hr-dept-user")).thenReturn(true);
            boolean draft = id.equals("editor1");
            byte[] body = mapper.writeValueAsBytes(
                    java.util.Map.of("source", "hr-dept-user", "revision", 2, "spec", draft ? next : first));
            mvc.perform(post("/adm/api/a2ui/pages/team")
                            .sessionAttr(
                                    "editor",
                                    CmUserInfo.builder().oid(id).compOid("a").build())
                            .param("draft", Boolean.toString(draft))
                            .contentType("application/json")
                            .content(body)
                            .with(request -> {
                                request.addUserRole("ADMIN");
                                return request;
                            }))
                    .andExpect(draft ? status().isOk() : status().isConflict());
        }
        assertEquals(next, open().read("a", "team").spec());
        mvc.perform(reader)
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$.revision").value(2))
                .andExpect(jsonPath("$.source").value("hr-dept-user"))
                .andExpect(jsonPath("$.spec.title").value("first"));
        mvc.perform(get(url)).andExpect(status().isForbidden());
        service.unpublish("a", "team", 3);
        mvc.perform(reader).andExpect(status().isNotFound());
        service.restore("a", "team", 2, 4);
        mvc.perform(reader).andExpect(jsonPath("$.revision").value(5));
        service.save(new A2uiPageCommand("b", "team", "hr-dept-user", 0, next));
        when(user.getCompOid()).thenReturn("b");
        mvc.perform(reader).andExpect(jsonPath("$.spec.title").value("next"));
        JsonNode independent = fixture("independent");
        service.save(new A2uiPageCommand("c", "team", "hr-dept-user", 0, independent));
        when(user.getCompOid()).thenReturn("c");
        mvc.perform(reader).andExpect(status().isForbidden());
        when(user.getCompOid()).thenReturn("a");
        when(access.check("reader", "/adm/hr-dept-user")).thenReturn(false);
        mvc.perform(reader).andExpect(status().isForbidden());
    }

    /** 매번 독립적인 저장소를 같은 폴더로 연다. */
    private A2uiPageService open() {
        return new DefaultA2uiPageService(new FileA2uiPageRepository(mapper, directory), (source, spec) -> {});
    }

    /** 새 저장소가 첫 번째 저장소의 페이지를 그대로 열고, 회사가 다르면 같은 경로가 보이지 않아야 한다. */
    @Test
    void reopensPublishedRouteAndSeparatesCompanies() throws IOException {
        JsonNode spec = mapper.readTree("{\"title\":\"부서 사용자\"}");
        A2uiPageService first = open();
        assertEquals(
                1,
                first.save(new A2uiPageCommand("company", "dept-team", "hr-dept-user", 0, spec))
                        .revision());
        A2uiPageService reopened = open();
        assertEquals(spec, reopened.read("company", "dept-team").spec());
        assertEquals(1, reopened.list("company").size());
        assertTrue(reopened.list("another").isEmpty());
        assertEquals(
                Reason.NOT_FOUND,
                assertThrows(A2uiPageException.class, () -> reopened.read("another", "dept-team"))
                        .reason());
        assertEquals(
                2,
                reopened.save(new A2uiPageCommand("company", "dept-team", "hr-dept-user", 1, spec))
                        .revision());
        for (int revision : new int[] {0, 1}) {
            assertEquals(
                    revision == 0 ? Reason.SLUG_EXISTS : Reason.REVISION_CONFLICT,
                    assertThrows(
                                    A2uiPageException.class,
                                    () -> first.save(new A2uiPageCommand(
                                            "company", "dept-team", "hr-dept-user", revision, spec)))
                            .reason());
        }
        assertEquals(
                Reason.SOURCE_CHANGED,
                assertThrows(
                                A2uiPageException.class,
                                () -> first.save(new A2uiPageCommand("company", "dept-team", "am-menu", 2, spec)))
                        .reason());
        assertEquals(2, first.read("company", "dept-team").revision());
    }

    /** 경로 구분자나 파일명 확장자를 포함한 값은 등록되지 않아야 한다. */
    @Test
    void rejectsInvalidSlugs() {
        for (String slug : new String[] {"", "../escape", "a/b", "a.b", "Test", "-a", "end-", "a".repeat(65)}) {
            assertThrows(A2uiPageException.class, () -> open().read("tenant", slug));
        }
    }

    /** 잘못된 기존 파일 하나가 다른 경로의 관리를 중단하지 않아야 한다. */
    @Test
    void isolatesDamagedFiles() throws IOException {
        A2uiPageService service = open();
        service.save(new A2uiPageCommand("a", "good", "hr-user", 0, mapper.readTree("{\"title\":\"사용자\"}")));
        java.nio.file.Files.writeString(directory.resolve("61/page-bad.json"), "{");
        assertEquals("good", service.list("a").getFirst().slug());
    }

    /** 전체 카탈로그 예시는 그대로 허용하고, 잘못된 옵션·바인딩·가짜 업무 작업은 서버에서 거절한다. */
    @Test
    void checksRegisteredTemplatesAndDisplayOptions() throws IOException {
        A2uiPageCatalog catalog = new A2uiPageStore().a2uiPageCatalog(mapper);
        JsonNode pages = mapper.readTree(CATALOG.toFile()).get("pages");
        assertEquals(57, pages.size());
        for (String route : pages.propertyNames()) {
            catalog.validate(route, pages.get(route));
        }
        ObjectNode spec = (ObjectNode) fixture("hr-dept-user");
        catalog.validate("hr-dept-user", spec);
        assertEquals(
                Reason.INVALID,
                assertThrows(A2uiPageException.class, () -> catalog.validate("unknown", spec))
                        .reason());
        ObjectNode grid = (ObjectNode) spec.get("widgets").get(1);
        grid.put("pageSize", 9999);
        assertThrows(A2uiPageException.class, () -> catalog.validate("hr-dept-user", spec));
        grid.put("pageSize", 20);
        grid.put("controller", "Other");
        assertThrows(A2uiPageException.class, () -> catalog.validate("hr-dept-user", spec));
        grid.remove("controller");
        spec.put("operation", "removeHrUser");
        assertThrows(A2uiPageException.class, () -> catalog.validate("hr-dept-user", spec));
        spec.remove("operation");
        grid.remove("binding");
        assertThrows(A2uiPageException.class, () -> catalog.validate("hr-dept-user", spec));
    }

    /** 펼치기 작업이 없는 예제 트리는 일반 트리 도구 모음을 사용할 수 없다. */
    @Test
    void rejectsUnsupportedToolbar() {
        ObjectNode tree =
                (ObjectNode) mapper.readTree(CATALOG.toFile()).path("pages").path("tree");
        ((ObjectNode) tree.get("layout")).put("layout", "A2TreeLayout");
        assertThrows(
                A2uiPageException.class,
                () -> new A2uiPageStore().a2uiPageCatalog(mapper).validate("tree", tree));
    }

    /** 복원은 과거 파일을 수정하지 않고 새 버전을 발행하며 동시 저장과 회사 경계를 지킨다. */
    @Test
    void restoresWithoutOverwritingHistory() throws IOException {
        A2uiPageService service = open();
        JsonNode one = mapper.readTree("{\"title\":\"이전\"}");
        JsonNode two = mapper.readTree("{\"title\":\"변경\"}");
        service.save(new A2uiPageCommand("a", "team", "hr-user", 0, one));
        service.save(new A2uiPageCommand("a", "team", "hr-user", 1, two));
        assertThrows(A2uiPageException.class, () -> service.version("b", "team", 1));
        assertThrows(A2uiPageException.class, () -> service.restore("a", "team", 1, 1));
        assertEquals(3, open().restore("a", "team", 1, 2).revision());
        assertEquals(java.util.List.of(3L, 2L, 1L), service.history("a", "team"));
        assertEquals(one, service.read("a", "team").spec());
        assertEquals(two, service.version("a", "team", 2).spec());
        assertEquals(one, service.version("a", "team", 1).spec());
        assertThrows(A2uiPageException.class, () -> service.version("a", "team", 4));
    }

    /** 두 회사의 관리자에게 서로 다른 메뉴 권한을 주면 각자 실행 가능한 규격만 받는다. */
    @Test
    void scopesRuntimePerRequest() throws IOException {
        A2uiPageCatalog catalog = new A2uiPageStore().a2uiPageCatalog(mapper);
        HttpModelService http = mock(HttpModelService.class);
        CmAccessChecker access = mock(CmAccessChecker.class);
        A2uiPageController controller = new A2uiPageController(null, catalog, http, null, access, access, mapper);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addUserRole("ADMIN");
        CmUserInfo user = mock(CmUserInfo.class);
        when(http.getLoginInfo(request)).thenReturn(user);
        when(user.getCompOid()).thenReturn("company-a");
        when(user.getOid()).thenReturn("alice");
        when(access.check("alice", "/adm/share-code")).thenReturn(true);
        when(access.check("alice", "GQL:ShareCodeQuery.listWithPage")).thenReturn(true);
        JsonNode first = controller.catalog(request).getBody();
        assertTrue(first.path("dataSources").has("codes"));
        assertEquals("1.0", first.at("/runtime/widgets/A2GridUI/version").asString(""));
        assertFalse(first.toString().contains("A2TreeUI"));
        when(user.getCompOid()).thenReturn("company-b");
        when(user.getOid()).thenReturn("bob");
        JsonNode second = controller.catalog(request).getBody();
        assertTrue(second.path("dataSources").isEmpty());
        assertTrue(second.at("/runtime/widgets").isEmpty());
        assertTrue(second.path("patterns").isEmpty());
        assertTrue(first.path("dataSources").has("codes"));
    }

    /** 패키지에서 Grid를 제외하거나 버전을 올리면 조회 후보와 게시 양쪽에서 동일한 ID를 거부한다. */
    @Test
    void rejectsUnavailableRuntime() throws IOException {
        JsonNode definition = mapper.readTree(CATALOG.toFile());
        ObjectNode widgets = (ObjectNode) definition.at("/runtime/widgets");
        JsonNode spec = fixture("independent");
        for (String cause : List.of("version", "disabled", "removed")) {
            ObjectNode grid = (ObjectNode) widgets.get("A2GridUI");
            grid.put("version", "1.0");
            switch (cause) {
                case "version" -> grid.put("version", "2.0");
                case "disabled" -> grid.put("enabled", false);
                default -> widgets.remove("A2GridUI");
            }
            A2uiPageCatalog catalog = new DefaultA2uiPageCatalog(
                    mapper, new java.io.ByteArrayInputStream(mapper.writeValueAsBytes(definition)));
            assertFalse(catalog.available(path -> true, path -> true).toString().contains("A2GridUI"));
            assertEquals(
                    "$.runtime.widgets.A2GridUI",
                    assertThrows(A2uiPageException.class, () -> catalog.validate("hr-dept-user", spec))
                            .path());
        }
    }

    /** 메뉴와 GraphQL 권한을 모두 만족한 조회 정의만 노출한다. */
    @Test
    void filtersCatalogPerUser() throws IOException {
        A2uiPageCatalog catalog = new A2uiPageStore().a2uiPageCatalog(mapper);
        JsonNode allowed = catalog.available("/adm/share-code"::equals, "GQL:ShareCodeQuery.listWithPage"::equals);
        assertEquals(java.util.Set.of("codes"), allowed.get("dataSources").propertyNames());
        assertEquals(java.util.Set.of("ShareCode"), allowed.get("entities").propertyNames());
        JsonNode widget = allowed.at("/pageSchema/properties/widgets/items");
        JsonNode filters = widget.at("/properties/binding/properties/filter/properties");
        assertTrue(filters.has("codeName"));
        assertTrue(!filters.has("roleName") && !filters.has("userId"));
        assertTrue(!widget.has("x-now-legacy-binding")
                && !widget.path("properties").has("bindDepartment"));
        assertTrue(allowed.get("relations").isEmpty());
        assertTrue(!allowed.get("patterns").toString().contains("TreeGrid"));
        JsonNode all = catalog.available(path -> true, path -> true);
        assertTrue(all.at("/pageSchema/properties/widgets/items").has("x-now-legacy-binding"));
        assertTrue(all.path("relations").size() >= 2);
        JsonNode department = catalog.available("/adm/hr-dept-user"::equals, path -> true);
        assertEquals(2, department.path("relations").size());
        assertTrue(department.path("patterns").toString().contains("TreeGrid"));
        assertTrue(!department.path("patterns").toString().contains("TreeListGrid"));
        assertTrue(!department.toString().contains("userId"));
        assertTrue(!allowed.path("permissions").path("canPublish").asBoolean());
        assertTrue(catalog.available(path -> true, path -> false)
                .path("dataSources")
                .isEmpty());
    }

    /** 독립 화면은 모든 위젯의 원본 인가와 필드 제한을 따르고 첫 위젯의 경로로만 게시한다. */
    @Test
    void validatesIndependentPage() throws IOException {
        A2uiPageCatalog catalog = new A2uiPageStore().a2uiPageCatalog(mapper);
        JsonNode spec = fixture("independent");
        catalog.validate("hr-dept-user", spec);
        assertThrows(A2uiPageException.class, () -> catalog.validate("share-code", spec));
        assertTrue(!catalog.permits("hr-dept-user", spec, path -> true, path -> !path.contains("HrGroupUser")));
        ObjectNode item = (ObjectNode) spec.path("widgets").get(1);
        item.put("bindDepartment", "unknown");
        assertThrows(A2uiPageException.class, () -> catalog.validate("hr-dept-user", spec));
        item.put("bindDepartment", "departments");
        item.putArray("flow").add("load").add("validate");
        assertThrows(A2uiPageException.class, () -> catalog.validate("hr-dept-user", spec));
        item.remove("flow");
        item.put("id", "departments");
        assertThrows(A2uiPageException.class, () -> catalog.validate("hr-dept-user", spec));
        item.put("id", "members");
        item.putArray("columns").add("missing");
        assertThrows(A2uiPageException.class, () -> catalog.validate("hr-dept-user", spec));
    }

    /** 조회 후 조립한 직무명은 표시할 수 있지만 검색 조건으로 저장할 수 없다. */
    @Test
    void rejectsDisplayOnlyFilters() throws IOException {
        A2uiPageCatalog catalog = new A2uiPageStore().a2uiPageCatalog(mapper);
        JsonNode spec = fixture("independent");
        ObjectNode item = (ObjectNode) spec.get("widgets").get(1);
        ObjectNode filter = item.putObject("filter")
                .put("field", "jobName")
                .put("required", false)
                .put("minLength", 1)
                .put("maxLength", 20);
        assertThrows(A2uiPageException.class, () -> catalog.validate("hr-dept-user", spec));
        filter.put("field", "userName");
        catalog.validate("hr-dept-user", spec);
    }

    /** 연결은 앞서 선언한 원본에서 조회한 필드만 사용하며 자기 자신은 연결할 수 없다. */
    @Test
    void validatesBindingReferences() throws IOException {
        A2uiPageCatalog catalog = new A2uiPageStore().a2uiPageCatalog(mapper);
        JsonNode spec = fixture("independent");
        ObjectNode item = (ObjectNode) spec.get("widgets").get(1);
        item.remove("bindDepartment");
        ObjectNode binding = item.putObject("binding")
                .put("source", "departments")
                .put("event", "selectionChanged")
                .put("clearOnEmpty", true);
        binding.putObject("filter").put("groupOid", "oid");
        catalog.validate("hr-dept-user", spec);
        binding.put("source", "members");
        assertThrows(A2uiPageException.class, () -> catalog.validate("hr-dept-user", spec));
    }

    /** 폼, 트리, 그리드, 상세와 모달을 검증하고 연결 없는 상세 조회는 차단한다. */
    @Test
    void checksCompoundPage() throws IOException {
        JsonNode spec = fixture("workspace");
        A2uiPageCatalog catalog = new A2uiPageStore().a2uiPageCatalog(mapper);
        catalog.validate("hr-dept-user", spec);
        ((ObjectNode) spec.get("widgets").get(4)).remove("binding");
        assertThrows(A2uiPageException.class, () -> catalog.validate("hr-dept-user", spec));
    }

    /** 임시 저장은 발행본을 보존하고 복제·중단·재게시가 버전 충돌과 회사 경계를 지킨다. */
    @Test
    void separatesDraftAndLiveVersions() throws IOException {
        A2uiPageService service = open();
        JsonNode first = mapper.readTree("{\"title\":\"원본\"}");
        JsonNode second = mapper.readTree("{\"title\":\"초안\"}");
        service.draft(new A2uiPageCommand("company", "team", "hr-user", 0, first));
        assertTrue(open().read("company", "team").published() == null);
        service.save(new A2uiPageCommand("company", "team", "hr-user", 1, first));
        service.draft(new A2uiPageCommand("company", "team", "hr-user", 2, second));
        assertEquals(first, open().read("company", "team").published().spec());
        assertEquals(2, open().read("company", "team").published().revision());
        assertEquals(second, open().read("company", "team").spec());
        assertThrows(A2uiPageException.class, () -> service.unpublish("company", "team", 2));
        assertEquals(4, service.unpublish("company", "team", 3).revision());
        assertTrue(open().read("company", "team").published() == null);
        assertEquals(second, service.copy("company", "team", "copy", 4).spec());
        assertTrue(open().read("company", "copy").published() == null);
        assertThrows(A2uiPageException.class, () -> service.copy("company", "team", "copy", 4));
        assertEquals(
                5,
                service.save(new A2uiPageCommand("company", "team", "hr-user", 4, second))
                        .revision());
        assertEquals(second, open().read("company", "team").published().spec());
        assertTrue(service.list("other").isEmpty());
        service.draft(new A2uiPageCommand("company", "team", "hr-user", 5, first));
        A2uiPageService.Page latest = service.draft(new A2uiPageCommand("company", "team", "hr-user", 6, first));
        assertEquals(7, latest.forEditor().revision());
        assertTrue(latest.forEditor().live() == null);
        assertEquals(5, open().read("company", "team").published().revision());
        assertTrue(!latest.canManage(first::equals));
        assertTrue(!latest.canManage(second::equals));
        A2uiPageService.Page legacy = mapper.readValue(
                "{\"slug\":\"old\",\"source\":\"hr-user\",\"revision\":3,\"spec\":{\"title\":\"기존\"}}",
                A2uiPageService.Page.class);
        assertEquals(3, legacy.published().revision());
    }

    /** 구형 초안 파일에는 게시 번호가 없다. 연속 임시 저장 전의 게시 번호를 이력에서 복구해야 한다. */
    @Test
    void recoversLegacyPublicationRevision() throws IOException {
        A2uiPageService service = open();
        JsonNode published = mapper.readTree("{\"title\":\"published\"}");
        JsonNode draft = mapper.readTree("{\"title\":\"draft\"}");
        service.save(new A2uiPageCommand("a", "team", "hr-user", 0, published));
        service.draft(new A2uiPageCommand("a", "team", "hr-user", 1, draft));
        service.draft(new A2uiPageCommand("a", "team", "hr-user", 2, draft));
        Path path = directory.resolve("61/page-team.json");
        ObjectNode old = (ObjectNode) mapper.readTree(path.toFile());
        old.remove("liveRevision");
        mapper.writeValue(path.toFile(), old);
        A2uiPageService.Page restored = open().read("a", "team");
        assertEquals(3, restored.revision());
        assertEquals(1, restored.published().revision());
        assertEquals(published, restored.published().spec());
        assertEquals(draft, restored.spec());
    }

    /** 파일 누락을 업무 오류로 변환해도 진단에 필요한 원인을 보존한다. */
    @Test
    void checksReliabilityReadCause() {
        A2uiPageException error = assertThrows(A2uiPageException.class, () -> open().read("a", "missing"));
        assertEquals(Reason.NOT_FOUND, error.reason());
        assertTrue(error.getCause() instanceof java.nio.file.NoSuchFileException);
    }

    /** 구형 게시 번호를 확인할 수 없어도 정상 초안은 열고 손상된 이력 자체의 복원은 막는다. */
    @Test
    void checksReliabilityLegacyHistory() throws IOException {
        A2uiPageService service = open();
        JsonNode live = mapper.readTree("{\"title\":\"live\"}");
        JsonNode draft = mapper.readTree("{\"title\":\"draft\"}");
        service.save(new A2uiPageCommand("a", "team", "hr-user", 0, live));
        service.draft(new A2uiPageCommand("a", "team", "hr-user", 1, draft));
        Path path = directory.resolve("61/page-team.json");
        ObjectNode old = (ObjectNode) mapper.readTree(path.toFile());
        old.remove("liveRevision");
        mapper.writeValue(path.toFile(), old);
        java.nio.file.Files.writeString(directory.resolve("61/history/page-team/1.json"), "{");
        assertEquals(1, service.list("a").size());
        A2uiPageService.Page current = service.read("a", "team");
        assertEquals(2, current.published().revision());
        assertEquals(live, current.published().spec());
        assertEquals(draft, current.spec());
        assertThrows(tools.jackson.core.JacksonException.class, () -> service.restore("a", "team", 1, 2));
        assertEquals(
                3,
                service.draft(new A2uiPageCommand("a", "team", "hr-user", 2, draft))
                        .revision());
    }

    /** 서버 검증 실패가 발생한 구조 경로만 응답 헤더에 기록하고 입력값은 노출하지 않는다. */
    @Test
    void checksReliabilityValidationPath() throws IOException {
        A2uiPageCatalog catalog = new A2uiPageStore().a2uiPageCatalog(mapper);
        A2uiPageController controller = new A2uiPageController(null, catalog, null, null, null, null, mapper);
        JsonNode spec = fixture("independent");
        ObjectNode second = (ObjectNode) spec.at("/widgets/1");
        second.put("pageSize", 0);
        A2uiPageException invalid =
                assertThrows(A2uiPageException.class, () -> catalog.validateGenerated("hr-dept-user", spec));
        assertEquals(
                "$.widgets[1].pageSize",
                controller.rejectPage(invalid).getHeaders().getFirst("X-A2UI-Path"));
        second.put("pageSize", 20);
        second.put("untrusted\r\nvalue", "private");
        A2uiPageException unknown =
                assertThrows(A2uiPageException.class, () -> catalog.validateGenerated("hr-dept-user", spec));
        assertEquals("$.widgets[1]", controller.rejectPage(unknown).getHeaders().getFirst("X-A2UI-Path"));
    }

    /** 카탈로그의 기본 페이지 크기를 변경해도 생략값과 명시값은 같은 조회다. */
    @Test
    void checksReliabilityQueryDefaults() throws IOException {
        JsonNode data = mapper.readTree(CATALOG.toFile());
        ObjectNode widget = (ObjectNode) data.at("/pageSchema/properties/widgets/items");
        assertTrue(widget.has("x-now-query"));
        ((ObjectNode) widget.at("/x-now-query/defaults")).put("pageSize", 17);
        A2uiPageCatalog catalog =
                new DefaultA2uiPageCatalog(mapper, new java.io.ByteArrayInputStream(mapper.writeValueAsBytes(data)));
        ObjectNode spec = (ObjectNode) fixture("independent");
        ObjectNode first = (ObjectNode) spec.at("/widgets/0");
        first.remove("pageSize");
        ObjectNode copy = first.deepCopy();
        copy.put("id", "another").put("pageSize", 17);
        copy.remove("highlight");
        spec.putArray("widgets").add(first).add(copy);
        A2uiPageException duplicate =
                assertThrows(A2uiPageException.class, () -> catalog.validateGenerated("hr-dept-user", spec));
        A2uiPageController controller = new A2uiPageController(null, catalog, null, null, null, null, mapper);
        assertEquals(
                "$.widgets[1]", controller.rejectPage(duplicate).getHeaders().getFirst("X-A2UI-Path"));
        copy.put("pageSize", 20);
        catalog.validateGenerated("hr-dept-user", spec);
    }

    /** 상세 부모를 트리로 한정한 카탈로그에서 그리드를 부모로 둔 기존 예제를 거절해야 한다. */
    @Test
    void appliesCatalogParentRestrictions() throws IOException {
        JsonNode catalog = mapper.readTree(CATALOG.toFile());
        ObjectNode rule = (ObjectNode) catalog.at("/pageSchema/properties/widgets/items/x-now-rules/A2ViewUI");
        rule.putArray("parents").add("A2TreeUI");
        JsonNode spec = fixture("workspace");
        try (java.io.InputStream input = new java.io.ByteArrayInputStream(mapper.writeValueAsBytes(catalog))) {
            A2uiPageCatalog restricted = new DefaultA2uiPageCatalog(mapper, input);
            assertThrows(A2uiPageException.class, () -> restricted.validate("hr-dept-user", spec));
        }
    }

    /** 확인한 편집본이 1번인데 요청 버전이 2번이면 이후 저장소가 바뀌어도 변경 경로에 진입하지 않는다. */
    @Test
    void rejectsChangesToUncheckedRevision() throws IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addUserRole("ADMIN");
        HttpModelService http = mock(HttpModelService.class);
        CmUserInfo user = mock(CmUserInfo.class);
        when(http.getLoginInfo(request)).thenReturn(user);
        when(user.getCompOid()).thenReturn("company");
        when(user.getOid()).thenReturn("admin");
        CmAccessChecker access = mock(CmAccessChecker.class);
        when(access.check("admin", "/adm/am-menu")).thenReturn(true);
        when(access.check("admin", "/adm/hr-user")).thenReturn(true);
        A2uiPageService service = mock(A2uiPageService.class);
        JsonNode spec = mapper.readTree("{\"title\":\"original\"}");
        when(service.read("company", "team"))
                .thenReturn(new A2uiPageService.Page(
                        "team", "hr-user", 1, spec, A2uiPageService.Status.PUBLISHED, null, null));
        A2uiPageController controller = new A2uiPageController(
                service, new A2uiPageStore().a2uiPageCatalog(mapper), http, null, access, access, mapper);
        assertEquals(
                Reason.REVISION_CONFLICT,
                assertThrows(A2uiPageException.class, () -> controller.copy("team", "other", 2, request))
                        .reason());
        assertEquals(
                Reason.REVISION_CONFLICT,
                assertThrows(A2uiPageException.class, () -> controller.unpublish("team", 2, request))
                        .reason());
        assertEquals(
                Reason.REVISION_CONFLICT,
                assertThrows(A2uiPageException.class, () -> controller.restore("team", 1, 2, request))
                        .reason());
        request.setContent(
                mapper.writeValueAsBytes(java.util.Map.of("source", "hr-user", "revision", 2, "spec", spec)));
        assertEquals(
                Reason.REVISION_CONFLICT,
                assertThrows(A2uiPageException.class, () -> controller.save("team", true, request))
                        .reason());
    }

    /** 정상 편집본과 손상된 공개 사본을 함께 둬도 같은 회사의 정상 페이지 목록은 유지한다. */
    @Test
    void isolatesBrokenLiveCopies() throws IOException {
        A2uiPageService service = open();
        JsonNode spec = mapper.readTree("{\"title\":\"original\"}");
        service.save(new A2uiPageCommand("a", "good", "hr-user", 0, spec));
        Path path = directory.resolve("61/page-bad.json");
        ObjectNode page = mapper.createObjectNode()
                .put("slug", "bad")
                .put("source", "hr-user")
                .put("revision", 3)
                .put("status", "DRAFT");
        page.set("spec", spec);
        page.putObject("live");
        mapper.writeValue(path.toFile(), page);
        assertEquals(1, service.list("a").size());
        assertThrows(IOException.class, () -> service.read("a", "bad"));
        page.set("live", spec);
        for (int invalid : new int[] {0, -1, 3, 4}) {
            page.put("liveRevision", invalid);
            mapper.writeValue(path.toFile(), page);
            assertEquals(1, service.list("a").size());
        }
        page.put("liveRevision", 2);
        mapper.writeValue(path.toFile(), page);
        assertEquals(2, service.list("a").size());
    }

    /** 검색 폼에 필수 열을 추가하면 연결을 생략할 수 없고 하위 검색 조건에 매핑해야 한다. */
    @Test
    void requiresEveryFormInputToBeBound() throws IOException {
        A2uiPageCatalog catalog = new A2uiPageStore().a2uiPageCatalog(mapper);
        JsonNode spec = fixture("workspace");
        ((tools.jackson.databind.node.ArrayNode) spec.at("/widgets/0/columns")).add("groupId");
        assertThrows(A2uiPageException.class, () -> catalog.validate("hr-dept-user", spec));
        ((ObjectNode) spec.at("/widgets/1/binding/filter")).put("groupId", "groupId");
        catalog.validate("hr-dept-user", spec);
    }

    /** 관계의 출발점이 계층형인 두 권한 조합에서도 일반 목록 연결과 트리 연결을 모두 제공한다. */
    @Test
    void alignsHierarchicalGridPatterns() throws IOException {
        A2uiPageCatalog catalog = new A2uiPageStore().a2uiPageCatalog(mapper);
        for (String path : List.of("/adm/cms-board", "/adm/am-role")) {
            JsonNode allowed = catalog.available(
                    menu -> menu.equals(path)
                            || (path.equals("/adm/cms-board") && menu.equals("/adm/cms-content-board")),
                    access -> true);
            assertEquals(2, allowed.get("dataSources").size());
            List<String> patterns = allowed.path("patterns")
                    .valueStream()
                    .map(p -> p.get("id").asString())
                    .toList();
            assertTrue(patterns.containsAll(List.of("GridGrid", "GridGridDetail", "SearchGridGrid", "TreeGrid")));
            assertFalse(patterns.contains("GridGridGrid"));
        }
    }

    /** 공백성 제어 문자만 있는 제목은 게시와 임시 저장 전에 거절하고 정상 게시본은 재개방 후에도 유지한다. */
    @Test
    void alignsStoredPageTitles() throws IOException {
        A2uiPageCatalog catalog = new A2uiPageStore().a2uiPageCatalog(mapper);
        A2uiPageService service = new DefaultA2uiPageService(new FileA2uiPageRepository(mapper, directory), catalog);
        ObjectNode spec = (ObjectNode) fixture("independent");
        service.save(new A2uiPageCommand("company", "title", "hr-dept-user", 0, spec));
        for (String blank : List.of("\u001c", "\u001f \u00a0", "\u0085", "\ufeff")) {
            ObjectNode invalid = spec.deepCopy();
            invalid.put("title", blank);
            A2uiPageCommand change = new A2uiPageCommand("company", "title", "hr-dept-user", 1, invalid);
            assertThrows(A2uiPageException.class, () -> service.save(change));
            assertThrows(A2uiPageException.class, () -> service.draft(change));
        }
        assertEquals(spec, open().read("company", "title").spec());
        assertEquals(1, open().list("company").size());
    }

    /** 독립 화면 제목은 보조 평면 문자도 한 글자로 계산하여 120자까지 허용하고 초과 시 거부한다. */
    @Test
    void unicodeTitleLengthFollowsPageSchema() throws IOException {
        A2uiPageCatalog catalog = new A2uiPageStore().a2uiPageCatalog(mapper);
        ObjectNode spec = (ObjectNode) fixture("independent");
        spec.put("title", "😀".repeat(120));
        catalog.validate("hr-dept-user", spec);
        spec.put("title", spec.get("title").asString() + "a");
        assertThrows(A2uiPageException.class, () -> catalog.validate("hr-dept-user", spec));
    }

    /** 자동 생성은 등록 관계와 정확히 일치해야 하며 기존 수동 문서의 사용자 정의 연결은 유지한다. */
    @Test
    void checksGeneratedRelationsSeparately() throws IOException {
        A2uiPageCatalog catalog = new A2uiPageStore().a2uiPageCatalog(mapper);
        JsonNode spec = fixture("workspace");
        catalog.validateGenerated("hr-dept-user", spec);
        JsonNode wrongForm = spec.deepCopy();
        ObjectNode mapping = (ObjectNode) wrongForm.at("/widgets/1/binding/filter");
        mapping.removeAll();
        mapping.put("oid", spec.at("/widgets/0/columns/0").asString());
        catalog.validate("hr-dept-user", wrongForm);
        assertThrows(A2uiPageException.class, () -> catalog.validateGenerated("hr-dept-user", wrongForm));
        ObjectNode filter = (ObjectNode) spec.at("/widgets/2/binding/filter");
        filter.remove("groupOid");
        filter.put("userOid", "oid");
        catalog.validate("hr-dept-user", spec);
        assertThrows(A2uiPageException.class, () -> catalog.validateGenerated("hr-dept-user", spec));
    }

    /** 부서 ID와 소속의 관계가 등록돼 있어도 생성 폼은 동일 원본만 검색하며 기존 수동 문서는 허용한다. */
    @Test
    void rejectsGeneratedCrossSourceForm() throws IOException {
        A2uiPageCatalog catalog = new A2uiPageStore().a2uiPageCatalog(mapper);
        JsonNode spec = mapper.readTree("""
                {"format":"nowone.page/2","title":"검색","layout":"Column","widgets":[
                  {"id":"form","component":"A2FormUI","dataSource":"departments","columns":["oid"]},
                  {"id":"grid","component":"A2GridUI","dataSource":"members","columns":["userName"],
                   "binding":{"source":"form","event":"selectionChanged","clearOnEmpty":true,"filter":{"groupOid":"oid"}}}
                ]}
                """);
        catalog.validate("hr-dept-user", spec);
        assertThrows(A2uiPageException.class, () -> catalog.validateGenerated("hr-dept-user", spec));
    }

    /** 기본 검색 옵션을 명시한 복사본도 같은 조회이므로 생성 시 거부하고 원본 문서는 수정하지 않는다. */
    @Test
    void rejectsGeneratedDuplicateFilterDefaults() throws IOException {
        A2uiPageCatalog catalog = new A2uiPageStore().a2uiPageCatalog(mapper);
        ObjectNode spec = (ObjectNode) fixture("independent");
        spec.put("format", "nowone.page/2");
        JsonNode first = spec.at("/widgets/0");
        ObjectNode copy = (ObjectNode) first.deepCopy();
        copy.put("id", "second");
        copy.remove("pageSize");
        ObjectNode filter = (ObjectNode) copy.get("filter");
        filter.put("inputOnly", false);
        spec.putArray("widgets").add(first).add(copy);
        catalog.validate("hr-dept-user", spec);
        assertThrows(A2uiPageException.class, () -> catalog.validateGenerated("hr-dept-user", spec));
        assertTrue(filter.has("inputOnly"));
        filter.put("minLength", 3);
        catalog.validateGenerated("hr-dept-user", spec);
    }

    /** 이전 부서 연결도 생성 검증에서만 중복 필터를 거절하며 원본은 보존한다. */
    @Test
    void alignsReviewLegacyBinding() throws IOException {
        A2uiPageCatalog catalog = new A2uiPageStore().a2uiPageCatalog(mapper);
        JsonNode spec = fixture("independent");
        catalog.validateGenerated("hr-dept-user", spec);
        ObjectNode members = (ObjectNode) spec.at("/widgets/1");
        members.withArray("columns").add("groupOid");
        members.putObject("filter")
                .put("field", "groupOid")
                .put("required", false)
                .put("minLength", 1)
                .put("maxLength", 10);
        catalog.validate("hr-dept-user", spec);
        assertThrows(A2uiPageException.class, () -> catalog.validateGenerated("hr-dept-user", spec));
        assertFalse(members.has("binding"));
        assertTrue(members.has("bindDepartment"));
    }

    /** 브라우저가 표시할 수 없는 공백 옵션은 서버에서도 저장하지 않는다. */
    @Test
    void alignsReviewLabel() throws IOException {
        A2uiPageCatalog catalog = new A2uiPageStore().a2uiPageCatalog(mapper);
        JsonNode spec = fixture("hr-dept-user");
        ObjectNode grid = (ObjectNode) spec.at("/widgets/1");
        for (String blank : List.of("\u00a0", "\ufeff", "\u001c", "\u0085")) {
            grid.put("label", blank);
            assertThrows(A2uiPageException.class, () -> catalog.validate("hr-dept-user", spec));
        }
        grid.put("label", " 사용자 ");
        catalog.validate("hr-dept-user", spec);
    }

    /** 파일 메타데이터 오류와 파일 접근 실패를 구별하고 정상 항목만 반환한다. */
    @Test
    void alignsReviewDamagedMetadata() throws IOException {
        A2uiPageService service = open();
        service.save(new A2uiPageCommand("a", "good", "hr-user", 0, mapper.readTree("{\"title\":\"사용자\"}")));
        java.nio.file.Files.copy(directory.resolve("61/page-good.json"), directory.resolve("61/page-other.json"));
        FileA2uiPageRepository repository = new FileA2uiPageRepository(mapper, directory);
        assertThrows(java.io.InvalidObjectException.class, () -> repository.read("a", "other"));
        assertEquals(
                List.of("good"),
                repository.list("a").stream().map(A2uiPageService.Page::slug).toList());
    }

    /** 등록된 모든 관계의 매핑은 통과하고 동일한 조회를 중복 배치한 생성 문서는 거절해야 한다. */
    @Test
    void verifiesAllGenerationEdges() throws IOException {
        A2uiPageCatalog catalog = new A2uiPageStore().a2uiPageCatalog(mapper);
        JsonNode allowed = catalog.available(path -> true, path -> true);
        for (JsonNode relation : allowed.get("relations")) {
            String from = relation.get("source").asString();
            String to = relation.get("target").asString();
            JsonNode entry = allowed.path("dataSources").get(from);
            ObjectNode spec = mapper.createObjectNode()
                    .put("title", "test")
                    .put("layout", "Row")
                    .put("format", "nowone.page/2");
            tools.jackson.databind.node.ArrayNode widgets = spec.putArray("widgets");
            ObjectNode first = widgets.addObject()
                    .put("id", "first")
                    .put("component", "A2GridUI")
                    .put("dataSource", from);
            first.putArray("columns")
                    .add(relation.get("binding")
                            .valueStream()
                            .findFirst()
                            .orElseThrow()
                            .asString());
            ObjectNode next = widgets.addObject()
                    .put("id", "next")
                    .put("component", "A2GridUI")
                    .put("dataSource", to);
            next.putArray("columns").add("oid");
            next.putObject("binding")
                    .put("source", "first")
                    .put("event", "selectionChanged")
                    .put("clearOnEmpty", true)
                    .set("filter", relation.get("binding"));
            String source = entry.get("source").asString();
            catalog.validateGenerated(source, spec);
            widgets.add(first.deepCopy().put("id", "again"));
            assertThrows(A2uiPageException.class, () -> catalog.validateGenerated(source, spec));
        }
    }

    /** 고정 조건이 있는 부서 원본에 중복 검색 조건을 넣으면 생성 검증에서 거부한다. */
    @Test
    void rejectsFixedSourceFilter() throws IOException {
        A2uiPageCatalog catalog = new A2uiPageStore().a2uiPageCatalog(mapper);
        JsonNode spec = fixture("independent");
        ObjectNode first = (ObjectNode) spec.at("/widgets/0");
        ((tools.jackson.databind.node.ArrayNode) first.get("columns")).add("groupType");
        ((ObjectNode) first.get("filter")).put("field", "groupType");
        catalog.validate("hr-dept-user", spec);
        assertThrows(A2uiPageException.class, () -> catalog.validateGenerated("hr-dept-user", spec));
    }

    /** 계층 원본 없이 사용자와 소속만 허용해도 일반 목록 간 연결 패턴을 제공해야 한다. */
    @Test
    void exposesNonTreePattern() throws IOException {
        A2uiPageCatalog catalog = new A2uiPageStore().a2uiPageCatalog(mapper);
        JsonNode permitted = catalog.available(
                path -> path.equals("/adm/hr-user") || path.equals("/adm/hr-dept-user"),
                path -> !path.contains("HrGroupQuery"));
        assertTrue(permitted
                .path("patterns")
                .valueStream()
                .anyMatch(p -> "GridGrid".equals(p.get("id").asString())));
        assertTrue(permitted
                .path("patterns")
                .valueStream()
                .noneMatch(p -> p.path("hierarchical").asBoolean(false)));
    }

    /** 같은 엔티티를 쓰는 새 원본에서 검색 열을 제한해도 원래 원본의 허용 범위는 유지한다. */
    @Test
    void separatesSourceSearchFields() throws IOException {
        ObjectNode definition = (ObjectNode) mapper.readTree(CATALOG.toFile());
        ObjectNode restricted =
                (ObjectNode) definition.at("/dataSources/departments").deepCopy();
        restricted.putArray("searchable").add("oid");
        ((ObjectNode) definition.get("dataSources")).set("restricted", restricted);
        A2uiPageCatalog catalog = new DefaultA2uiPageCatalog(
                mapper, new java.io.ByteArrayInputStream(mapper.writeValueAsBytes(definition)));
        JsonNode spec = fixture("independent");
        catalog.validate("hr-dept-user", spec);
        ((ObjectNode) spec.at("/widgets/0")).put("dataSource", "restricted");
        assertThrows(A2uiPageException.class, () -> catalog.validate("hr-dept-user", spec));
    }

    /** 소속에서 사용자로 연결할 때 등록된 사용자 키만 표시 열에서 생략할 수 있다. */
    @Test
    void acceptsOnlyRegisteredHiddenReference() throws IOException {
        A2uiPageCatalog catalog = new A2uiPageStore().a2uiPageCatalog(mapper);
        JsonNode spec = mapper.readTree("""
                {"format":"nowone.page/2","layout":"Column","title":"소속 조회","widgets":[
                  {"id":"master","component":"A2GridUI","dataSource":"members","columns":["userName"]},
                  {"id":"grid","component":"A2GridUI","dataSource":"users","columns":["userName"],
                   "binding":{"source":"master","event":"selectionChanged","filter":{"oid":"userOid"},"clearOnEmpty":true}}
                ]}
                """);
        catalog.validateGenerated("hr-dept-user", spec);
        ObjectNode filter = ((ObjectNode) spec.at("/widgets/1")).putObject("filter");
        filter.put("field", "userId").put("minLength", 1).put("maxLength", 50).put("required", false);
        assertThrows(A2uiPageException.class, () -> catalog.validateGenerated("hr-dept-user", spec));
        filter.put("inputOnly", true);
        catalog.validateGenerated("hr-dept-user", spec);
        ((ObjectNode) spec.at("/widgets/1/binding/filter")).put("oid", "groupOid");
        assertThrows(A2uiPageException.class, () -> catalog.validate("hr-dept-user", spec));
    }

    /** 같은 메뉴에서 부서 대신 소속 목록으로 바꾸면 게시와 초안 모두 거절하고 기존 이력을 보존한다. */
    @Test
    void preservesFirstDataSourceOnTheSameMenu() throws IOException {
        A2uiPageService service = open();
        JsonNode departments = mapper.readTree("""
                {"title":"부서","format":"nowone.page/1","widgets":[{"dataSource":"departments"}]}
                """);
        service.save(new A2uiPageCommand("company", "dept", "hr-dept-user", 0, departments));
        ObjectNode updated = ((ObjectNode) departments.deepCopy()).put("format", "nowone.page/2");
        service.draft(new A2uiPageCommand("company", "dept", "hr-dept-user", 1, updated));
        ObjectNode members = updated.deepCopy();
        ((ObjectNode) members.at("/widgets/0")).put("dataSource", "members");
        A2uiPageCommand change = new A2uiPageCommand("company", "dept", "hr-dept-user", 2, members);
        assertEquals(
                Reason.SOURCE_CHANGED,
                assertThrows(A2uiPageException.class, () -> service.save(change))
                        .reason());
        assertEquals(
                Reason.SOURCE_CHANGED,
                assertThrows(A2uiPageException.class, () -> service.draft(change))
                        .reason());
        assertEquals(2, service.read("company", "dept").revision());
        assertEquals(departments, service.read("company", "dept").published().spec());
    }
}
