package com.nowone.cm.a2ui.impl;

import com.nowone.cm.a2ui.A2uiPageException;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

/** 카탈로그에서 직접 발행한 페이지 스키마의 구조 제약과 조회 관계를 검증한다. */
final class A2uiIndependentPage {
    private A2uiIndependentPage() {}

    private static void check(String path, boolean valid) {
        if (!valid) throw A2uiPageException.invalid(path);
    }

    /** JSON Schema의 문자 수 제한은 UTF-16 코드 단위 대신 유니코드 코드 포인트를 센다. */
    static int textLength(String text) {
        return text.codePointCount(0, text.length());
    }

    static boolean supportsSearch(JsonNode entry, JsonNode fields, String field) {
        return fields.path(field).path("searchable").asBoolean(false)
                && entry.path("searchable").valueStream().anyMatch(key -> field.equals(key.asString()));
    }

    /** 등록된 업무 관계에 한해 표시 열 밖의 연결 키로 조회할 수 있다. */
    private static boolean registeredBinding(JsonNode catalog, JsonNode parent, JsonNode item, JsonNode mapping) {
        return catalog.path("relations")
                .valueStream()
                .anyMatch(relation -> relation.get("source").equals(parent.get("dataSource"))
                        && relation.get("target").equals(item.get("dataSource"))
                        && relation.get("binding").equals(mapping));
    }

    static void validate(JsonNode catalog, String source, JsonNode spec) {
        checkSchema(catalog.get("pageSchema"), spec, "$");
        JsonNode schema = catalog.at("/pageSchema/properties/widgets/items");
        JsonNode rules = schema.get("x-now-rules");
        JsonNode legacy = schema.get("x-now-legacy-binding");
        java.util.Map<String, JsonNode> ids = new java.util.HashMap<>();
        int index = 0;
        for (JsonNode widget : spec.get("widgets")) {
            String path = "$.widgets[" + index++ + "]";
            JsonNode entry =
                    catalog.get("dataSources").get(widget.get("dataSource").asString());
            check(path + ".dataSource", entry != null);
            if (ids.isEmpty())
                check(path + ".dataSource", entry.get("source").asString().equals(source));
            JsonNode fields = catalog.path("entities")
                    .path(entry.get("entity").asString())
                    .path("fields");
            String component = widget.get("component").asString();
            JsonNode rule = rules.get(component);
            if (rule.path("hierarchical").asBoolean(false))
                check(path + ".component", entry.path("hierarchical").asBoolean(false));
            for (JsonNode key : rule.path("excluded")) check(path + "." + key.asString(), !widget.has(key.asString()));
            boolean sameRecord = rule.path("sameRecord").asBoolean(false);
            if (sameRecord) check(path + ".binding", widget.has("binding"));
            if (rule.path("searchForm").asBoolean(false)) {
                Set<String> used = new HashSet<>();
                for (JsonNode child : spec.get("widgets")) {
                    JsonNode binding = child.path("binding");
                    if (!widget.get("id").equals(binding.get("source"))) continue;
                    for (JsonNode key : binding.path("filter")) used.add(key.asString());
                }
                for (JsonNode key : widget.get("columns")) {
                    check(
                            path + ".columns",
                            supportsSearch(entry, fields, key.asString()) && used.contains(key.asString()));
                }
            }
            if (widget.has("bindDepartment")) {
                JsonNode parent = ids.get(widget.get("bindDepartment").asString());
                check(
                        path + ".bindDepartment",
                        legacy.get("format").equals(spec.get("format"))
                                && !widget.has("binding")
                                && parent != null
                                && legacy.get("parents").valueStream().anyMatch(parent.get("component")::equals)
                                && legacy.get("to").equals(widget.get("dataSource"))
                                && legacy.get("from").equals(parent.get("dataSource")));
            }
            if (widget.has("binding")) {
                JsonNode binding = widget.get("binding");
                JsonNode parent = ids.get(binding.get("source").asString());
                check(path + ".binding.source", parent != null);
                JsonNode filter = binding.get("filter");
                String parentType = parent.get("component").asString();
                check(
                        path + ".binding.source",
                        rule.get("parents").valueStream().anyMatch(parent.get("component")::equals));
                boolean form = rules.get(parentType).path("searchForm").asBoolean(false);
                boolean registered = !form && registeredBinding(catalog, parent, widget, filter);
                if (sameRecord)
                    check(
                            path + ".binding",
                            parent.get("dataSource").equals(widget.get("dataSource"))
                                    && filter.size() == 1
                                    && "oid".equals(filter.path("oid").asString("")));
                for (String column : filter.propertyNames()) {
                    JsonNode key = filter.get(column);
                    check(
                            path + ".binding.filter",
                            supportsSearch(entry, fields, column)
                                    && (registered
                                            || (!form && "oid".equals(key.asString()))
                                            || parent.get("columns")
                                                    .valueStream()
                                                    .anyMatch(key::equals)));
                }
            }
            check(path + ".id", ids.put(widget.get("id").asString(), widget) == null);
            if (widget.has("flow")) {
                check(
                        path + ".flow",
                        schema.at("/properties/flow/x-now-sequences")
                                .valueStream()
                                .anyMatch(widget.get("flow")::equals));
            }
            for (String key : Set.of("filter", "highlight")) {
                if ("filter".equals(key) && widget.path(key).path("inputOnly").asBoolean(false)) {
                    check(
                            path + ".filter.field",
                            fields.path(widget.get(key).get("field").asString())
                                    .path("display")
                                    .asBoolean(false));
                    continue;
                }
                if (widget.has(key))
                    check(
                            path + "." + key + ".field",
                            widget.get("columns")
                                    .valueStream()
                                    .anyMatch(widget.get(key).get("field")::equals));
            }
            if (widget.has("filter")) {
                JsonNode filter = widget.get("filter");
                check(
                        path + ".filter.minLength",
                        filter.get("minLength").asInt()
                                <= filter.get("maxLength").asInt());
                check(
                        path + ".filter.field",
                        supportsSearch(entry, fields, filter.get("field").asString()));
            }
            for (JsonNode key : widget.get("columns"))
                check(
                        path + ".columns",
                        fields.path(key.asString()).path("display").asBoolean(false));
        }
    }

