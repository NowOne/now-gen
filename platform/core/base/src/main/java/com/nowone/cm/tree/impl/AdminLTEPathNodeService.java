package com.nowone.cm.tree.impl;

import com.nowone.cm.tree.AbstractPathNodeService;
import com.nowone.cm.tree.CmPathNode;
import com.nowone.cm.tree.PathNode;
import com.nowone.cm.util.HtmlEscapeUtil;
import java.util.List;
import java.util.Map;

public class AdminLTEPathNodeService extends AbstractPathNodeService {

    @Override
    public String render(List<? extends PathNode> treeList, Map<String, String> params, boolean isFlat) {

        if (isFlat) {
            return renderAdminLte(flatToTreeList(treeList), params, 0);
        } else {
            return renderAdminLte(treeList, params, 0);
        }
    }

    protected String getIcon(String type, String icon) {
        return icon != null ? icon : "bi bi-circle";
    }

    protected String getPath(String type, String path) {
        return path;
    }

    /**
     * 메뉴 링크 허용 정책의 확장 지점이다. 단일 슬래시로 시작하는 내부 경로만 허용한다.
     *
     * @param path 렌더링할 메뉴 경로
     * @return 허용된 원본 경로 또는 대체 링크 {@code #}
     */
    protected String safeHref(String path) {
        if (path == null || !path.startsWith("/") || path.startsWith("//")) {
            return "#";
        }

        for (int i = 0; i < path.length(); i++) {
            char ch = path.charAt(i);
            if (ch < 0x20
                    || ch == 0x7F
                    || Character.isWhitespace(ch)
                    || Character.isSpaceChar(ch)
                    || ch == '"'
                    || ch == '\''
                    || ch == '\\'
                    || ch == '<'
                    || ch == '>') {
                return "#";
            }
        }
        return path;
    }

    protected String renderAdminLte(List<? extends PathNode> treeList, Map<String, String> params, int level) {
        if (treeList == null || treeList.isEmpty()) {
            return "";
        }

        StringBuilder html = new StringBuilder();

        for (int i = 0; i < treeList.size(); i++) {
            CmPathNode cNode = (CmPathNode) treeList.get(i);
            /*
            if(level == 0 && i == 0) {
            	// 첫노드 open
            	html.append("<li class=\"nav-item menu-open\">\n");
            } else {
            	html.append("<li class=\"nav-item\">\n");
            }
            */

            html.append("<li class=\"nav-item\">\n");

            String path = getPath("adminLTE", cNode.getPath());
            String href = cNode.getChildren().isEmpty() && path != null ? safeHref(path) : "#";
            if ("#".equals(href)) {
                html.append("  <a href=\"#\" class=\"nav-link\">\n");
            } else {
                // 따옴표로 감싼 href에서는 경로 구분자인 슬래시를 기존 출력 그대로 유지한다.
                String escapedHref = HtmlEscapeUtil.escapeAttribute(href).replace("&#47;", "/");
                html.append("  <a href=\"" + escapedHref + "\" class=\"page-push-link nav-link\">\n");
            }

            String icon = getIcon("adminLTE", cNode.getIcon());
            html.append("    <i class=\"nav-icon " + HtmlEscapeUtil.escapeAttribute(icon) + "\"></i>\n");
            html.append("    <p>");

            String title = HtmlEscapeUtil.escapeText(cNode.getTitle());
            if (cNode.getI18n() != null) {
                String i18n = HtmlEscapeUtil.escapeAttribute(cNode.getI18n());
                html.append("       <span class=\"title\" data-i18n=\"" + i18n + "\">" + title + "</span>");
            } else {
                html.append("       <span class=\"title\" >" + title + "</span>");
            }

            if (!cNode.getChildren().isEmpty()) {
                html.append(" <i class=\"nav-arrow bi bi-chevron-right\"></i>");
            }

            html.append("</p>\n");
            html.append("  </a>\n");

            if (!cNode.getChildren().isEmpty()) {
                html.append("  <ul class=\"nav nav-treeview ps-3\">\n");
                html.append(renderAdminLte(cNode.getChildren(), params, level + 1)); // 재귀 호출
                html.append("  </ul>\n");
            }

            html.append("</li>\n");
        }

        return html.toString();
    }
}
