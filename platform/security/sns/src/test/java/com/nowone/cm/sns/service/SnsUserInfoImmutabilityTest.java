package com.nowone.cm.sns.service;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/**
 * SNS 결과의 공개 생성자와 getter만 사용하여 JSON 스냅샷 경계를 검증한다.
 * 외부 서비스나 영속성 컨텍스트 없이 입력 변경, 반환값 변경, 잘못된 JSON 트리를 구분한다.
 */
class SnsUserInfoImmutabilityTest {

    @Test
    void allFourConstructorsPreserveStringAndOptionalFieldContracts() {
        // 각 오버로드의 문자열 필드와 생략된 선택 필드가 기존 계약 그대로 유지되어야 한다.
        Map<String, Object> tokens = new LinkedHashMap<>();
        tokens.put("access_token", "fixture-token");
        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("id", "fixture-subject");
        List<SnsUserInfo> results = List.of(
                new SnsUserInfo("fixture-site", tokens, "fixture-subject"),
                new SnsUserInfo("fixture-site", tokens, "fixture-subject", "person@example.test"),
                new SnsUserInfo("fixture-site", tokens, "fixture-subject", "person@example.test", "테스트 이름"),
                new SnsUserInfo("fixture-site", tokens, "fixture-subject", "person@example.test", "테스트 이름", profile));
        for (int index = 0; index < results.size(); index++) {
            SnsUserInfo result = results.get(index);
            assertEquals("fixture-site", result.getAlkSite());
            assertEquals("fixture-subject", result.getSubject());
            assertEquals(index >= 1 ? "person@example.test" : null, result.getEmail());
            assertEquals(index >= 2 ? "테스트 이름" : null, result.getName());
            assertEquals(index >= 3 ? profile : null, result.getInfoMap());
            assertEquals(tokens, result.getTokenInfo());
            assertNotSame(tokens, result.getTokenInfo());
            assertThrows(
                    UnsupportedOperationException.class,
                    () -> result.getTokenInfo().put("new", "value"));
        }
        tokens.put("access_token", "changed");
        profile.put("id", "changed");
        for (SnsUserInfo result : results) {
            assertEquals("fixture-token", result.getTokenInfo().get("access_token"));
        }
        assertEquals("fixture-subject", results.getLast().getInfoMap().get("id"));
    }

    @Test
    void nullMapsRemainNullForAllFourConstructors() {
        // null을 빈 Map으로 치환하지 않으며 문자열 null도 정규화하지 않는다.
        List<SnsUserInfo> results = List.of(
                new SnsUserInfo(null, null, null),
                new SnsUserInfo(null, null, null, null),
                new SnsUserInfo(null, null, null, null, null),
                new SnsUserInfo(null, null, null, null, null, null));
        for (SnsUserInfo result : results) {
            assertNull(result.getAlkSite());
            assertNull(result.getSubject());
            assertNull(result.getEmail());
            assertNull(result.getName());
            assertNull(result.getTokenInfo());
            assertNull(result.getInfoMap());
        }
    }

    @Test
    void nestedInputsAreDefensivelyCopiedForBothMaps() {
        // 같은 입력 트리를 양쪽 필드에 전달한 뒤 모든 깊이의 원본을 변경한다.
        Map<String, Object> leaf = new LinkedHashMap<>();
        leaf.put("name", "original");
        List<Object> items = new ArrayList<>();
        items.add(leaf);
        items.add(null);
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("items", items);
        source.put("nullable", null);
        SnsUserInfo result = new SnsUserInfo("site", source, "subject", null, null, source);
        leaf.put("name", "changed");
        items.clear();
        source.clear();

        for (Map<String, Object> snapshot : List.of(result.getTokenInfo(), result.getInfoMap())) {
            assertTrue(snapshot.containsKey("nullable"));
            assertNull(snapshot.get("nullable"));
            List<?> copiedItems = (List<?>) snapshot.get("items");
            assertEquals(2, copiedItems.size());
            assertNull(copiedItems.get(1));
            Map<?, ?> copiedLeaf = (Map<?, ?>) copiedItems.getFirst();
            assertEquals("original", copiedLeaf.get("name"));
            assertNotSame(items, copiedItems);
            assertNotSame(leaf, copiedLeaf);
        }
    }

    @Test
    void gettersRejectMutationAtEveryMapAndListDepth() {
        // Map→List→Map→List 경로의 모든 반환 컨테이너가 읽기 전용이어야 한다.
        List<Object> innerList = new ArrayList<>(List.of("value"));
        Map<String, Object> innerMap = new LinkedHashMap<>();
        innerMap.put("innerList", innerList);
        List<Object> outerList = new ArrayList<>(List.of(innerMap));
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("outerList", outerList);
        SnsUserInfo result = new SnsUserInfo("site", source, "subject", null, null, source);
        for (Map<String, Object> snapshot : List.of(result.getTokenInfo(), result.getInfoMap())) {
            List<?> copiedOuterList = (List<?>) snapshot.get("outerList");
            Map<?, ?> copiedInnerMap = (Map<?, ?>) copiedOuterList.getFirst();
            List<?> copiedInnerList = (List<?>) copiedInnerMap.get("innerList");
            assertThrows(UnsupportedOperationException.class, snapshot::clear);
            assertThrows(UnsupportedOperationException.class, copiedOuterList::clear);
            assertThrows(UnsupportedOperationException.class, copiedInnerMap::clear);
            assertThrows(UnsupportedOperationException.class, copiedInnerList::clear);
            assertThrows(
                    UnsupportedOperationException.class,
                    () -> snapshot.entrySet().iterator().next().setValue("changed"));
        }
    }

