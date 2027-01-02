package com.nowone.web.mvc.controller.a2ui;

import com.nowone.cm.a2ui.A2uiPageCatalog;
import com.nowone.cm.a2ui.A2uiPageCommand;
import com.nowone.cm.a2ui.A2uiPageException;
import com.nowone.cm.a2ui.A2uiPageService;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.web.mvc.cm.http.action.MenuHtmlAction;
import com.nowone.web.mvc.cm.http.service.HttpModelService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/** 관리자 A2UI 진입 문서와 메뉴 정보, 저장 화면 API를 제공한다. */
@Controller
public class A2uiPageController {
    private static final Pattern SAVED_MENU = Pattern.compile("/adm/a2ui/[a-z][a-z0-9-]{0,63}");
    private static final Pattern ADMIN_MENU = Pattern.compile("/adm(?:/[a-z][a-z0-9-]*)?");
    private final A2uiPageRequestReader requestReader;
    private final A2uiPageService a2uiPageService;
    private final A2uiPageCatalog a2uiPageCatalog;
    private final HttpModelService httpModelService;
    private final MenuHtmlAction menuHtmlAction;
    private final CmAccessChecker cmAccessChecker;
    private final CmAccessChecker gqlAmAccessChecker;
    private final ObjectMapper objectMapper;

    public A2uiPageController(
            A2uiPageService a2uiPageService,
            A2uiPageCatalog a2uiPageCatalog,
            @Qualifier("adminHttpModelService") HttpModelService httpModelService,
            @Qualifier("adminTemplateHtmlHttpAction") MenuHtmlAction menuHtmlAction,
            CmAccessChecker cmAccessChecker,
            @Qualifier("gqlAmAccessChecker") CmAccessChecker gqlAmAccessChecker,
            ObjectMapper objectMapper) {
        this.a2uiPageService = a2uiPageService;
        this.a2uiPageCatalog = a2uiPageCatalog;
        this.httpModelService = httpModelService;
        this.menuHtmlAction = menuHtmlAction;
        this.cmAccessChecker = cmAccessChecker;
        this.gqlAmAccessChecker = gqlAmAccessChecker;
        this.objectMapper = objectMapper;
        this.requestReader = new A2uiPageRequestReader(objectMapper);
    }

    public record Link(String slug, String title, long revision) {
        Link(A2uiPageService.Page page) {
            this(page.slug(), page.spec().get("title").asString(), page.revision());
        }
    }

    public record Managed(String slug, String title, long revision, String status, boolean published) {}

    private CmUserInfo admin(HttpServletRequest request) {
        CmUserInfo user = httpModelService.getLoginInfo(request);
        if (user == null || !request.isUserInRole("ADMIN")) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return user;
    }

