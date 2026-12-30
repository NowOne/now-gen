package com.nowone.cm.gen.source;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ScreenRegistryTest {

    /** 수동 경로와 일반 경로가 섞인 실제 등록부를 읽을 때 기존 뷰 두 개의 주소를 모두 유지한다. */
    @Test
    void keepsManualRoutes() throws IOException {
        ScreenRegistry screens =
                ScreenRegistry.parse(Files.readString(Path.of("../../ui/runtime/src/data/screens.json")));
        int size = screens.routes().size();
        assertEquals("login-inuser", screens.routeFor("admin/adminLoginInUser", "login-in-user"));
        assertEquals("hr-group", screens.routeFor("admin/adminHrGroup", "hr-group"));
        assertEquals(size, screens.routes().size());
    }

    /** 수동 지정한 경로는 새 뷰에 할당하지 않고, 같은 요청으로 추가한 새 경로도 중복을 거부한다. */
    @Test
    void reservesExistingAndNewRoutes() {
        ScreenRegistry screens = ScreenRegistry.parse("""
                [{"route":"custom","title":"테스트","view":"admin/adminDemo"}]
                """);
        assertEquals("custom", screens.routeFor("admin/adminDemo", "demo"));
        assertThrows(IllegalArgumentException.class, () -> screens.routeFor("admin/adminOther", "custom"));
        assertEquals("other", screens.routeFor("admin/adminOther", "other"));
        assertThrows(IllegalArgumentException.class, () -> screens.routeFor("admin/adminNext", "other"));
        assertEquals(2, screens.routes().size());
    }

    /** 중복 뷰·주소, 누락, 경로 이탈은 파일 계획을 만들기 전에 거부한다. */
    @ParameterizedTest
    @ValueSource(
            strings = {
                "[{\"view\":\"admin/a\",\"route\":\"one\"},{\"view\":\"admin/a\",\"route\":\"two\"}]",
                "[{\"view\":\"admin/a\",\"route\":\"one\"},{\"view\":\"admin/b\",\"route\":\"one\"}]",
                "[{\"view\":\"admin/a\",\"route\":\"../escape\"}]",
                "[{\"view\":\"admin/a\"}]",
                "[{\"route\":\"missing\"}]"
            })
    void rejectsBrokenEntries(String json) {
        assertThrows(IllegalArgumentException.class, () -> ScreenRegistry.parse(json));
    }
}
