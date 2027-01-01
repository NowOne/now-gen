package com.nowone.cms.site;

import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentMediaRef;
import com.nowone.cms.cmm.dto.CmsRoute;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.safety.Safelist;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.util.UriUtils;

/** 공개본과 로그인 미리보기가 공용으로 사용하는 공지 템플릿. */
final class SitePage {
    private static final Safelist MARKUP = Safelist.none()
            .addTags(
                    "h2",
                    "h3",
                    "p",
                    "div",
                    "br",
                    "strong",
                    "b",
                    "i",
                    "em",
                    "u",
                    "s",
                    "ol",
                    "ul",
                    "li",
                    "a",
                    "blockquote",
                    "aside",
                    "table",
                    "thead",
                    "tbody",
                    "tr",
                    "th",
                    "td",
                    "figure",
                    "figcaption",
                    "img",
                    "hr",
                    "pre",
                    "code",
                    "span")
            .addAttributes("a", "href")
            .addAttributes("img", "data-media-oid", "src", "alt", "width", "class")
            .addEnforcedAttribute("a", "rel", "noopener noreferrer nofollow");
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("yyyy. MM. dd.").withZone(ZoneId.of("Asia/Seoul"));

    SiteMedia files;
    List<SiteMedia.Asset> assets = List.of();

    private Element content(CmsContent.DTO article) {
        Element body = markup(article);
        for (SiteMedia.Asset asset : assets) {
            if ("cover".equals(asset.role()))
                body.prependElement("img")
                        .attr("class", "cover")
                        .attr("alt", asset.name())
                        .attr("src", asset.url());
            if ("file".equals(asset.role()))
                body.appendElement("p")
                        .appendElement("a")
                        .attr("download", asset.name())
                        .attr("href", asset.url())
                        .text(asset.name());
        }
        return body;
    }

    private Element markup(CmsContent.DTO article) {
        if (!"HTML".equals(article.getBodyFormat()))
            return new Element("div").appendChild(new Element("pre").text(article.getCntBody()));
        Element body = Jsoup.parseBodyFragment(Jsoup.clean(article.getCntBody(), MARKUP))
                .body();
        for (Element link : body.select("a")) {
            String href = link.attr("href");
            if (!href.matches("https?://[^\\s\\\\]+|/(?!/)[^\\s\\\\]*")) {
                link.removeAttr("href");
            }
        }
        for (Element image : body.select("img")) {
            String id = image.attr("data-media-oid");
            image.removeAttr("data-media-oid");
            if (!id.isEmpty()) {
                SiteMedia.Asset asset = assets.stream()
                        .filter(a -> a.role().equals("body") && id.equals(a.id()))
                        .findFirst()
                        .orElse(null);
                if (asset == null) {
                    image.remove();
                    continue;
                }
                image.attr("src", asset.url());
            } else if (!image.attr("src").matches("data:image/(jpeg|png|webp);base64,[A-Za-z0-9+/=]+")) {
                image.remove();
                continue;
            }
            if (!image.hasClass("cover")) image.removeAttr("class");
            else image.attr("class", "cover");
            if (!image.attr("width").matches("[1-9][0-9]{0,3}")) image.removeAttr("width");
        }
        for (Element table : body.select("table")) {
            table.wrap("<div class='table' tabindex='0' role='region' aria-label='표'></div>");
        }
        return body;
    }

    static final int SIZE = 12;
    private final String root;
    private final Document page;
    private final Element main;

    private final String listQuery;

    SitePage(String root, CmsSiteController.Settings settings) {
        this(root, settings, SIZE);
    }

