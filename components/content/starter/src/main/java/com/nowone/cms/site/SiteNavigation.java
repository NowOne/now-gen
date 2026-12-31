package com.nowone.cms.site;

import com.nowone.cm.a2ui.A2uiPageException;
import com.nowone.cm.a2ui.A2uiPageRepository;
import com.nowone.cm.a2ui.A2uiPageService.Page;
import com.nowone.cm.a2ui.A2uiPageService.Status;
import com.nowone.cm.a2ui.impl.FileA2uiPageRepository;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cms.cmm.dto.CmsBoard;
import com.nowone.cms.cmm.dto.CmsRoute;
import com.nowone.cms.cmm.util.CmsBoardPath;
import com.nowone.cms.service.CmsBoardService;
import com.nowone.cms.service.CmsRouteService;
import java.io.IOException;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriUtils;
import tools.jackson.databind.ObjectMapper;

/** 회사별 방문 메뉴에는 URL 대신 대상 식별자만 저장한다. 관리자 화면 저장소와 디렉터리를 분리한다. */
@Service
final class SiteNavigation {
    record Item(String id, String parent, String label, String target, boolean visible) implements Serializable {}

    record Menu(long revision, List<Item> items) implements Serializable {}

    record Target(String name, String path) {}

    record Link(String label, String path, int depth) implements Serializable {}

    private static final String SLUG = "navigation";
    private final ObjectMapper objectMapper;
    private final A2uiPageRepository store;
    private final CmsSiteController.Settings settings;
    private final CmsBoardService cmsBoardService;
    private final CmsRouteService cmsRouteService;

    SiteNavigation(
            ObjectMapper objectMapper,
            @Value("${now.a2ui.directory:${user.home}/.nowone/a2ui}") Path directory,
            CmsSiteController.Settings settings,
            CmsBoardService cmsBoardService,
            CmsRouteService cmsRouteService) {
        this.objectMapper = objectMapper;
        this.store = new FileA2uiPageRepository(objectMapper, directory.resolve("site-menus"));
        this.settings = settings;
        this.cmsBoardService = cmsBoardService;
        this.cmsRouteService = cmsRouteService;
    }

    Menu read() throws IOException {
        try {
            Page page = store.read(settings.company(), SLUG);
            return new Menu(
                    page.revision(),
                    List.of(objectMapper.treeToValue(page.spec().get("items"), Item[].class)));
        } catch (A2uiPageException missing) {
            if (missing.reason() != A2uiPageException.Reason.NOT_FOUND) throw missing;
            List<Item> initial = new ArrayList<>();
            for (String key : List.of("notices", "news", "faq", "pages")) {
                CmsRoute.Site section = settings.section(key);
                if (section != null)
                    initial.add(new Item(
                            key,
                            "",
                            SitePage.label(key),
                            section.board() == null ? "pages" : "board:" + section.board(),
                            true));
            }
            return new Menu(0, initial);
        }
    }

    void apply(Menu menu) throws IOException {
        store.update(settings.company(), SLUG, previous -> {
            long revision = previous == null ? 0 : previous.revision();
            if (revision != menu.revision()) throw new ResponseStatusException(HttpStatus.CONFLICT);
            return new Page(
                    SLUG,
                    "cms-route",
                    revision + 1,
                    objectMapper
                            .createObjectNode()
                            .put("title", "사이트 메뉴")
                            .set("items", objectMapper.valueToTree(menu.items())),
                    Status.PUBLISHED,
                    null,
                    null);
        });
    }

    Map<String, Target> boards() {
        Map<String, Target> result = new LinkedHashMap<>();
        Map<String, CmsBoard.DTO> active = new LinkedHashMap<>();
        List<String> boards = settings.section("pages").allowedBoards();
        if (!boards.isEmpty()) {
            for (CmsBoard.DTO board : cmsBoardService.list(SearchParam.builder()
                    .addColumn("oid", boards, OpType.IN)
                    .addColumn("itemStatus", "ENABLED")
                    .build())) {
                active.put(board.getOid(), board);
            }
        }
        for (String key : List.of("notices", "news", "faq")) {
            CmsRoute.Site site = settings.section(key);
            if (site == null) continue;
            CmsBoard.DTO board = active.get(site.board());
            if (board != null && !CmsBoardPath.isStaff(board.getBoardType()))
                result.putIfAbsent("board:" + site.board(), new Target(board.getBoardName(), "/" + key));
        }
        result.put("pages", new Target("일반 페이지 목록", "/pages"));
        return result;
    }

    private void page(Map<String, Target> targets, CmsRoute.ResolveResult row) {
        targets.put(
                "page:" + row.getContent().getOid(),
                new Target(
                        row.getContent().getCntTitle(),
                        "/pages" + UriUtils.encodePath(row.getRoute().getCntPath(), StandardCharsets.UTF_8)));
    }

    Map<String, Target> choices() {
        Map<String, Target> targets = boards();
        for (int offset = 0; ; offset += 100) {
            List<CmsRoute.ResolveResult> rows = cmsRouteService.site(settings.section("pages"), null, offset, 100);
            rows.forEach(row -> page(targets, row));
            if (rows.size() < 100) return targets;
        }
    }

    CmsRoute.DTO primary(String oid) {
        return cmsRouteService.getFirst(SearchParam.builder()
                .addColumn("cntOid", oid)
                .addColumn("primaryYn", "Y")
                .addColumn("cntLocale", "ko")
                .addColumn("itemStatus", "ENABLED")
                .build());
    }

    List<Link> visitor(Map<String, Target> targets) throws IOException {
        Menu menu = read();
        for (Item item : menu.items()) {
            if (!item.visible() || !item.target().startsWith("page:") || targets.containsKey(item.target())) continue;
            CmsRoute.DTO route = primary(item.target().substring(5));
            if (route != null)
                cmsRouteService
                        .site(settings.section("pages"), route.getCntPath(), 0, 1)
                        .forEach(row -> page(targets, row));
        }
        return links(menu, targets);
    }

    List<Link> preview(Menu menu) {
        if (menu.items() == null || menu.items().size() > 200) throw invalid();
        Map<String, Target> targets = choices();
        Map<String, String> parents = new LinkedHashMap<>();
        for (Item item : menu.items()) {
            if (item == null
                    || item.id() == null
                    || !item.id().matches("[a-zA-Z0-9_-]{1,64}")
                    || item.parent() == null
                    || item.label() == null
                    || item.label().isBlank()
                    || item.label().length() > 80
                    || !targets.containsKey(item.target())
                    || parents.put(item.id(), item.parent()) != null) throw invalid();
        }
        for (String id : parents.keySet()) {
            HashSet<String> seen = new HashSet<>();
            for (String key = id; !key.isEmpty(); key = parents.get(key))
                if (!parents.containsKey(key) || !seen.add(key)) throw invalid();
        }
        return links(menu, targets);
    }

    private static ResponseStatusException invalid() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST);
    }

    private List<Link> links(Menu menu, Map<String, Target> targets) {
        List<Link> result = new ArrayList<>();
        append(menu.items(), targets, result, "", 0);
        return result;
    }

    private void append(List<Item> items, Map<String, Target> targets, List<Link> links, String parent, int depth) {
        for (Item item : items) {
            Target target = targets.get(item.target());
            if (!parent.equals(item.parent()) || !item.visible() || target == null) continue;
            links.add(new Link(item.label(), target.path(), depth));
            append(items, targets, links, item.id(), depth + 1);
        }
    }
}
