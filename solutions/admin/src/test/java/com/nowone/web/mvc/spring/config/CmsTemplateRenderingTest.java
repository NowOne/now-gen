package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** 서버 카탈로그의 화면 계약을 확인한다. 실제 렌더링과 DOM ID는 a2ui-e2e.cjs에서 대조한다. */
class CmsTemplateRenderingTest {
    /** CMS 전체 메뉴를 열 때 게시판·분류 트리와 콘텐츠 모달 등 필수 위젯이 한 번씩 정의되어야 한다. */
    @Test
    void cmsPages_shouldDeclareGridTreeAndCompoundWidgets() throws Exception {
        Path root = Path.of("").toAbsolutePath();
        Path catalog = Path.of("ui/catalog/a2ui-admin.catalog.json");
        while (root != null && !Files.exists(root.resolve(catalog))) root = root.getParent();
        assertNotNull(root);
        JsonNode pages =
                new JsonMapper().readTree(root.resolve(catalog).toFile()).required("pages");
        List<String> routes = List.of(
                "content",
                "board",
                "taxon",
                "content-board",
                "content-taxon",
                "content-media-ref",
                "content-pub-event",
                "content-review",
                "content-revision",
                "preview-token",
                "route",
                "webhook",
                "webhook-event");
        for (String route : routes) {
            JsonNode widgets = pages.required("cms-" + route).required("widgets");
            Set<String> ids = new HashSet<>();
            for (JsonNode widget : widgets) {
                assertTrue(ids.add(widget.required("id").asString()), route);
            }
            assertEquals(widgets.size(), ids.size(), route);
            String type = List.of("board", "taxon").contains(route) ? "Tree" : "Grid";
            StringBuilder entity = new StringBuilder("Cms");
            for (String word : route.split("-")) {
                entity.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
            if (route.equals("content-taxon")) {
                assertTrue(ids.containsAll(Set.of(
                        "SimpleTree_CmsTaxon",
                        "Grid_CmsContent",
                        "GridModal_CmsContentTaxon",
                        "GridModal_CmsContentRevision",
                        "GridModal_CmsContentReview")));
            } else {
                assertTrue(ids.contains(type + "_" + entity), route);
            }
            if (route.equals("content-board")) assertTrue(ids.contains("SimpleTree_CmsBoard"));
        }
    }
}
