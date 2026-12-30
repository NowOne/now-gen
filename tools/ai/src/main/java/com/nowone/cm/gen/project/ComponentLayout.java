package com.nowone.cm.gen.project;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** DBML의 업무 코드와 컴포넌트 디렉터리 이름은 플랫폼의 모듈 등록부에서 연결한다. */
public final class ComponentLayout {
    private static final Map<String, String> NAMES = loadNames();

    private ComponentLayout() {}

    private static Map<String, String> loadNames() {
        Map<String, String> names = new HashMap<>();
        try (InputStream input = ComponentLayout.class.getResourceAsStream("/gradle/modules.json")) {
            if (input == null) throw new IllegalStateException("모듈 등록부 누락");
            JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8))
                    .getAsJsonObject()
                    .entrySet()
                    .forEach(entry -> {
                        String id = entry.getKey();
                        String path = entry.getValue().getAsString();
                        if (id.startsWith("now-")
                                && id.endsWith("-api")
                                && path.matches("components/[a-z][a-z0-9-]*/api")) {
                            names.put(id.substring(4, id.length() - 4), path.split("/")[1]);
                        }
                    });
            return Map.copyOf(names);
        } catch (IOException e) {
            throw new UncheckedIOException("모듈 등록부 읽기 실패", e);
        }
    }

    /** 신규 업무는 DBML 이름을 그대로 쓴다. */
    public static String name(String domain) {
        return NAMES.getOrDefault(domain, domain);
    }

    /** 업무 코드 또는 등록된 컴포넌트 이름으로 같은 DBML을 선택한다. */
    public static String domain(String name) {
        return NAMES.entrySet().stream()
                .filter(entry -> entry.getValue().equals(name))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(name);
    }
}
