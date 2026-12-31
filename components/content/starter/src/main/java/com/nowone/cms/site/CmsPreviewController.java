package com.nowone.cms.site;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.AttachmentMedia;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsBoard;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsRoute;
import com.nowone.cms.cmm.util.CmsPreviewTokenHash;
import com.nowone.cms.service.CmsBoardService;
import com.nowone.cms.service.CmsContentBoardService;
import com.nowone.cms.service.CmsContentService;
import com.nowone.cms.service.CmsPreviewTokenService;
import com.nowone.cms.service.CmsRouteService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.io.Serializable;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 본문은 렌더링 요청에서만 받는다. 세션에는 한 번 쓸 수 있는 미리보기 권한만 남긴다. */
@RestController
@RequestMapping("/adm/api/cms/preview")
@EnableConfigurationProperties(CmsSiteController.Settings.class)
public class CmsPreviewController {
    private static final String SESSION_KEY = CmsPreviewController.class.getName();

    private final AttachmentMedia media;

    private static final String FILES = SESSION_KEY + ".files";

    private record PreviewFiles(Grant grant, String handle, String token, java.util.Set<String> ids)
            implements Serializable {
        @Override
        public String toString() {
            return "PreviewFiles[redacted]";
        }
    }

    private final CmsSiteController.Settings settings;
    private final LoggedInfoService loggedInfoService;
    private final CmAccessChecker cmAccessChecker;
    private final CmsBoardService cmsBoardService;
    private final CmsContentBoardService cmsContentBoardService;
    private final CmsRouteService cmsRouteService;
    private final CmsContentService cmsContentService;
    private final CmsPreviewTokenService cmsPreviewTokenService;

    public CmsPreviewController(
            CmsSiteController.Settings settings,
            LoggedInfoService loggedInfoService,
            @Qualifier("gqlAmAccessChecker") CmAccessChecker cmAccessChecker,
            CmsBoardService cmsBoardService,
            CmsContentBoardService cmsContentBoardService,
            CmsRouteService cmsRouteService,
            CmsContentService cmsContentService,
            CmsPreviewTokenService cmsPreviewTokenService) {
        this(
                settings,
                loggedInfoService,
                cmAccessChecker,
                cmsBoardService,
                cmsContentBoardService,
                cmsRouteService,
                cmsContentService,
                cmsPreviewTokenService,
                java.util.Optional.empty());
    }

    @org.springframework.beans.factory.annotation.Autowired
    public CmsPreviewController(
            CmsSiteController.Settings settings,
            LoggedInfoService loggedInfoService,
            @Qualifier("gqlAmAccessChecker") CmAccessChecker cmAccessChecker,
            CmsBoardService cmsBoardService,
            CmsContentBoardService cmsContentBoardService,
            CmsRouteService cmsRouteService,
            CmsContentService cmsContentService,
            CmsPreviewTokenService cmsPreviewTokenService,
            java.util.Optional<AttachmentMedia> attachmentMedia) {
        this.media = attachmentMedia.orElse(null);
        this.settings = settings;
        this.loggedInfoService = loggedInfoService;
        this.cmAccessChecker = cmAccessChecker;
        this.cmsBoardService = cmsBoardService;
        this.cmsContentBoardService = cmsContentBoardService;
        this.cmsRouteService = cmsRouteService;
        this.cmsContentService = cmsContentService;
        this.cmsPreviewTokenService = cmsPreviewTokenService;
    }

    public record Target(String oid, String boardOid) implements Serializable {}

    public record Ticket(String token, String path) {
        @Override
        public String toString() {
            return "Ticket[redacted]";
        }
    }

    public record Draft(Ticket ticket, String title, String body, String format, String cover, String attachment) {
        public Draft(Ticket ticket, String title, String body, String format) {
            this(ticket, title, body, format, null, null);
        }

        @Override
        public String toString() {
            return "Draft[redacted]";
        }
    }

    private record Editor(String user, String company, String schema) implements Serializable {}

    private record Grant(Editor editor, Target target, String path, String hash, long expires)
            implements Serializable {}

