package com.nowone.cm.data.template;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** 빈 맵 여부와 관계없이 공개 오버로드의 치환 계약을 동일하게 적용하는지 검증한다. */
class StringVarUtilTest {

    /** null·빈 맵·무관 키 맵과 기본·사용자 지정 구분자의 모든 조합을 제공한다. */
    static Stream<Arguments> missingValues() {
        return delimiters()
                .flatMap(delimiter -> Stream.of(
                        Arguments.of(delimiter[0], delimiter[1], null),
                        Arguments.of(delimiter[0], delimiter[1], Map.<String, String>of()),
                        Arguments.of(delimiter[0], delimiter[1], Map.of("unrelated", "value"))));
    }

    static Stream<String[]> delimiters() {
        return Stream.of(new String[] {"${", "}"}, new String[] {"[[", "]]"});
    }

    @ParameterizedTest
    @MethodSource("missingValues")
    void appliesDefaultsRegardlessOfMapPresence(String prefix, String suffix, Map<String, String> valuesMap) {
        // 기본값은 등록 키가 없어도 엄격 모드와 편의 오버로드 모두에서 평가되어야 한다.
        String template = "Hello " + prefix + "name:-guest" + suffix;
        assertEquals("Hello guest", replace(template, valuesMap, prefix, suffix, false));
        assertEquals("Hello guest", replace(template, valuesMap, prefix, suffix, true));
        assertEquals("Hello guest", replace(template, valuesMap, prefix, suffix));
    }

    @ParameterizedTest
    @MethodSource("missingValues")
    void preservesUndefinedTokensUnlessStrict(String prefix, String suffix, Map<String, String> valuesMap) {
        // 비엄격 모드는 원문 토큰을 유지하고 엄격 모드는 기존 IllegalArgumentException 계약을 따른다.
        String template = prefix + "missing" + suffix;
        assertEquals(template, replace(template, valuesMap, prefix, suffix, false));
        assertEquals(template, replace(template, valuesMap, prefix, suffix));
        assertThrows(IllegalArgumentException.class, () -> replace(template, valuesMap, prefix, suffix, true));
    }

    @ParameterizedTest
    @MethodSource("missingValues")
    void preservesPlainEmptyAndNullTemplates(String prefix, String suffix, Map<String, String> valuesMap) {
        // null 템플릿 조기 반환과 토큰 없는 문자열의 기존 반환값을 두 모드에서 보존한다.
        for (boolean strict : new boolean[] {false, true}) {
            assertEquals("plain text", replace("plain text", valuesMap, prefix, suffix, strict));
            assertEquals("", replace("", valuesMap, prefix, suffix, strict));
            assertNull(replace(null, valuesMap, prefix, suffix, strict));
        }
        assertNull(replace(null, valuesMap, prefix, suffix));
    }

    @ParameterizedTest
    @MethodSource("missingValues")
    void keepsCommonsTextEscapeRules(String prefix, String suffix, Map<String, String> valuesMap) {
        // 기본 이스케이프 문자 '$'는 제거되지만 이스케이프한 토큰은 기본값 평가·엄격 예외에서 제외된다.
        String token = prefix + "missing:-guest" + suffix;
        String undefinedToken = prefix + "missing" + suffix;
        for (boolean strict : new boolean[] {false, true}) {
            assertEquals(token, replace("$" + token, valuesMap, prefix, suffix, strict));
            assertEquals(undefinedToken, replace("$" + undefinedToken, valuesMap, prefix, suffix, strict));
        }
    }

    @ParameterizedTest
    @MethodSource("missingValues")
    void resolvesOnlyMapKeysNotSystemOrEnvironment(String prefix, String suffix, Map<String, String> valuesMap) {
        // 실행 환경의 실제 값에 의존하지 않고, 별도 조회 소스를 사용하지 않는 계약을 확인한다.
        String template = prefix + "sys:java.version:-map-only" + suffix + "/" + prefix + "env:PATH:-map-only" + suffix;
        assertEquals("map-only/map-only", replace(template, valuesMap, prefix, suffix, true));
    }

    @ParameterizedTest
    @MethodSource("delimiters")
    void replacesRegisteredValuesAndKeepsRecursiveValueBehavior(String prefix, String suffix) {
        // 등록 값 우선, 값 내부의 재귀 치환, 맵 조회 이름의 ':' 보존을 확인한다.
        Map<String, String> valuesMap = Map.of(
                "name", "NowOne",
                "alias", prefix + "name" + suffix,
                "sys:java.version", "explicit-map-value");
        String template = prefix + "alias:-guest" + suffix + "/" + prefix + "sys:java.version" + suffix;
        assertEquals("NowOne/explicit-map-value", replace(template, valuesMap, prefix, suffix, true));
        assertEquals("NowOne/explicit-map-value", replace(template, valuesMap, prefix, suffix));
        assertNull(replace(null, valuesMap, prefix, suffix, true));
        assertNull(replace(null, valuesMap, prefix, suffix));
    }

    @ParameterizedTest
    @MethodSource("delimiters")
    void propagatesRecursiveRuntimeFailures(String prefix, String suffix) {
        // 순환 참조의 런타임 예외를 삼키거나 원문 반환으로 우회하지 않는다.
        Map<String, String> valuesMap = Map.of("loop", prefix + "loop" + suffix);
        assertThrows(
                IllegalStateException.class, () -> replace(prefix + "loop" + suffix, valuesMap, prefix, suffix, false));
    }

    /** 기본 구분자는 기본 공개 오버로드로 호출해 각 구현 경로를 독립적으로 검증한다. */
    private static String replace(
            String template, Map<String, String> valuesMap, String prefix, String suffix, boolean strict) {
        if ("${".equals(prefix)) {
            return StringVarUtil.replace(template, valuesMap, strict);
        }
        return StringVarUtil.replace(template, valuesMap, prefix, suffix, strict);
    }

    /** 엄격 모드를 생략한 두 편의 오버로드도 같은 입력 계약을 따르는지 확인한다. */
    private static String replace(String template, Map<String, String> valuesMap, String prefix, String suffix) {
        if ("${".equals(prefix)) {
            return StringVarUtil.replace(template, valuesMap);
        }
        return StringVarUtil.replace(template, valuesMap, prefix, suffix);
    }
}