    @Test
    void immutableJsonScalarsKeepTheirExactValuesAndIdentity() {
        // 정밀도가 큰 숫자도 문자열/실수로 재해석하지 않고 허용된 불변 타입 그대로 보존한다.
        List<Object> scalars = Arrays.asList(
                "text",
                Boolean.TRUE,
                Byte.valueOf((byte) 1),
                Short.valueOf((short) 2),
                Integer.valueOf(3),
                Long.valueOf(4L),
                Float.valueOf(1.25F),
                Double.valueOf(2.5D),
                new BigInteger("123456789012345678901234567890"),
                new BigDecimal("12345678901234567890.123456789"),
                null);
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("scalars", scalars);
        SnsUserInfo result = new SnsUserInfo("site", source, "subject", null, null, source);
        for (Map<String, Object> snapshot : List.of(result.getTokenInfo(), result.getInfoMap())) {
            List<?> copiedScalars = (List<?>) snapshot.get("scalars");
            assertEquals(scalars, copiedScalars);
            for (int index = 0; index < scalars.size(); index++) {
                assertSame(scalars.get(index), copiedScalars.get(index));
            }
        }
    }

    @Test
    void sharedMapAndListDagIsNotMistakenForCycle() {
        // 같은 객체의 형제 참조가 아니라 현재 재귀 경로를 되짚는 참조만 순환으로 취급한다.
        Map<String, Object> sharedMap = new LinkedHashMap<>();
        sharedMap.put("name", "original");
        List<Object> sharedList = new ArrayList<>(List.of(sharedMap, sharedMap));
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("left", sharedList);
        source.put("right", sharedList);
        source.put("direct", sharedMap);
        SnsUserInfo result = new SnsUserInfo("site", source, "subject", null, null, source);
        sharedMap.put("name", "changed");
        sharedList.clear();
        for (Map<String, Object> snapshot : List.of(result.getTokenInfo(), result.getInfoMap())) {
            assertEquals(snapshot.get("left"), snapshot.get("right"));
            List<?> left = (List<?>) snapshot.get("left");
            assertEquals(2, left.size());
            assertEquals(Map.of("name", "original"), left.getFirst());
            assertEquals(left.getFirst(), left.get(1));
            assertEquals(left.getFirst(), snapshot.get("direct"));
        }
    }

    @Test
    void selfReferentialMapIsRejectedForBothFields() {
        // Map 자체를 다시 값으로 넣은 입력은 스택 오버플로가 아니라 명시적 입력 오류다.
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("self", source);
        assertRejectedForBothFields(source);
    }

    @Test
    void selfReferentialListAndMixedContainerCycleAreRejected() {
        // List 자체 순환과 Map→List→Map 간접 순환을 각각 거부해야 한다.
        List<Object> selfList = new ArrayList<>();
        selfList.add(selfList);
        Map<String, Object> listRoot = new LinkedHashMap<>();
        listRoot.put("items", selfList);
        assertRejectedForBothFields(listRoot);

        Map<String, Object> mixedRoot = new LinkedHashMap<>();
        List<Object> mixedList = new ArrayList<>();
        mixedRoot.put("items", mixedList);
        mixedList.add(mixedRoot);
        assertRejectedForBothFields(mixedRoot);
    }

    @Test
    void nonStringNestedMapKeysAreRejected() {
        // 최상위 제네릭 타입이 올바르더라도 중첩 Map의 숫자/null 키를 허용하지 않는다.
        for (Object invalidKey : Arrays.asList(Integer.valueOf(1), null)) {
            Map<Object, Object> nested = new LinkedHashMap<>();
            nested.put(invalidKey, "value");
            Map<String, Object> source = new LinkedHashMap<>();
            source.put("nested", nested);
            assertRejectedForBothFields(source);
        }
    }

    @Test
    void arbitraryMutableValuesIncludingMutableNumbersAreRejected() {
        // Number를 포괄 허용하면 AtomicInteger 변경이 결과로 새므로 명시적 허용 목록을 확인한다.
        List<Object> unsupportedValues =
                List.of(new AtomicInteger(1), new Date(0), new StringBuilder("value"), new byte[] {1}, new Object());
        for (Object unsupportedValue : unsupportedValues) {
            Map<String, Object> source = new LinkedHashMap<>();
            source.put("nested", List.of(unsupportedValue));
            assertRejectedForBothFields(source);
        }
    }

    /** 잘못된 입력은 토큰 필드와 프로필 필드 어느 쪽에서도 동일하게 거부되어야 한다. */
    private static void assertRejectedForBothFields(Map<String, Object> source) {
        assertThrows(IllegalArgumentException.class, () -> new SnsUserInfo("site", source, "subject"));
        assertThrows(
                IllegalArgumentException.class, () -> new SnsUserInfo("site", null, "subject", null, null, source));
    }
}
