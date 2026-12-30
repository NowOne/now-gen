package com.nowone.cm.gen.source;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.Strictness;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** 화면 등록부에서 뷰와 경로만 읽는다. 실제 화면 정의와 무관하게 한 요청 안의 중복도 검사한다. */
final class ScreenRegistry {
    private record Screen(String view, String route) {}

    private final Map<String, String> routes = new LinkedHashMap<>();
    private final Set<String> reserved = new HashSet<>();

    private ScreenRegistry() {}

    static ScreenRegistry parse(String json) {
        ScreenRegistry registry = new ScreenRegistry();
        try {
            Screen[] screens =
                    new GsonBuilder().setStrictness(Strictness.STRICT).create().fromJson(json, Screen[].class);
            if (screens == null) throw new IllegalArgumentException("화면 목록이 없습니다.");
            for (Screen screen : screens) {
                if (screen == null) throw new IllegalArgumentException("빈 화면 항목입니다.");
                registry.register(screen.view(), screen.route());
            }
        } catch (JsonParseException ex) {
            throw new IllegalArgumentException("screens.json 형식이 잘못되었습니다.", ex);
        }
        return registry;
    }

    String routeFor(String view, String fallback) {
        String existing = routes.get(view);
        if (existing != null) return existing;
        register(view, fallback);
        return fallback;
    }

    Map<String, String> routes() {
        return Collections.unmodifiableMap(routes);
    }

    private void register(String view, String route) {
        if (view == null
                || !view.matches("admin/\\w+")
                || route == null
                || route.length() > 74
                || !route.matches("[a-z][a-z0-9]*(?:-[a-z0-9]+)*")) {
            throw new IllegalArgumentException("잘못된 화면 뷰 또는 경로 " + view + " " + route);
        }
        if (routes.containsKey(view) || !reserved.add(route)) {
            throw new IllegalArgumentException("A2UI 화면 경로 충돌 " + view + " " + route);
        }
        routes.put(view, route);
    }
}