    SitePage(String root, CmsSiteController.Settings settings, int pageSize) {
        listQuery = pageSize == SIZE ? "?" : "?size=" + pageSize + "&";
        this.root = root;
        page = Document.createShell("");
        page.title("새 소식");
        page.selectFirst("html").attr("lang", "ko");
        page.head().appendElement("meta").attr("charset", "utf-8");
        page.head()
                .appendElement("meta")
                .attr("name", "viewport")
                .attr("content", "width=device-width,initial-scale=1");
        page.head().appendElement("style").appendText("""
                *{box-sizing:border-box}body{margin:0;color:#182d39;background:#fafbf9;font:16px/1.85 system-ui,sans-serif;overflow-wrap:anywhere}
                main{max-width:820px;padding:36px 6% 96px;margin:auto;box-sizing:content-box}
                nav{display:flex;flex-wrap:wrap;gap:14px;overflow-wrap:anywhere;align-items:center;justify-content:space-between;border-bottom:2px solid #1b4447;padding-bottom:16px}
                nav a{text-decoration:none;font-weight:750}a{color:#066c67}
                form{display:flex;gap:8px;margin-top:24px}input,button{font:inherit;padding:6px 12px;border-radius:6px;border:1px solid #839a99}
                input{min-width:0;flex:1}button{color:white;background:#066c67;cursor:pointer}
                h1,h2,h3{line-height:1.37;letter-spacing:-.035em;text-wrap:balance}
                h1{font-size:clamp(27px,5vw,40px);margin:36px 0 10px}
                time,small{color:#576b73;font-size:14px}article{margin-top:28px;border-top:1px solid #d7dfdf;padding-top:20px}
                img{max-width:100%;height:auto;border-radius:8px}pre{white-space:pre-wrap;font:inherit}
                figure{margin:18px 0}figcaption{color:#576b73;font-size:.9em}
                table{border-collapse:collapse;width:100%;table-layout:fixed}td,th{padding:8px;border:1px solid #bfcbcd}
                th{background:#eef4f3}aside,blockquote{margin:16px 0;background:#e8f3ef;border-left:4px solid #107569;padding:16px}
                .story{display:flex;align-items:center;gap:20px;padding:22px 0;border-bottom:1px solid #d7dfdf;text-decoration:none;color:inherit}
                .story img{width:22%;aspect-ratio:4/3;object-fit:cover}.story strong{display:block;font-size:1.2rem}
                .story:hover strong{text-decoration:underline}.story p{margin:4px 0;color:#576b73}
                nav{flex-wrap:wrap;gap:14px}nav a{padding:8px 0;font-size:16px}
                section{margin:40px 0}section h2 a{text-decoration:none}
                .story>div{min-width:0}.table{overflow:auto;max-width:100%}
                .news{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(225px,100%),1fr));gap:16px}
                .news .story{display:block;padding:20px;background:white;border:1px solid #d7dfdf;border-radius:12px}
                .news img{width:100%;margin-bottom:12px}
                summary{cursor:pointer;font-weight:650;padding:16px 0}details{border-bottom:1px solid #d7dfdf}
                :focus-visible{outline:3px solid #146fce;outline-offset:3px}
                """);
        main = page.body().appendElement("main");
        Element nav = main.appendElement("nav").attr("aria-label", "주 메뉴");
        nav.appendElement("a").attr("href", root).text("홈");
        if (settings != null)
            for (String key : List.of("notices", "news", "faq", "pages")) {
                if (settings.section(key) != null)
                    nav.appendElement("a").attr("href", root + "/" + key).text(label(key));
            }
    }

    void navigation(List<SiteNavigation.Link> links) {
        Element nav = main.selectFirst("nav");
        for (SiteNavigation.Link link : links) {
            nav.appendElement("a")
                    .attr("href", root + link.path())
                    .text((link.depth() == 0 ? "" : "↳ ".repeat(link.depth())) + link.label());
        }
    }

    static String label(String section) {
        return switch (section) {
            case "notices" -> "공지사항";
            case "news" -> "뉴스";
            case "faq" -> "자주 묻는 질문";
            default -> "일반 페이지";
        };
    }

    void searchForm(String term) {
        Element form = main.appendElement("form")
                .attr("role", "search")
                .attr("action", root + "/search")
                .attr("method", "get");
        form.appendElement("input")
                .attr("type", "search")
                .attr("name", "q")
                .attr("aria-label", "사이트 검색")
                .attr("placeholder", "제목 또는 요약 검색")
                .attr("maxlength", "100")
                .attr("value", term);
        form.appendElement("button").attr("type", "submit").text("검색");
    }

