package com.nowone.cm.a2ui.impl;

import com.nowone.cm.a2ui.A2uiPageCatalog;
import com.nowone.cm.a2ui.A2uiPageException;
import com.nowone.cm.a2ui.A2uiPageException.Reason;
import com.nowone.cm.a2ui.A2uiPageValidator;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/** 내장 카탈로그를 기준으로 원본 화면의 업무 연결과 표시 옵션을 저장 전에 검사한다. */
public final class DefaultA2uiPageCatalog implements A2uiPageCatalog {
    private final JsonNode catalog;

    public DefaultA2uiPageCatalog(ObjectMapper objectMapper, InputStream input) throws IOException {
        catalog = objectMapper.readTree(input);
    }

    private static void require(boolean condition) {
        if (!condition) throw new A2uiPageException(Reason.INVALID);
    }

    @Override
    public String sourcePath(String source) {
        require(source != null && catalog.path("pages").has(source));
        return "index".equals(source) ? "/adm" : "/adm/" + source;
    }

    /** 권한이 있는 원본과 조회 작업에 한해 표시용 필드 정보만 전달한다. */
    @Override
    public JsonNode available(Predicate<String> menu, Predicate<String> graphql) {
        ObjectNode result = tools.jackson.databind.node.JsonNodeFactory.instance.objectNode();
        result.putObject("permissions")
                .put("canPublish", menu.test("/adm/am-menu"))
                .put("mode", "readOnly");
        ObjectNode sources = result.putObject("dataSources");
        ObjectNode entities = result.putObject("entities");
        Set<String> searchable = new HashSet<>();
        boolean hierarchical = false;
        JsonNode all = catalog.get("dataSources");
        for (String key : all.propertyNames()) {
            JsonNode entry = all.get(key);
            if (!menu.test(sourcePath(entry.get("source").asString()))
                    || !graphql.test(entry.get("access").asString())) continue;
            String entity = entry.get("entity").asString();
            sources.set(key, entry.deepCopy());
            hierarchical |= entry.path("hierarchical").asBoolean(false);
            JsonNode fields = catalog.path("entities").path(entity).get("fields");
            entities.putObject(entity).set("fields", fields.deepCopy());
            for (String field : fields.propertyNames()) {
                if (A2uiIndependentPage.supportsSearch(entry, fields, field)) searchable.add(field);
            }
        }
        ObjectNode runtime = (ObjectNode) catalog.get("runtime").deepCopy();
        ObjectNode widgets = (ObjectNode) runtime.get("widgets");
        for (String id : Set.copyOf(widgets.propertyNames())) {
            if (sources.isEmpty() || !supported(id) || ("A2TreeUI".equals(id) && !hierarchical)) widgets.remove(id);
        }
        if (widgets.isEmpty()) runtime.remove("designTokens");
        result.set("runtime", runtime);
        JsonNode schema = scopedSchema(sources, searchable);
        ObjectNode item = (ObjectNode) schema.at("/properties/widgets/items");
        ObjectNode rules = (ObjectNode) item.get("x-now-rules");
        Set<String> visible = new HashSet<>(widgets.propertyNames());
        // 기존 독립 조회 실행기의 상세 보기는 브라우저에서 지원 여부를 다시 판단한다.
        if (!sources.isEmpty()) visible.add("A2ViewUI");
        rules.retain(visible);
        retainIds(item.at("/properties/component/enum"), visible);
        for (JsonNode rule : rules) retainIds(rule.path("parents"), visible);
        retainIds(item.at("/x-now-legacy-binding/parents"), visible);
        result.set("pageSchema", schema);
        addGenerationMetadata(result, sources, hierarchical);
        return result;
    }

    private static void retainIds(JsonNode values, Set<String> visible) {
        if (values instanceof ArrayNode array) {
            for (int index = array.size() - 1; index >= 0; index--) {
                if (!visible.contains(array.get(index).asString())) array.remove(index);
            }
        }
    }

    private boolean supported(String id) {
        JsonNode runtime = catalog.path("runtime");
        JsonNode entry = runtime.path("widgets").path(id);
        return "1.0".equals(runtime.path("version").asString(""))
                && "1.0".equals(entry.path("version").asString(""))
                && entry.path("enabled").asBoolean(true);
    }

