package com.nowone.web.chat;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.*;

/** 신뢰하는 빈의 표시 정의만 A2UI로 전송한다. 메시지 본문은 데이터 바인딩으로 분리한다. */
public record ChatCardView(String type, int version, String label, List<Choice> choices) {
    public record Choice(String label, String value) {}

    @JsonProperty("surface")
    public Map<String, Object> surface() {
        List<Map<String, Object>> nodes = new ArrayList<>();
        List<String> children = new ArrayList<>(List.of("question"));
        nodes.add(Map.of("id", "question", "component", "Text", "text", Map.of("@path", "/body")));
        for (Choice choice : choices) {
            String id = "choice" + children.size();
            children.add(id);
            nodes.add(Map.of(
                    "id",
                    id,
                    "component",
                    "Button",
                    "label",
                    choice.label(),
                    "action",
                    Map.of("name", "APPROVAL".equals(type) ? "decide" : "respond", "value", choice.value())));
        }
        nodes.addFirst(Map.of("id", "root", "component", "Column", "children", children));
        return Map.of(
                "version",
                "1.0",
                "createSurface",
                Map.of(
                        "surfaceId",
                        type + "-" + version,
                        "catalogId",
                        "urn:nowone:a2ui:chat:1.0",
                        "components",
                        nodes));
    }
}