    ResponseEntity<String> results(
            String term, CmsRoute.Results results, java.util.Map<String, SiteNavigation.Target> targets, int number) {
        title("사이트 검색");
        page.head().appendElement("meta").attr("name", "robots").attr("content", "noindex,follow");
        if (term.isBlank()) {
            main.appendElement("p").text("검색어를 입력하세요.");
            return html(200);
        }
        main.appendElement("p").text("검색 결과 " + results.total() + "건");
        if (results.items().isEmpty()) main.appendElement("p").text("검색 결과가 없습니다.");
        for (CmsRoute.Hit hit : results.items()) {
            SiteNavigation.Target target = targets.get(hit.board() == null ? "pages" : "board:" + hit.board());
            if (target == null) continue;
            Element card = main.appendElement("a")
                    .addClass("story")
                    .attr("href", root + target.path() + UriUtils.encodePath(hit.path(), StandardCharsets.UTF_8))
                    .appendElement("div");
            card.appendElement("small").text(target.name());
            card.appendElement("strong").text(hit.title());
            if (hit.summary() != null) card.appendElement("p").text(hit.summary());
        }
        pagination(
                number, number * SIZE < results.total(), "?q=" + UriUtils.encode(term, StandardCharsets.UTF_8) + "&");
        return html(200);
    }

    static ResponseEntity.BodyBuilder previewResponse(HttpStatus status) {
        return ResponseEntity.status(status)
                .header("Cache-Control", "private, no-store")
                .header("X-Robots-Tag", "noindex, nofollow, noarchive")
                .header("Referrer-Policy", "no-referrer");
    }

    ResponseEntity<String> html(int status) {
        return html(ResponseEntity.status(status).header("Cache-Control", "no-store"));
    }

    private ResponseEntity<String> html(ResponseEntity.BodyBuilder response) {
        return response.header(
                        "Content-Security-Policy",
                        "default-src 'none'; style-src 'unsafe-inline'; img-src 'self' data:; base-uri 'none'; frame-ancestors 'self'")
                .header("Content-Type", "text/html;charset=UTF-8")
                .body(page.outerHtml());
    }

    static ResponseEntity<String> missing(String root) {
        SitePage view = new SitePage(root, null);
        view.title("페이지를 찾을 수 없습니다.");
        return view.html(previewResponse(HttpStatus.NOT_FOUND));
    }

    private void title(String text) {
        page.title(text);
        main.appendElement("h1").text(text);
    }

    private static void date(Element parent, CmsContent.DTO article) {
        Long time = article.getPublishedTime();
        if (time == null) parent.appendElement("small").text("게시일 미상");
        else
            parent.appendElement("time")
                    .attr("datetime", Instant.ofEpochMilli(time).toString())
                    .text(DATE.format(Instant.ofEpochMilli(time)));
    }

    private void article(CmsContent.DTO article, boolean preview) {
        title(article.getCntTitle());
        if (!preview) date(main, article);
        main.appendElement("article").appendChildren(content(article).childNodesCopy());
    }

    ResponseEntity<String> preview(CmsContent.DTO article) {
        page.head().appendElement("meta").attr("name", "robots").attr("content", "noindex,nofollow,noarchive");
        article(article, true);
        return html(previewResponse(HttpStatus.OK));
    }

    private static String fallback(String custom, String basic) {
        return custom == null || custom.isBlank() ? basic == null ? "" : basic.strip() : custom.strip();
    }