    private JsonNode scopedSchema(ObjectNode sources, Set<String> searchable) {
        JsonNode schema = catalog.get("pageSchema").deepCopy();
        ObjectNode widget = (ObjectNode) schema.at("/properties/widgets/items");
        ObjectNode properties = (ObjectNode) widget.get("properties");
        ObjectNode filters = (ObjectNode) properties.at("/binding/properties/filter/properties");
        filters.retain(searchable);
        JsonNode legacy = widget.get("x-now-legacy-binding");
        if (!sources.has(legacy.get("from").asString())
                || !sources.has(legacy.get("to").asString())) {
            widget.remove("x-now-legacy-binding");
            properties.remove("bindDepartment");
        }
        return schema;
    }

    private void addGenerationMetadata(ObjectNode result, ObjectNode sources, boolean hierarchical) {
        ArrayNode relations = result.putArray("relations");
        for (JsonNode relation : catalog.path("relations")) {
            if (sources.has(relation.get("source").asString())
                    && sources.has(relation.get("target").asString())) {
                relations.add(relation.deepCopy());
            }
        }
        ArrayNode patterns = result.putArray("patterns");
        for (JsonNode pattern : catalog.path("patterns")) {
            if (sources.size() < pattern.path("repeat").path("min").asInt(1)) continue;
            if (sources.isEmpty() || (pattern.path("hierarchical").asBoolean(false) && !hierarchical)) continue;
            if (pattern.path("relation").asBoolean(false) && !supportsLinkedPattern(sources, relations, pattern))
                continue;
            if (pattern.path("components")
                    .valueStream()
                    .anyMatch(id -> !result.at("/pageSchema/properties/widgets/items/x-now-rules")
                            .has(id.asString()))) continue;
            patterns.add(pattern.deepCopy());
        }
    }

    private static boolean supportsLinkedPattern(JsonNode sources, JsonNode relations, JsonNode pattern) {
        boolean tree = pattern.path("hierarchical").asBoolean(false);
        boolean chain = pattern.path("chain").asBoolean(false);
        for (JsonNode first : relations) {
            String source = first.get("source").asString();
            // 일반 목록은 계층 원본도 사용할 수 있다.
            if (tree && !sources.get(source).path("hierarchical").asBoolean(false)) continue;
            if (!chain) return true;
            for (JsonNode second : relations) {
                if (first.get("target").equals(second.get("source"))
                        && !first.get("source").equals(second.get("target"))) return true;
            }
        }
        return false;
    }

    private static void keys(JsonNode node, String... allowed) {
        require(node.isObject() && Set.of(allowed).containsAll(node.propertyNames()));
    }

    private static Set<String> ids(JsonNode array) {
        require(array.isArray());
        Set<String> result = new HashSet<>();
        for (JsonNode id : array) require(id.isString() && result.add(id.asString()));
        return result;
    }

    @Override
    public boolean permits(String source, JsonNode spec, Predicate<String> menu, Predicate<String> graphql) {
        if (!catalog.get("pages").has(source) || !menu.test(sourcePath(source))) return false;
        if (!spec.has("format")) return true;
        if (!spec.path("widgets").isArray()) return false;
        for (JsonNode widget : spec.path("widgets")) {
            JsonNode entry =
                    catalog.path("dataSources").path(widget.path("dataSource").asString(""));
            if (entry.isMissingNode()) return false;
            if (!menu.test(sourcePath(entry.get("source").asString()))
                    || !graphql.test(entry.get("access").asString())) return false;
        }
        return true;
    }

    @Override
    public void validateGenerated(String source, JsonNode spec) {
        validate(source, spec);
        if (spec.has("format")) A2uiIndependentPage.checkFlow(catalog, spec);
    }