    @ExceptionHandler(CmException.class)
    ResponseEntity<Void> denied() {
        return SitePage.previewResponse(HttpStatus.FORBIDDEN).build();
    }

    private Editor editor(Target target) {
        CmUserInfo user = loggedInfoService.loginUser();
        CmRequestContext ctx = CmScopedHelper.ctx();
        if (user == null
                || ctx == null
                || user.getCompOid() == null
                || user.getCompOid().isBlank()
                || !user.getCompOid().equals(ctx.getCompOid())
                || (settings.company() != null && !settings.company().equals(user.getCompOid()))) return null;
        boolean create = target.oid() == null;
        String operation = target.boardOid() != null
                ? "CmsContentBoardMutation." + (create ? "createPost" : "updatePost")
                : "CmsContentMutation." + (create ? "add" : "edit");
        if (!cmAccessChecker.check(user.getOid(), "GQL:" + operation)) return null;
        if (target.boardOid() != null) {
            CmsBoard.DTO board = cmsBoardService.get(target.boardOid());
            if (board == null || !"ENABLED".equals(board.getItemStatus())) return null;
            if (!create
                    && cmsContentBoardService.getFirst(SearchParam.builder()
                                    .addColumn("cntOid", target.oid())
                                    .addColumn("boardOid", target.boardOid())
                                    .addColumn("itemStatus", "ENABLED")
                                    .build())
                            == null) return null;
        }
        if (!create) {
            if (!cmAccessChecker.check(user.getOid(), "GQL:CmsContentQuery.get")) return null;
            CmsContent.DTO content = cmsContentService.get(target.oid());
            if (content == null || !"ENABLED".equals(content.getItemStatus())) return null;
        }
        return new Editor(user.getOid(), user.getCompOid(), ctx.getSchemaId());
    }

    private String path(Target target) {
        if (target.oid() == null) return null;
        CmsRoute.DTO route = cmsRouteService.getFirst(SearchParam.builder()
                .addColumn("cntOid", target.oid())
                .addColumn("cntLocale", "ko")
                .addColumn("primaryYn", "Y")
                .addColumn("itemStatus", "ENABLED")
                .build());
        return route == null ? null : route.getCntPath();
    }

