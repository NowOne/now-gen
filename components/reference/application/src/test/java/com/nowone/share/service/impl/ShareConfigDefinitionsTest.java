package com.nowone.share.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.share.cmm.dto.ShareSetting;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;

class ShareConfigDefinitionsTest {
    private static final String KEY = "ssx.test.grid.limit";
    private static final String JSON = """
            [{"key":"ssx.test.grid.limit","owner":"ShareConfig","type":"INTEGER","defaultValue":"20","policy":"OVERRIDE","group":"grid"}]
            """;

    private Resource file(String source) {
        return new ByteArrayResource(source.getBytes(StandardCharsets.UTF_8));
    }

    private ShareSetting read(String source) {
        return ShareConfigDefinitions.read(new Resource[] {file(source)}, new StandardEnvironment())
                .get(KEY);
    }

    /** 모듈 갱신 시 DB에 남아 있는 운영자 변경분을 우선하고 화면 그룹 변경과 분리한다. */
    @Test
    void upgradesOnlyUnchangedDefaults() {
        ShareSetting original = read(JSON);
        ShareSetting upgraded = read(JSON.replace("20", "30").replace("\"grid\"", "\"moved\""));
        assertEquals("20", original.value());
        assertEquals("30", upgraded.value());
        assertEquals("moved", upgraded.group());
        for (ShareSetting definition : new ShareSetting[] {original, upgraded}) {
            assertEquals(
                    "40",
                    definition.resolve(Map.of(KEY, "40"), Map.of(), Map.of()).value());
            assertEquals(
                    "50",
                    definition
                            .resolve(Map.of(KEY, "40"), Map.of(KEY, "50"), Map.of())
                            .value());
            ShareSetting selected = definition.resolve(Map.of(KEY, "40"), Map.of(KEY, "50"), Map.of(KEY, "60"));
            assertEquals("60", selected.value());
            assertEquals("AUDIENCE", selected.source());
        }
    }

    /** 하위 제한을 강화한 다음 단계에서 완화하려 해도 더 강한 직전 제한을 유지한다. */
    @Test
    void preservesStricterLimits() {
        ShareSetting upper = read(JSON.replace("OVERRIDE", "MAXIMUM"));
        assertEquals(
                "8",
                upper.resolve(Map.of(KEY, "10"), Map.of(KEY, "8"), Map.of(KEY, "11"))
                        .value());
        assertThrows(IllegalArgumentException.class, () -> upper.validateCompanyValue("21"));
        ShareSetting lower = read(JSON.replace("OVERRIDE", "MINIMUM"));
        assertEquals(
                "40",
                lower.resolve(Map.of(KEY, "40"), Map.of(KEY, "25"), Map.of(KEY, "15"))
                        .value());
    }

    /** 서버 시작값은 명시적으로 공개한 키에서만 읽고 운영자가 변경하지 못하게 한다. */
    @Test
    void protectsStartupOwner() {
        StandardEnvironment env = new StandardEnvironment();
        env.getPropertySources().addFirst(new MapPropertySource("application", Map.of(KEY, "45")));
        Resource input = file(JSON.replace("ShareConfig", "STARTUP").replace("OVERRIDE", "FIXED"));
        ShareSetting startup =
                ShareConfigDefinitions.read(new Resource[] {input}, env).get(KEY);
        assertEquals("STARTUP", startup.source());
        assertEquals(
                "45", startup.resolve(Map.of(KEY, "99"), Map.of(), Map.of()).value());
        assertThrows(IllegalArgumentException.class, () -> startup.validateCompanyValue("99"));
        assertEquals("45", env.getProperty(KEY));
    }

    /** 다른 모듈의 중복 키와 형식 오류를 구분하고 다시 읽어도 입력은 변하지 않는다. */
    @Test
    void distinguishesDuplicateAndMalformedKeys() throws Exception {
        Resource source = file(JSON);
        IllegalArgumentException duplicate = assertThrows(
                IllegalArgumentException.class,
                () -> ShareConfigDefinitions.read(new Resource[] {source, file(JSON)}, new StandardEnvironment()));
        assertTrue(duplicate.getMessage().contains("중복"));
        IllegalArgumentException invalid =
                assertThrows(IllegalArgumentException.class, () -> read(JSON.replace(KEY, "ssx.test")));
        assertTrue(invalid.getMessage().contains("형식"));
        assertEquals(
                read(JSON),
                ShareConfigDefinitions.read(new Resource[] {source}, new StandardEnvironment())
                        .get(KEY));
        assertEquals(JSON, source.getContentAsString(StandardCharsets.UTF_8));
    }
}