    @Override
    public void validate(String source, JsonNode spec) {
        sourcePath(source);
        if (!A2uiPageValidator.hasTitle(spec)) throw A2uiPageException.invalid("$.title");
        if (!spec.has("format")) {
            for (JsonNode widget : spec.path("widgets")) {
                String id = widget.path("component").asString("");
                if (Set.of("A2TreeUI", "A2GridUI", "A2ModalUI", "A2FormUI").contains(id) && !supported(id)) {
                    throw A2uiPageException.invalid("$.runtime.widgets." + id);
                }
            }
        }
        if (spec.has("format")) {
            A2uiIndependentPage.validate(catalog, source, spec);
            for (JsonNode widget : spec.path("widgets")) {
                String id = widget.get("component").asString();
                if (!"A2ViewUI".equals(id) && !supported(id)) {
                    throw A2uiPageException.invalid("$.runtime.widgets." + id);
                }
            }
            return;
        }
        JsonNode original = catalog.path("pages").path(source);
        keys(spec, "title", "layout", "widgets", "body", "operation", "operations", "surface");
        JsonNode title = spec.path("title");
        require(A2uiIndependentPage.textLength(title.asString()) <= 256);
        for (String key : Set.of("operation", "operations")) {
            require(!spec.has(key) || spec.get(key).equals(original.get(key)));
        }
        JsonNode layout = spec.path("layout");
        JsonNode baseline = original.get("layout");
        keys(layout, "layout", "primary", "list", "grid", "dialogs");
        JsonNode schema = catalog.path("layouts").path(layout.path("layout").asString(""));
        require(!schema.isMissingNode());
        Set<String> body = new HashSet<>();
        Map<String, JsonNode> remaining = new HashMap<>();
        for (JsonNode widget : original.get("widgets"))
            remaining.put(widget.get("id").asString(), widget);
        for (String slot : Set.of("primary", "list", "grid")) {
            require(Objects.equals(layout.get(slot), baseline.get(slot)));
            require(schema.get("properties").has(slot) == layout.has(slot));
            if (!layout.has(slot)) continue;
            String id = layout.get(slot).asString();
            body.add(id);
            JsonNode property = schema.get("properties").get(slot);
            JsonNode kinds = property.get("x-now-kinds");
            require(kinds == null
                    || ids(kinds).contains(remaining.get(id).get("kind").asString()));
            JsonNode type = property.get("x-now-component");
            require(type == null || type.equals(remaining.get(id).get("component")));
        }
        Set<String> dialogs = layout.has("dialogs") ? ids(layout.get("dialogs")) : Set.of();
        require(dialogs.equals(ids(baseline.get("dialogs"))));
        if (spec.has("body")) {
            JsonNode custom = spec.get("body");
            keys(custom, "component", "children");
            require(Set.of("Row", "Column").contains(custom.path("component").asString("")));
            require(ids(custom.path("children")).equals(body));
        }
        require(spec.path("widgets").isArray());
        for (JsonNode item : spec.get("widgets")) {
            JsonNode expected = remaining.remove(item.path("id").asString(""));
            require(expected != null);
            for (String key : Set.of("component", "kind", "entity", "binding")) {
                require(Objects.equals(expected.get(key), item.get(key)));
            }
            JsonNode properties = catalog.get("components")
                    .get(expected.get("component").asString())
                    .get("properties");
            for (String key : item.propertyNames()) {
                if (!expected.has(key)) validateOption(properties.path(key), item.get(key));
            }
        }
        require(remaining.isEmpty());
        if (spec.has("surface")) validateSurface(source, spec, original);
    }

    /** 공식 Express가 만든 1.0 표본과 동일한 트리만 보존한다. 동작과 데이터 연결은 원본에서 가져온다. */
    private void validateSurface(String source, JsonNode spec, JsonNode original) {
        require(spec.has("body"));
        ObjectNode expected = tools.jackson.databind.node.JsonNodeFactory.instance.objectNode();
        expected.put("version", "1.0");
        ObjectNode create = expected.putObject("createSurface");
        create.put("surfaceId", source);
        create.set("catalogId", catalog.path("catalogId"));
        ArrayNode nodes = create.putArray("components");
        ArrayNode children =
                nodes.addObject().put("id", "root").put("component", "Column").putArray("children");
        children.add("title").add("body");
        for (JsonNode dialog : original.at("/layout/dialogs")) children.add(dialog);
        nodes.addObject()
                .put("id", "title")
                .put("component", "Text")
                .putObject("text")
                .put("@path", "/title");
        ObjectNode layout = ((ObjectNode) spec.get("body")).deepCopy();
        nodes.add(layout.put("id", "body"));
        for (JsonNode widget : original.path("widgets")) {
            ObjectNode node = nodes.addObject();
            for (String key : Set.of("id", "component", "kind", "entity")) node.set(key, widget.path(key));
        }
        require(expected.equals(spec.get("surface")));
    }

    private static void validateOption(JsonNode schema, JsonNode value) {
        switch (schema.path("type").asString("")) {
            case "boolean" -> require(value.isBoolean());
            case "integer" ->
                require(value.isIntegralNumber()
                        && value.canConvertToInt()
                        && value.asInt() >= schema.get("minimum").asInt()
                        && value.asInt() <= schema.get("maximum").asInt());
            case "string" -> {
                require(A2uiPageValidator.hasContent(value)
                        && A2uiIndependentPage.textLength(value.asString())
                                <= schema.path("maxLength").asInt(256));
                if (schema.has("enum")) require(ids(schema.get("enum")).contains(value.asString()));
            }
            default -> require(false);
        }
    }
}