    /** 원본 검증을 통과한 구형 부서 연결도 생성 문서의 조회 비교에 포함한다. */
    private static JsonNode effectiveBinding(JsonNode item) {
        if (!item.has("bindDepartment")) return item.path("binding");
        ObjectNode binding = JsonNodeFactory.instance.objectNode();
        binding.put("source", item.get("bindDepartment").asString());
        binding.put("event", "selectionChanged");
        binding.put("clearOnEmpty", true);
        binding.putObject("filter").put("groupOid", "oid");
        return binding;
    }

    /** validate에서 선행 참조와 필드 타입을 검사한 뒤 생성 문서에만 추가로 적용한다. */
    static void checkFlow(JsonNode catalog, JsonNode spec) {
        java.util.Map<String, JsonNode> ids = new java.util.HashMap<>();
        Set<JsonNode> requests = new HashSet<>();
        JsonNode rules = catalog.at("/pageSchema/properties/widgets/items/x-now-rules");
        int index = 0;
        JsonNode queryRule = catalog.at("/pageSchema/properties/widgets/items/x-now-query");
        for (JsonNode item : spec.get("widgets")) {
            String path = "$.widgets[" + index++ + "]";
            String key = item.get("dataSource").asString();
            JsonNode binding = effectiveBinding(item);
            JsonNode mapping = binding.path("filter");
            JsonNode parent = ids.get(binding.path("source").asString(""));
            JsonNode rule = rules.get(item.get("component").asString());
            if (parent != null) {
                boolean form = rules.get(parent.get("component").asString())
                        .path("searchForm")
                        .asBoolean(false);
                if (parent.get("dataSource").equals(item.get("dataSource"))) {
                    for (String column : mapping.propertyNames()) {
                        check(
                                path + ".binding.filter",
                                (form || column.equals("oid"))
                                        && column.equals(mapping.get(column).asString()));
                    }
                } else {
                    check(
                            path + ".dataSource",
                            !form && !rule.path("sameRecord").asBoolean(false));
                    check(path + ".binding.filter", registeredBinding(catalog, parent, item, mapping));
                }
            }
            String field = item.path("filter").path("field").asString("");
            check(path + ".filter.field", !mapping.has(field));
            for (String fixed :
                    catalog.path("dataSources").path(key).path("fixedFilters").propertyNames()) {
                check(path + ".filter", !field.equals(fixed) && !mapping.has(fixed));
            }
            if (rule.path("queryList").asBoolean(false)) {
                check(path, requests.add(queryKey(queryRule, item, binding)));
            }
            ids.put(item.get("id").asString(), item);
        }
    }

