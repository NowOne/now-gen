package com.nowone.cm.tree;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.tree.impl.AdminLTEPathNodeService;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class AdminLTEPathNodeServiceTest {

    private final AdminLTEPathNodeService adminLTEPathNodeService = new AdminLTEPathNodeService();

    @Test
    void escapesScriptMarkupAndSpecialCharactersInTitle() {
        CmPathNode node = new CmPathNode("menu", "<script> & \"Title\"", null);

        String html = adminLTEPathNodeService.render(List.of(node), Map.of(), false);

        // 제목을 요소로 해석하지 않으며 다국어 키가 없을 때는 기존 분기를 유지한다.
        assertFalse(html.contains("<script>"));
        assertTrue(html.contains("<span class=\"title\" >&lt;script&gt; &amp; &quot;Title&quot;</span>"));
    }

    @Test
    void escapesQuotesInIconAndTranslationKey() {
        CmPathNode node = new CmPathNode("menu", "Title", null);
        node.setIcon("bi bi-circle\" onmouseover=\"x");
        node.setI18n("menu.\"title");

        String html = adminLTEPathNodeService.render(List.of(node), Map.of(), false);

        // 속성 값 안의 따옴표가 새 속성을 열거나 기존 속성을 닫지 못한다.
        assertFalse(html.contains("onmouseover=\""));
        assertTrue(html.contains("<i class=\"nav-icon bi bi-circle&quot; onmouseover=&quot;x\"></i>"));
        assertTrue(html.contains("data-i18n=\"menu.&quot;title\">Title</span>"));
    }

    @Test
    void rendersFallbackForDisallowedLeafPaths() {
        CmPathNode node = new CmPathNode("menu", "Title", null);

        // 스킴, 외부 주소 및 제어문자나 공백 등이 포함된 경로에는 이동 링크를 생성하지 않는다.
        List<String> paths = List.of(
                "javascript:alert(1)",
                "data:text/plain,x",
                "vbscript:msgbox(1)",
                "//evil.example/x",
                "http://evil.example/x",
                "/adm/test 1",
                "/adm/test\t1",
                "/adm/test\n1",
                "/adm/test\u007F1",
                "/adm/\"test\"",
                "/adm/'test'",
                "/adm/\\test",
                "/adm/<test>",
                "");
        for (String path : paths) {
            node.setPath(path);

            String html = adminLTEPathNodeService.render(List.of(node), Map.of(), false);

            assertTrue(html.contains("<a href=\"#\" class=\"nav-link\">"), () -> "거절할 경로: " + path);
            assertFalse(html.contains("javascript:"));
        }
    }

    @Test
    void usesAndEscapesPathReturnedByGetPath() {
        AdminLTEPathNodeService service = new AdminLTEPathNodeService() {
            @Override
            protected String getPath(String type, String path) {
                return "/adm/resolved?one=1&two=2";
            }
        };
        CmPathNode node = new CmPathNode("menu", "Title", null);
        node.setPath("/adm/original");

        String html = service.render(List.of(node), Map.of(), false);

        // 확장 지점이 돌려준 경로만 출력하고 쿼리 구분자는 HTML 문맥에 맞게 이스케이프한다.
        assertTrue(html.contains("href=\"/adm/resolved?one=1&amp;two=2\""));
        assertFalse(html.contains("/adm/original"));
    }

    @Test
    void preservesNormalMenuAndNestedChildren() {
        CmPathNode parent = new CmPathNode("menu", "Parent", null);
        parent.setPath("/adm/parent");
        parent.setIcon("bi bi-folder");
        parent.setI18n("menu.parent");
        CmPathNode child = new CmPathNode("child", "Child", "menu");
        child.setPath("/adm/test1");
        CmPathNode childWithoutPath = new CmPathNode("disabled", "No path", "menu");
        parent.addChild(child);
        parent.addChild(childWithoutPath);

        String html = adminLTEPathNodeService.render(List.of(parent), Map.of(), false);

        // 부모와 두 자식의 li, 부모/경로 없는 자식의 대체 링크, 정상 리프의 href를 확인한다.
        long itemCount = Pattern.compile("<li class=\"nav-item\">")
                .matcher(html)
                .results()
                .count();
        assertEquals(3, itemCount);
        assertEquals(2, Pattern.compile("href=\"#\"").matcher(html).results().count());
        assertTrue(html.contains("<ul class=\"nav nav-treeview ps-3\">\n<li class=\"nav-item\">"));
        assertTrue(html.contains("<a href=\"/adm/test1\" class=\"page-push-link nav-link\">"));
        assertFalse(html.contains("/adm/parent"));
        assertTrue(html.contains("<i class=\"nav-icon bi bi-folder\"></i>"));
        assertTrue(html.contains("<i class=\"nav-icon bi bi-circle\"></i>"));
        assertTrue(html.contains("<span class=\"title\" data-i18n=\"menu.parent\">Parent</span>"));
        assertTrue(html.contains("<span class=\"title\" >No path</span>"));
    }
}
