package com.nowone.cm.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TypeCastUtilTest {

    /**
     * 입력이 없거나 비어 있어도 변환 후 값을 추가할 수 있어야 한다.
     * null과 수정할 수 없는 빈 맵을 각각 전달해 서로 독립적인 빈 맵이 반환되는지 확인한다.
     */
    @Test
    void returnsIndependentMutableMapsForNullAndEmptyInputs() {
        Map<String, Object> fromNull = TypeCastUtil.getMapObject(null);
        Map<String, Object> fromEmpty = TypeCastUtil.getMapObject(Map.of());

        assertTrue(fromNull.isEmpty());
        fromNull.put("count", 1);
        assertTrue(fromEmpty.isEmpty());
        fromEmpty.put("count", 2);

        assertEquals(1, fromNull.get("count"));
        assertEquals(2, fromEmpty.get("count"));
    }

    /**
     * 문자열 맵을 변환할 때 일반 항목과 null 키, null 값이 모두 보존되어야 한다.
     * 복사 후 양쪽의 값을 각각 바꿔 원본과 결과가 서로 영향을 주지 않는지 확인한다.
     */
    @Test
    void copiesAllEntriesWithoutSharingChanges() {
        Map<String, String> source = new HashMap<>();
        source.put("name", "original");
        source.put(null, "unnamed");
        source.put("count", null);

        Map<String, Object> copy = TypeCastUtil.getMapObject(source);

        assertEquals(source, copy);
        source.put("name", "updated");
        assertEquals("original", copy.get("name"));
        copy.put("count", 3);
        assertEquals(3, copy.get("count"));
        assertTrue(source.containsKey("count"));
        assertNull(source.get("count"));
    }
}