    /** 표시 전용 옵션을 제외하고 브라우저와 같은 카탈로그 기준으로 조회를 비교한다. */
    private static ObjectNode queryKey(JsonNode rule, JsonNode item, JsonNode binding) {
        ObjectNode query = JsonNodeFactory.instance.objectNode();
        JsonNode defaults = rule.get("defaults");
        for (JsonNode property : rule.get("properties")) {
            String key = property.asString();
            JsonNode value = "binding".equals(key) ? binding : item.path(key);
            JsonNode fallback = defaults.path(key);
            if (value.isMissingNode()) {
                if (!fallback.isMissingNode() && !fallback.isObject()) query.set(key, fallback);
            } else if (fallback instanceof ObjectNode options) {
                ObjectNode merged = options.deepCopy();
                for (String name : value.propertyNames()) merged.set(name, value.get(name));
                query.set(key, merged);
            } else {
                query.set(key, value);
            }
        }
        return query;
    }

    private static void checkSchema(JsonNode schema, JsonNode value, String path) {
        if (schema.has("const")) {
            check(path, schema.get("const").equals(value));
            return;
        }
        if (schema.has("enum")) {
            check(path, schema.get("enum").valueStream().anyMatch(value::equals));
            return;
        }
        switch (schema.path("type").asString("")) {
            case "object" -> {
                check(
                        path,
                        value.isObject()
                                && value.size() >= schema.path("minProperties").asInt(0));
                JsonNode props = schema.get("properties");
                for (JsonNode name : schema.get("required"))
                    check(path + "." + name.asString(), value.has(name.asString()));
                for (String name : value.propertyNames()) {
                    check(path, props.has(name));
                    checkSchema(props.get(name), value.get(name), path + "." + name);
                }
            }
            case "array" -> {
                check(
                        path,
                        value.isArray()
                                && value.size() >= schema.get("minItems").asInt()
                                && value.size() <= schema.get("maxItems").asInt());
                Set<JsonNode> seen = new HashSet<>();
                int index = 0;
                for (JsonNode item : value) {
                    String at = path + "[" + index++ + "]";
                    if (schema.path("uniqueItems").asBoolean(false)) check(at, seen.add(item));
                    checkSchema(schema.get("items"), item, at);
                }
            }
            case "integer" ->
                check(
                        path,
                        value.isIntegralNumber()
                                && value.canConvertToInt()
                                && value.asInt() >= schema.get("minimum").asInt()
                                && value.asInt() <= schema.get("maximum").asInt());
            case "string" -> {
                String pattern = schema.get("pattern").asString();
                // JavaScript와 동일하게 마지막 개행 앞에서 식별자 패턴이 끝나지 않도록 한다.
                if (pattern.endsWith("$")) pattern = pattern.substring(0, pattern.length() - 1) + "\\z";
                check(path, value.isString());
                int length = textLength(value.asString());
                check(
                        path,
                        length >= schema.get("minLength").asInt()
                                && length <= schema.get("maxLength").asInt()
                                && Pattern.compile(pattern, Pattern.UNICODE_CHARACTER_CLASS)
                                        .matcher(value.asString())
                                        .find());
            }
            case "boolean" -> check(path, value.isBoolean());
            default -> check(path, false);
        }
    }
}
