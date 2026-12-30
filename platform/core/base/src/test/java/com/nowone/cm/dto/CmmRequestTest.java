package com.nowone.cm.dto;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class CmmRequestTest {

    @Test
    void convertsConstructorInputWithoutParams() {
        CmmRequest.Input<String> input = new CmmRequest.Input<>("x");

        // 생성자가 초기화하지 않은 params는 빈 맵으로 변환하고 요청 본문은 보존한다.
        CmmRequest.DTO<String> dto = assertDoesNotThrow(input::toDTO);

        assertTrue(dto.getParams().isEmpty());
        assertEquals("x", dto.getDto());
    }

    @Test
    void convertsInputAfterParamsAreSetToNull() {
        CmmRequest.Input<String> input =
                CmmRequest.Input.<String>builder().param("page", 1).build();
        input.setParams(null);

        // 기존 값이 명시적으로 지워진 경우에도 예외 없이 빈 맵을 반환한다.
        CmmRequest.DTO<String> dto = assertDoesNotThrow(input::toDTO);

        assertTrue(dto.getParams().isEmpty());
    }

    @Test
    void preservesParamsProvidedToBuilder() {
        Map<String, Object> params = Map.of("page", 1, "sort", "name");
        CmmRequest.Input<String> input =
                CmmRequest.Input.<String>builder().params(params).build();

        // null이 아닌 맵은 키와 값이 모두 보존된다.
        assertEquals(params, input.toDTO().getParams());
    }

    @Test
    void preservesEmptyParamsWhenOmittedFromBuilder() {
        CmmRequest.Input<String> input = CmmRequest.Input.<String>builder().build();

        // 빌더가 기본값으로 생성한 빈 맵도 변환 후 비어 있어야 한다.
        assertTrue(input.toDTO().getParams().isEmpty());
    }
}