    private void requireAccess(CmUserInfo user, String path) {
        if (!cmAccessChecker.check(user.getOid(), path)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }

    private boolean permits(CmUserInfo user, String source, JsonNode spec) {
        return a2uiPageCatalog.permits(
                source,
                spec,
                path -> cmAccessChecker.check(user.getOid(), path),
                path -> gqlAmAccessChecker.check(user.getOid(), path));
    }

    private A2uiPageService.Page authorized(CmUserInfo user, A2uiPageService.Page page) {
        if (!mayManage(user, page)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return page;
    }

    /** 현재 회사에서 본인의 화면 및 동작 권한만 확인한다. 조회 자체로 작업을 실행하지 않는다. */
    @PostMapping("/adm/api/a2ui/commands")
    public ResponseEntity<List<String>> commands(
            HttpServletRequest request, @RequestParam String path, @RequestParam List<String> access) {
        CmUserInfo actor = admin(request);
        com.nowone.cm.context.CmRequestContext scope = com.nowone.cm.context.CmScopedHelper.ctx();
        if (scope == null
                || !StringUtils.hasText(actor.getOid())
                || !StringUtils.hasText(actor.getCompOid())
                || !actor.getCompOid().equals(scope.getCompOid()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (!ADMIN_MENU.matcher(path).matches() || access.size() > 100)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        requireAccess(actor, path);
        List<String> allowed = access.stream()
                .distinct()
                .filter(key -> "INBOX".equals(key)
                        ? "/adm/approval-inbox".equals(path)
                        : key.matches("GQL:[A-Za-z_][A-Za-z0-9_]{0,99}[.][A-Za-z_][A-Za-z0-9_]{0,99}")
                                && gqlAmAccessChecker.check(actor.getOid(), key))
                .toList();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(allowed);
    }

    @GetMapping("/adm/api/a2ui/catalog")
    public ResponseEntity<JsonNode> catalog(HttpServletRequest request) {
        CmUserInfo user = admin(request);
        JsonNode available = a2uiPageCatalog.available(
                path -> cmAccessChecker.check(user.getOid(), path),
                path -> gqlAmAccessChecker.check(user.getOid(), path));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(available);
    }

    private boolean mayManage(CmUserInfo user, A2uiPageService.Page page) {
        return page.canManage(spec -> permits(user, page.source(), spec));
    }

    @GetMapping("/adm/api/a2ui/manage")
    public ResponseEntity<List<Managed>> manage(HttpServletRequest request) throws IOException {
        CmUserInfo user = admin(request);
        requireAccess(user, "/adm/am-menu");
        List<Managed> pages = new ArrayList<>();
        for (A2uiPageService.Page page : a2uiPageService.list(user.getCompOid())) {
            if (mayManage(user, page))
                pages.add(new Managed(
                        page.slug(),
                        page.spec().get("title").asString(),
                        page.revision(),
                        page.status().name(),
                        page.published() != null));
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(pages);
    }

    public record Published(String source, long revision, JsonNode spec) {}

    private Published publication(String slug, HttpServletRequest request) throws IOException {
        CmUserInfo user = admin(request);
        if (!StringUtils.hasText(user.getCompOid()) || !StringUtils.hasText(user.getOid())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        A2uiPageService.Page page =
                a2uiPageService.read(user.getCompOid(), slug).published();
        if (page == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        authorized(user, page);
        a2uiPageCatalog.validate(page.source(), page.spec());
        return new Published(page.source(), page.revision(), page.spec());
    }

    @GetMapping("/adm/api/a2ui/pages/{slug}/published")
    public ResponseEntity<Published> published(@PathVariable(name = "slug") String slug, HttpServletRequest request)
            throws IOException {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(publication(slug, request));
    }

    @GetMapping("/adm/api/a2ui/pages")
    public ResponseEntity<List<Link>> list(HttpServletRequest request) throws IOException {
        CmUserInfo user = admin(request);
        String source = request.getParameter("source");
        List<Link> links = new ArrayList<>();
        for (A2uiPageService.Page page : a2uiPageService.list(user.getCompOid())) {
            A2uiPageService.Page published = page.published();
            if (published != null
                    && (source == null || source.equals(published.source()))
                    && permits(user, published.source(), published.spec())) {
                links.add(new Link(published));
            }
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(links);
    }

    private void checkEditableRevision(CmUserInfo user, String slug, Long expected) throws IOException {
        A2uiPageService.Page page = authorized(user, a2uiPageService.read(user.getCompOid(), slug));
        if (expected != null && expected.longValue() != page.revision()) {
            throw new A2uiPageException(A2uiPageException.Reason.REVISION_CONFLICT);
        }
    }

    private CmUserInfo manager(HttpServletRequest request, String slug, Long expected) throws IOException {
        CmUserInfo user = admin(request);
        requireAccess(user, "/adm/am-menu");
        checkEditableRevision(user, slug, expected);
        return user;
    }

    @GetMapping("/adm/api/a2ui/pages/{slug}/history")
    public ResponseEntity<List<Long>> history(@PathVariable(name = "slug") String slug, HttpServletRequest request)
            throws IOException {
        CmUserInfo user = manager(request, slug, null);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(a2uiPageService.history(user.getCompOid(), slug));
    }

    @GetMapping("/adm/api/a2ui/pages/{slug}/history/{revision}")
    public ResponseEntity<A2uiPageService.Page> version(
            @PathVariable(name = "slug") String slug,
            @PathVariable(name = "revision") long revision,
            HttpServletRequest request)
            throws IOException {
        CmUserInfo user = manager(request, slug, null);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(authorized(user, a2uiPageService.version(user.getCompOid(), slug, revision)));
    }

    /** 이전 정의를 다시 검증하고 현재 버전과 일치할 때만 새로 게시한다. */
    @PostMapping("/adm/api/a2ui/pages/{slug}/restore/{revision}")
    public ResponseEntity<Link> restore(
            @PathVariable(name = "slug") String slug,
            @PathVariable(name = "revision") long revision,
            @RequestParam("current") long current,
            HttpServletRequest request)
            throws IOException {
        CmUserInfo user = manager(request, slug, current);
        authorized(user, a2uiPageService.version(user.getCompOid(), slug, revision));
        A2uiPageService.Page restored = a2uiPageService.restore(user.getCompOid(), slug, revision, current);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Link(restored));
    }

    /** 64KiB 크기, 중복 키, 버전과 원본 권한은 미리보기와 게시에서 동일하게 검사한다. */
    private A2uiPageRequestReader.Body checkedBody(CmUserInfo user, HttpServletRequest request) throws IOException {
        A2uiPageRequestReader.Body body = requestReader.read(request.getInputStream());
        requireAccess(user, a2uiPageCatalog.sourcePath(body.source()));
        if (!permits(user, body.source(), body.spec())) {
            // 미등록 원본·필드의 형식 오류와 정상 문서의 접근 권한 부족을 구분한다.
            a2uiPageCatalog.validate(body.source(), body.spec());
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return body;
    }

    @PostMapping(value = "/adm/api/a2ui/validate", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> validate(HttpServletRequest request) throws IOException {
        CmUserInfo user = admin(request);
        A2uiPageRequestReader.Body body = checkedBody(user, request);
        a2uiPageCatalog.validateGenerated(body.source(), body.spec());
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    @PostMapping("/adm/api/a2ui/pages/{slug}/unpublish")
    public ResponseEntity<Link> unpublish(
            @PathVariable(name = "slug") String slug, @RequestParam("current") long current, HttpServletRequest request)
            throws IOException {
        CmUserInfo user = manager(request, slug, current);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(new Link(a2uiPageService.unpublish(user.getCompOid(), slug, current)));
    }

    @PostMapping("/adm/api/a2ui/pages/{slug}/copy/{target}")
    public ResponseEntity<Link> copy(
            @PathVariable(name = "slug") String slug,
            @PathVariable(name = "target") String target,
            @RequestParam("current") long current,
            HttpServletRequest request)
            throws IOException {
        CmUserInfo user = manager(request, slug, current);
        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(new Link(a2uiPageService.copy(user.getCompOid(), slug, target, current)));
    }

    /** 공유 경로 변경은 메뉴 관리와 원본 조회가 모두 가능한 관리자만 수행한다. */
    @PostMapping(value = "/adm/api/a2ui/pages/{slug}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Link> save(
            @PathVariable(name = "slug") String slug,
            @RequestParam(name = "draft", defaultValue = "false") boolean draft,
            HttpServletRequest request)
            throws IOException {
        CmUserInfo user = admin(request);
        requireAccess(user, "/adm/am-menu");
        A2uiPageRequestReader.Body body = checkedBody(user, request);
        if (body.revision() > 0) checkEditableRevision(user, slug, body.revision());
        A2uiPageCommand command =
                new A2uiPageCommand(user.getCompOid(), slug, body.source(), body.revision(), body.spec());
        A2uiPageService.Page page = draft ? a2uiPageService.draft(command) : a2uiPageService.save(command);
        return ResponseEntity.status(page.revision() == 1 ? HttpStatus.CREATED : HttpStatus.OK)
                .cacheControl(CacheControl.noStore())
                .body(new Link(page));
    }

    /** 일반 메뉴와 저장 화면의 최초 문서만 렌더링한다. */
    @GetMapping({"/adm", "/adm/", "/adm/{route}", "/adm/a2ui/{slug}"})
    public String open(
            @PathVariable(name = "slug", required = false) String slug,
            Model model,
            HttpServletRequest request,
            HttpServletResponse response)
            throws IOException {
        if (slug != null) {
            A2uiPageService.Page page = savedPage(slug, request);
            request = original(request, a2uiPageCatalog.sourcePath(page.source()));
            response.setHeader("Cache-Control", "no-store");
            model.addAttribute("savedPage", objectMapper.writeValueAsString(page.forEditor()));
        }
        String view = menuHtmlAction.getHtml(model, request, response);
        if (response.getStatus() != 200 || view == null || !view.startsWith("admin/")) return view;
        model.addAttribute("a2uiView", view);
        model.addAttribute("a2uiReadOnly", false);
        return "a2ui/admin";
    }

    /** 기존 관리자 매핑이 메뉴 POST를 HTML 조각으로 처리하지 않도록 한다. */
    @PostMapping({"/adm", "/adm/", "/adm/{route}", "/adm/a2ui/{slug}"})
    public ResponseEntity<Void> rejectMenuPost() {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .allow(HttpMethod.GET, HttpMethod.HEAD)
                .build();
    }

    /** 실제 메뉴 경로로 로그인과 접근 권한을 확인한 후 화면 초기값만 반환한다. */
    @PostMapping(value = "/adm/api/a2ui/pageinfo", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ObjectNode pageInfo(
            @RequestParam("path") String path, Model model, HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        A2uiPageService.Page saved = null;
        if (SAVED_MENU.matcher(path).matches()) {
            saved = savedPage(path.substring("/adm/a2ui/".length()), request);
            path = a2uiPageCatalog.sourcePath(saved.source());
        } else if (!ADMIN_MENU.matcher(path).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        String view = menuHtmlAction.prepareMenu(model, original(request, path));
        // 사용자 정보 등 내부 모델은 제외하고 화면 초기값만 전달한다.
        Object initial = model.getAttribute("jsJsonData");
        JsonNode data = initial instanceof String json && !json.isBlank()
                ? objectMapper.readTree(json)
                : objectMapper.createObjectNode();
        if (!data.isObject()) throw new IllegalStateException("잘못된 관리자 화면 초기값 " + view);

        response.setHeader("Cache-Control", "no-store");
        ObjectNode result = objectMapper.createObjectNode();
        result.put("kind", "a2ui-page");
        result.put("version", 1);
        result.put("view", view);
        result.put("readOnly", false);
        result.set("data", data);
        if (saved != null) result.set("savedPage", objectMapper.valueToTree(saved.forEditor()));
        return result;
    }

    private A2uiPageService.Page savedPage(String slug, HttpServletRequest request) throws IOException {
        CmUserInfo user = admin(request);
        A2uiPageService.Page page = a2uiPageService.read(user.getCompOid(), slug);
        if ("json".equals(request.getParameter("editor"))) {
            requireAccess(user, "/adm/am-menu");
        } else {
            page = page.published();
            if (page == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        authorized(user, page);
        a2uiPageCatalog.validate(page.source(), page.spec());
        return page;
    }

    /** API 주소나 저장 주소와 무관하게 기존 액션은 원본 메뉴의 경로를 사용한다. */
    private HttpServletRequest original(HttpServletRequest request, String path) {
        return new HttpServletRequestWrapper(request) {
            @Override
            public String getRequestURI() {
                return getContextPath() + path;
            }
        };
    }

    @ExceptionHandler(A2uiPageException.class)
    public ResponseEntity<Void> rejectPage(A2uiPageException error) {
        HttpStatus status = switch (error.reason()) {
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case INVALID -> HttpStatus.BAD_REQUEST;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case CONFLICT, SLUG_EXISTS, REVISION_CONFLICT, SOURCE_CHANGED -> HttpStatus.CONFLICT;
        };
        ResponseEntity.BodyBuilder response = ResponseEntity.status(status)
                .cacheControl(CacheControl.noStore())
                .header("X-A2UI-Error", error.reason().name());
        if (error.path() != null) response.header("X-A2UI-Path", error.path());
        return response.build();
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Void> reject(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode())
                .cacheControl(CacheControl.noStore())
                .build();
    }
}
