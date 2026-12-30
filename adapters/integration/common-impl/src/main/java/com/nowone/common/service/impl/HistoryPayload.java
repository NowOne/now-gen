package com.nowone.common.service.impl;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.nowone.cm.constant.FieldGrade;
import com.nowone.cm.util.json.JsonUtil;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** 원본 DTO를 변경하지 않고 기록용 사본에서만 제한 필드와 기록 수준을 적용한다. */
record HistoryPayload(String before, String after, String summary) {
    enum Level {
        NONE,
        SUMMARY,
        SNAPSHOT,
        DIFF,
        HYBRID
    }

    static HistoryPayload capture(Level level, String action, Object previous, Object current) {
        if (level == Level.SUMMARY) return new HistoryPayload(null, null, action + " SUMMARY 복원 불가");
        JsonElement before = json(previous);
        JsonElement after = json(current);
        boolean restricted = redact(before) | redact(after);
        if (restricted) return new HistoryPayload(null, text(after), action + " 제한 필드 제외, 복원 불가");
        if (level == Level.SNAPSHOT) return new HistoryPayload(text(before), text(after), action);
        JsonObject changes = diff(before, after);
        if (level == Level.DIFF) return new HistoryPayload(null, changes.toString(), action + " DIFF 복원 불가");
        return new HistoryPayload(text(before), text(after), action + " HYBRID 변경 필드 " + changes.size());
    }

    private static JsonElement json(Object value) {
        return value == null ? null : JsonParser.parseString(JsonUtil.objectToString(value));
    }

    private static String text(JsonElement value) {
        return value == null ? null : value.toString();
    }

    private static boolean redact(JsonElement value) {
        boolean restricted = false;
        if (value == null) return false;
        if (value.isJsonArray()) {
            for (JsonElement child : value.getAsJsonArray()) restricted |= redact(child);
        } else if (value.isJsonObject()) {
            JsonElement metaType = value.getAsJsonObject().get("metaType");
            if (metaType != null && metaType.isJsonPrimitive() && "PERSON_OID".equals(metaType.getAsString())) {
                value.getAsJsonObject().remove("metaValue");
                value.getAsJsonObject().remove("metaName");
                restricted = true;
            }
            Iterator<Map.Entry<String, JsonElement>> entries =
                    value.getAsJsonObject().entrySet().iterator();
            while (entries.hasNext()) {
                Map.Entry<String, JsonElement> entry = entries.next();
                if (!FieldGrade.of(entry.getKey()).allows(FieldGrade.Channel.HISTORY)) {
                    restricted |= !entry.getValue().isJsonNull();
                    entries.remove();
                } else {
                    restricted |= redact(entry.getValue());
                }
            }
        }
        return restricted;
    }

    private static JsonObject diff(JsonElement before, JsonElement after) {
        JsonObject result = new JsonObject();
        JsonObject left = fields(before);
        JsonObject right = fields(after);
        Set<String> keys = new java.util.TreeSet<>(left.keySet());
        keys.addAll(right.keySet());
        for (String key : keys) {
            if (Objects.equals(left.get(key), right.get(key))) continue;
            JsonObject delta = new JsonObject();
            if (left.has(key)) delta.add("before", left.get(key));
            if (right.has(key)) delta.add("after", right.get(key));
            result.add(key, delta);
        }
        return result;
    }

    private static JsonObject fields(JsonElement value) {
        if (value != null && value.isJsonObject()) return value.getAsJsonObject();
        JsonObject object = new JsonObject();
        if (value != null) object.add("value", value);
        return object;
    }
}