    /** 실제 사이트의 공개 조건을 통과한 현재 글에만 방문 주소를 제공한다. */
    @PostMapping("/published")
    public ResponseEntity<?> published(@RequestBody Target target, HttpServletRequest request) {
        if (target.oid() == null || target.boardOid() != null || editor(target) == null) return denied();
        String path = path(target);
        if (path != null && settings.company() != null && !settings.company().isBlank()) {
            for (String key : java.util.List.of("notices", "news", "faq", "pages")) {
                CmsRoute.Site section = settings.section(key);
                if (section != null
                        && cmsRouteService.site(section, path, 0, 1).stream()
                                .anyMatch(row ->
                                        target.oid().equals(row.getContent().getOid()))) {
                    String url = org.springframework.web.util.UriComponentsBuilder.fromPath(
                                    request.getContextPath() + "/site/" + key)
                            .path(path)
                            .build()
                            .encode()
                            .toUriString();
                    return ResponseEntity.ok()
                            .cacheControl(org.springframework.http.CacheControl.noStore())
                            .body(java.util.Map.of("path", url));
                }
            }
        }
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/issue")
    public ResponseEntity<?> issue(@RequestBody Target target, HttpSession session) {
        Editor editor = editor(target);
        if (editor == null) return denied();
        String path = path(target);
        long expires = System.currentTimeMillis() + 60000;
        // 신규 글과 경로 없는 작업본은 라우트나 콘텐츠를 생성하지 않고 같은 세션에서만 확인한다.
        String token = path == null
                ? CmsPreviewTokenHash.generateToken()
                : cmsPreviewTokenService
                        .issue(target.oid(), "ko", path, expires)
                        .getToken();
        session.removeAttribute(FILES);
        session.setAttribute(SESSION_KEY, new Grant(editor, target, path, CmsPreviewTokenHash.hash(token), expires));
        return SitePage.previewResponse(HttpStatus.OK).body(new Ticket(token, path));
    }

    @PostMapping("/render")
    public ResponseEntity<?> render(@RequestBody Draft draft, HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Ticket ticket = draft.ticket();
        if (session == null || ticket == null || !CmsPreviewTokenHash.isValidTokenFormat(ticket.token()))
            return denied();
        Grant grant;
        synchronized (session) {
            grant = (Grant) session.getAttribute(SESSION_KEY);
            if (grant == null || !grant.hash().equals(CmsPreviewTokenHash.hash(ticket.token()))) return denied();
            session.removeAttribute(SESSION_KEY);
        }
        if (grant.expires() <= System.currentTimeMillis()
                || !grant.editor().equals(editor(grant.target()))
                || !Objects.equals(grant.path(), ticket.path())
                || !Objects.equals(grant.path(), path(grant.target()))) return denied();
        if (grant.path() != null
                && !grant.target()
                        .oid()
                        .equals(cmsPreviewTokenService
                                .validate(ticket.token(), "ko", grant.path())
                                .getCntOid())) return denied();
        if (draft.title() == null
                || draft.title().isBlank()
                || draft.body() == null
                || draft.body().isBlank())
            return SitePage.previewResponse(HttpStatus.BAD_REQUEST).build();
        CmsContent.DTO content = CmsContent.DTO
                .builder()
                .cntTitle(draft.title())
                .cntBody(draft.body())
                .bodyFormat(grant.target().boardOid() == null ? draft.format() : "HTML")
                .build();
        SitePage view = new SitePage(request.getContextPath() + "/site", settings);
        java.util.List<SiteFiles.Asset> assets = new java.util.ArrayList<>();
        String handle = java.util.UUID.randomUUID().toString();
        String prefix = request.getContextPath() + "/adm/api/cms/preview/file/" + handle + "/";
        if ("HTML".equals(content.getBodyFormat()))
            for (String id : org.jsoup.Jsoup.parseBodyFragment(draft.body())
                    .select("img[data-media-oid]")
                    .eachAttr("data-media-oid")
                    .stream()
                    .distinct()
                    .toList()) add(assets, "body", id, grant, prefix);
        add(assets, "cover", draft.cover(), grant, prefix);
        add(assets, "file", draft.attachment(), grant, prefix);
        if (!assets.isEmpty()) {
            view.assets = assets;
            session.setAttribute(
                    FILES,
                    new PreviewFiles(
                            grant,
                            handle,
                            ticket.token(),
                            new java.util.HashSet<>(
                                    assets.stream().map(SiteFiles.Asset::id).toList())));
        }
        return view.preview(content);
    }

    private void add(java.util.List<SiteFiles.Asset> assets, String role, String id, Grant grant, String prefix) {
        if (id == null || id.isBlank()) return;
        if (media == null || assets.size() >= 64)
            throw new CmException(com.nowone.cm.exception.CmErrorCode.ACCESS_DENIED);
        AttachmentMedia.File file = media.editor(id, grant.editor().user());
        if (!role.equals("file") && !file.image())
            throw new CmException(com.nowone.cm.exception.CmErrorCode.ACCESS_DENIED);
        assets.add(new SiteFiles.Asset(role, id, file.name(), prefix + id));
    }

    /** 매 파일 요청마다 세션, 권한, 경로와 토큰 폐기 여부를 다시 확인한다. */
    @GetMapping("/file/{handle}/{id}")
    public ResponseEntity<?> file(@PathVariable String handle, @PathVariable String id, HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null
                || media == null
                || !(session.getAttribute(FILES) instanceof PreviewFiles files)
                || !files.handle().equals(handle)
                || !files.ids().contains(id)) return denied();
        Grant grant = files.grant();
        if (grant.expires() <= System.currentTimeMillis()
                || !grant.editor().equals(editor(grant.target()))
                || !Objects.equals(grant.path(), path(grant.target()))) return denied();
        if (grant.path() != null
                && !grant.target()
                        .oid()
                        .equals(cmsPreviewTokenService
                                .validate(files.token(), "ko", grant.path())
                                .getCntOid())) return denied();
        return SiteFiles.response(media.editor(id, grant.editor().user()), request.getParameter("variant"));
    }
}
