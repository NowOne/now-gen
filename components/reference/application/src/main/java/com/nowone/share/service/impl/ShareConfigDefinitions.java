package com.nowone.share.service.impl;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.nowone.share.cmm.dto.ShareSetting;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.core.env.Environment;
import org.springframework.core.io.Resource;

/** 등록된 항목만 읽는다. 클래스패스의 다른 모듈과 키가 겹치면 시작 시점에 구분해 거절한다. */
final class ShareConfigDefinitions implements RuntimeHintsRegistrar {
    static final String LOCATION = "META-INF/now/config.json";

    @Override
    public void registerHints(RuntimeHints hints, ClassLoader classLoader) {
        hints.resources().registerPattern(LOCATION);
    }

    static Map<String, ShareSetting> read(Resource[] files, Environment environment) {
        Map<String, ShareSetting> settings = new LinkedHashMap<>();
        for (Resource file : files) {
            try {
                String json = file.getContentAsString(StandardCharsets.UTF_8);
                for (JsonElement entry : JsonParser.parseString(json).getAsJsonArray()) {
                    JsonObject item = entry.getAsJsonObject();
                    String key = required(item, "key");
                    String owner = required(item, "owner");
                    String fallback = required(item, "defaultValue");
                    String startup = "STARTUP".equals(owner) ? environment.getProperty(key) : null;
                    ShareSetting setting = new ShareSetting(
                            key,
                            owner,
                            required(item, "type"),
                            fallback,
                            required(item, "policy"),
                            required(item, "group"),
                            bound(item, "min"),
                            bound(item, "max"),
                            startup == null ? "MODULE" : "STARTUP",
                            startup == null ? fallback : startup);
                    if (settings.putIfAbsent(key, setting) != null) {
                        throw new IllegalArgumentException("중복 설정 키 " + key);
                    }
                }
            } catch (IOException error) {
                throw new UncheckedIOException("모듈 설정 읽기 오류", error);
            }
        }
        return Collections.unmodifiableMap(settings);
    }

    private static String required(JsonObject item, String key) {
        JsonElement value = item.get(key);
        if (value == null
                || !value.isJsonPrimitive()
                || !value.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("설정 정의 누락 또는 형식 오류 " + key);
        }
        return value.getAsString();
    }

    private static Integer bound(JsonObject item, String field) {
        return item.has(field) ? Integer.valueOf(item.get(field).getAsString()) : null;
    }
}