    private static String canonical(String configured, String address) {
        try {
            java.net.URI uri = java.net.URI.create(fallback(configured, address));
            if (uri.getHost() != null
                    && uri.getUserInfo() == null
                    && uri.getFragment() == null
                    && ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme())))
                return uri.toASCIIString();
        } catch (IllegalArgumentException invalid) {
            // 이전에 저장한 잘못된 URL도 공개 경로로 복구한다.
        }
        return address;
    }

    private void meta(String key, String text) {
        if (!text.isBlank())
            page.head()
                    .appendElement("meta")
                    .attr(key.startsWith("og:") ? "property" : "name", key)
                    .attr("content", text);
    }

    ResponseEntity<String> detail(String section, CmsContent.DTO article, int number, String origin, String address) {
        article(article, false);
        String title = fallback(article.getSeoTitle(), article.getCntTitle());
        String description = fallback(article.getSeoDescription(), article.getCntSummary());
        String url = canonical(article.getCanonicalUrl(), origin + address);
        page.title(title);
        meta("description", description);
        meta("robots", fallback(article.getRobots(), "index,follow"));
        page.head().appendElement("link").attr("rel", "canonical").attr("href", url);
        meta("og:type", "article");
        meta("og:title", title);
        meta("og:description", description);
        meta("og:url", url);
        assets.stream()
                .filter(asset -> "cover".equals(asset.role()) && asset.id().equals(article.getOgImageMediaOid()))
                .findFirst()
                .ifPresent(asset -> meta("og:image", origin + asset.url()));
        main.appendElement("hr");
        main.appendElement("a")
                .attr(
                        "href",
                        root + "/" + section + listQuery + "page=" + number + "#entry-"
                                + UriUtils.encode(article.getOid(), StandardCharsets.UTF_8))
                .text("← 목록으로");
        return html(200);
    }

    void latest(String section, List<CmsRoute.ResolveResult> rows) {
        if (main.selectFirst("h1") == null) title("새 소식");
        Element block = main.appendElement("section");
        block.appendElement("h2")
                .appendElement("a")
                .attr("href", root + "/" + section)
                .text(label(section) + " →");
        entries(block, section, rows, 1);
    }

    ResponseEntity<String> index(String section, List<CmsRoute.ResolveResult> rows, int number, boolean next) {
        title(label(section));
        entries(main, section, rows, number);
        pagination(number, next, listQuery);
        return html(200);
    }

    private void pagination(int number, boolean next, String prefix) {
        if (number > 1 || next) {
            Element nav = main.appendElement("nav").attr("aria-label", "페이지 이동");
            if (number > 1)
                nav.appendElement("a")
                        .attr("href", prefix + "page=" + (number - 1))
                        .text("이전");
            nav.appendElement("span").text(number + " 페이지");
            if (next)
                nav.appendElement("a")
                        .attr("href", prefix + "page=" + (number + 1))
                        .text("다음");
        }
    }

    private void entries(Element parent, String section, List<CmsRoute.ResolveResult> rows, int number) {
        if (rows.isEmpty()) parent.appendElement("p").text("등록된 글이 없습니다.");
        Element list = parent.appendElement("div").addClass(section);
        Map<String, List<CmsContentMediaRef.DTO>> references = files == null ? Map.of() : files.allowed(rows);
        for (CmsRoute.ResolveResult row : rows) {
            CmsContent.DTO article = row.getContent();
            if (files != null)
                assets = files.assets(
                        article,
                        root + "/" + section
                                + UriUtils.encodePath(row.getRoute().getCntPath(), StandardCharsets.UTF_8),
                        references.getOrDefault(article.getLiveRevOid(), List.of()));
            if ("faq".equals(section)) {
                Element question = list.appendElement("details");
                question.appendElement("summary").text(article.getCntTitle());
                question.appendElement("div").appendChildren(content(article).childNodesCopy());
                continue;
            }
            String url =
                    root + "/" + section + UriUtils.encodePath(row.getRoute().getCntPath(), StandardCharsets.UTF_8);
            Element card = list.appendElement("a")
                    .addClass("story")
                    .attr("id", "entry-" + article.getOid())
                    .attr("href", number == 1 && "?".equals(listQuery) ? url : url + listQuery + "page=" + number);
            // 일반 텍스트에는 인라인 표지가 없다. HTML 이미지와 별도 표지의 기존 검증은 유지한다.
            boolean hasMarkup = "HTML".equals(article.getBodyFormat())
                    && article.getCntBody().contains("<");
            Element cover = hasMarkup || !assets.isEmpty() ? content(article).selectFirst("img.cover") : null;
            if (cover != null) {
                if (cover.attr("src").contains("?revision=")) cover.attr("src", cover.attr("src") + "&variant=thumb");
                card.appendChild(cover);
            }
            Element text = card.appendElement("div");
            date(text, article);
            text.appendElement("strong").text(article.getCntTitle());
            if (article.getCntSummary() != null) text.appendElement("p").text(article.getCntSummary());
        }
    }
}
