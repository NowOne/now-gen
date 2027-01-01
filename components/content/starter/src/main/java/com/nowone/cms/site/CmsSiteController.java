package com.nowone.cms.site;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.dto.CmsRoute;
import com.nowone.cms.service.CmsRouteService;
import com.nowone.corp.cmm.dto.CorpCompany;
import com.nowone.corp.inter.CorpModelInterService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnProperty(prefix = "now.cms.site", name = "company")
@EnableConfigurationProperties(CmsSiteController.Settings.class)
public class CmsSiteController {
    @ConfigurationProperties("now.cms.site")
    public record Settings(String company, String notices, String news, String faq) {
        CmsRoute.Site section(String section) {
            String board = switch (section) {
                case "notices" -> notices;
                case "news" -> news;
                case "faq" -> faq;
                default -> null;
            };
            if (!"pages".equals(section) && (board == null || board.isBlank())) return null;
            return new CmsRoute.Site(
                    "ko",
                    board,
                    Stream.of(notices, news, faq)
                            .filter(id -> id != null && !id.isBlank())
                            .toList());
        }
    }

    private final SiteReads<ResponseEntity<?>> reads = new SiteReads<>();
    private final SiteNavigation siteNavigation;
    private final SiteMedia siteMedia;
    private final Settings settings;
    private final CorpModelInterService corpModelInterService;
    private final CmsRouteService cmsRouteService;

    public CmsSiteController(
            SiteNavigation siteNavigation,
            SiteMedia siteMedia,
            Settings settings,
            CorpModelInterService corpModelInterService,
            CmsRouteService cmsRouteService) {
        this.siteNavigation = siteNavigation;
        this.siteMedia = siteMedia;
        this.settings = settings;
        this.corpModelInterService = corpModelInterService;
        this.cmsRouteService = cmsRouteService;
    }

    @GetMapping({"/site", "/site/", "/site/{section}", "/site/{section}/{*path}"})
    public ResponseEntity<?> visit(
            HttpServletRequest request,
            @PathVariable(required = false) String section,
            @PathVariable(required = false) String path,
            @RequestParam(defaultValue = "1") int page)
            throws Exception {
        String root = request.getContextPath() + "/site";
        String company = settings.company();
        if (company.isBlank() || page < 1 || page > 100000) return SitePage.missing(root);
        String size = request.getParameter("size");
        if (size != null && !"12".equals(size) && !"20".equals(size)) return SitePage.missing(root);
        int pageSize = "20".equals(size) ? 20 : SitePage.SIZE;
        String origin = org.springframework.web.servlet.support.ServletUriComponentsBuilder.fromContextPath(request)
                .replacePath(null)
                .build()
                .toUriString();
        SiteReads.Key key = new SiteReads.Key(
                company,
                origin,
                root,
                section,
                path,
                page,
                pageSize,
                "search".equals(section) ? request.getParameter("q") : null);
        if (request.getParameter("media") != null) return render(request, key);
        return reads.enqueue(key, () -> render(request, key)).call();
    }

    private ResponseEntity<?> render(HttpServletRequest request, SiteReads.Key visit) throws Exception {
        String company = visit.company();
        String root = visit.root();
        String section = visit.section();
        String path = visit.path();
        int page = visit.page();
        int pageSize = visit.size();
        CorpCompany.DTO owner = corpModelInterService.getCompany(company);
        if (owner == null || !"ENABLED".equals(owner.getItemStatus())) return SitePage.missing(root);
        String schema;
        try {
            schema = corpModelInterService.getSchema(company);
        } catch (CmException missingMapping) {
            return SitePage.missing(root);
        }
        CmRequestContext context = new CmRequestContext("site", null, company, schema);
        return ScopedValue.where(CmScopedHelper.CTX, context).call(() -> {
            java.util.Map<String, SiteNavigation.Target> targets = siteNavigation.boards();
            SitePage view = new SitePage(root, null, pageSize);
            if (request.getParameter("media") == null) view.navigation(siteNavigation.visitor(targets));
            view.files = siteMedia;
            String id = request.getParameter("media");
            if (id != null && (path == null || path.isBlank())) return SiteMedia.missing();
            String keyword = visit.term();
            String term = keyword == null ? "" : keyword.strip();
            if (term.length() > 100) return SitePage.missing(root);
            view.searchForm(term);
            if ("search".equals(section) && path == null) {
                CmsRoute.Results results = cmsRouteService.search(
                        settings.section("pages"), term, (page - 1) * SitePage.SIZE, SitePage.SIZE);
                return view.results(term, results, targets, page);
            }
            if (section == null) {
                for (String key : List.of("notices", "news", "pages")) {
                    CmsRoute.Site site = settings.section(key);
                    if (site != null && (site.board() == null || targets.containsKey("board:" + site.board())))
                        view.latest(key, cmsRouteService.site(site, null, 0, 3));
                }
                return view.html(200);
            }
            CmsRoute.Site site = settings.section(section);
            if (site == null || (site.board() != null && !targets.containsKey("board:" + site.board())))
                return SitePage.missing(root);
            if (path != null && !path.isBlank()) {
                List<CmsRoute.ResolveResult> rows = cmsRouteService.site(site, path, 0, 1);
                if (rows.isEmpty()) return SitePage.missing(root);
                CmsRoute.ResolveResult row = rows.getFirst();
                if (id != null) {
                    if (!path.equals(row.getRoute().getCntPath())) return SiteMedia.missing();
                    return siteMedia.open(
                            row.getContent(), request.getParameter("revision"), id, request.getParameter("variant"));
                }
                CmsRoute.DTO primary = "Y".equals(row.getRoute().getPrimaryYn())
                        ? row.getRoute()
                        : siteNavigation.primary(row.getContent().getOid());
                if (primary == null) return SitePage.missing(root);
                String segment = "/pages";
                if (site.board() != null) {
                    // 첫 게시판이 공개 경로 조회에서 이미 확인되면 더 높은 우선순위 후보가 없다.
                    String board = site.board().equals(site.allowedBoards().getFirst())
                            ? site.board()
                            : cmsRouteService.preferredBoard(
                                    site, row.getContent().getOid());
                    SiteNavigation.Target target = targets.get("board:" + board);
                    if (target == null) return SitePage.missing(root);
                    segment = target.path();
                }
                String address = root
                        + segment
                        + org.springframework.web.util.UriUtils.encodePath(
                                primary.getCntPath(), java.nio.charset.StandardCharsets.UTF_8);
                view.assets = siteMedia.assets(row.getContent(), address);
                return view.detail(section, row.getContent(), page, visit.origin(), address);
            }
            List<CmsRoute.ResolveResult> rows = cmsRouteService.site(site, null, (page - 1) * pageSize, pageSize + 1);
            boolean next = rows.size() > pageSize;
            return view.index(section, next ? rows.subList(0, pageSize) : rows, page, next);
        });
    }
}
