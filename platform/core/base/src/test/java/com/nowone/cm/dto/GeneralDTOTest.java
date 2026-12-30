package com.nowone.cm.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class GeneralDTOTest {

    /**
     * 응답에 숫자 문자열과 실제 숫자가 섞인 경우를 검증한다.
     * 공백이 있는 정수, int 범위를 넘는 값, 소수와 참 표시를 넣어 각 타입으로 올바르게 변환되는지 확인한다.
     */
    @Test
    void convertsPresentValuesToRequestedTypes() {
        GeneralDTO dto = new GeneralDTO(
                Map.of("count", " 42 ", "total", "3000000000", "rate", "2.5", "code", 17, "active", "true"));

        assertEquals(42, dto.getInt("count"));
        assertEquals(3_000_000_000L, dto.getLong("total"));
        assertEquals(2.5, dto.getDouble("rate"));
        assertEquals("17", dto.getString("code"));
        assertTrue(dto.isTrue("active"));
    }

    /**
     * 선택 항목이 누락된 응답과 값이 null인 응답을 구분하기 위해 한 키에만 null을 넣는다.
     * 두 키의 타입별 기본값은 같고 실제로 등록한 키만 존재해야 한다.
     */
    @Test
    void distinguishesMissingKeyFromNullValueWhileReturningSameDefaults() {
        GeneralDTO dto = new GeneralDTO(Collections.singletonMap("present", null));

        assertFalse(dto.isExist("missing"));
        assertTrue(dto.isExist("present"));
        assertDefaults(dto, "missing");
        assertDefaults(dto, "present");
    }

    /**
     * 응답 데이터가 통째로 없는 상황을 재현하기 위해 생성자에 null을 넘긴다.
     * 빈 맵과 같이 키가 없고 모든 타입 조회가 기본값을 반환해야 한다.
     */
    @Test
    void treatsNullInputAsEmptyMap() {
        GeneralDTO dto = new GeneralDTO(null);

        assertFalse(dto.isExist("missing"));
        assertDefaults(dto, "missing");
    }

    /**
     * 문자열 유효성은 trim 후 문자가 남는지로 판정한다.
     * 탭과 줄바꿈만 있으면 거짓이고, 내용이 있거나 trim이 제거하지 않는 전각 공백만 있으면 참이어야 한다.
     */
    @Test
    void validatesTextUsingTrimRules() {
        GeneralDTO dto = new GeneralDTO(Map.of());

        assertFalse(dto.isValid(null));
        assertFalse(dto.isValid(""));
        assertFalse(dto.isValid(" \t\n"));
        assertTrue(dto.isValid(" x "));
        assertTrue(dto.isValid("\u3000"));
    }

    /**
     * 공백과 대소문자가 섞인 Y와 true를 전달해 앞뒤 공백을 제거한 뒤 모두 참으로 판정하는지 확인한다.
     */
    @ParameterizedTest
    @ValueSource(strings = {"Y", " y ", " Y ", " true ", "\tTrUe\n", "TRUE"})
    void recognizesBooleanValuesAfterTrimming(String value) {
        GeneralDTO dto = new GeneralDTO(Map.of("flag", value));

        assertTrue(dto.isBoolValue("flag"));
    }

    /**
     * 앞뒤 공백을 제거하더라도 N과 공백뿐인 값, 누락된 키와 null 값은 거짓이어야 한다.
     */
    @Test
    void rejectsNegativeAndMissingBooleanValues() {
        GeneralDTO dto = new GeneralDTO(Map.of("blank", "  ", "no", " N "));

        assertFalse(dto.isBoolValue("blank"));
        assertFalse(dto.isBoolValue("no"));
        assertFalse(dto.isBoolValue("missing"));
        assertFalse(new GeneralDTO(Collections.singletonMap("flag", null)).isBoolValue("flag"));
    }

    /**
     * 조회할 값이 없는 키에 대해 숫자는 0, 문자열은 null, 논리값은 false인지 확인한다.
     */
    private static void assertDefaults(GeneralDTO dto, String key) {
        assertEquals(0, dto.getInt(key));
        assertEquals(0L, dto.getLong(key));
        assertEquals(0.0, dto.getDouble(key));
        assertNull(dto.getString(key));
        assertFalse(dto.isTrue(key));
    }
}
