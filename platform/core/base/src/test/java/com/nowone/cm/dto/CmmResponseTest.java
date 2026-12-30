package com.nowone.cm.dto;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class CmmResponseTest {

    @Test
    void convertsSuccessConstructorInputWithoutParams() {
        CmmResponse.Input<String> input = new CmmResponse.Input<>(true, "x");

        // 성공 응답의 본문과 성공 여부를 보존하고, 초기화되지 않은 params는 빈 맵으로 변환한다.
        CmmResponse.DTO<String> dto = assertDoesNotThrow(input::toDTO);

        assertTrue(dto.isSuccess());
        assertEquals("x", dto.getDto());
        assertTrue(dto.getParams().isEmpty());
    }

    @Test
    void convertsErrorConstructorInputWithoutParams() {
        CmmResponse.Input<String> input = new CmmResponse.Input<>(false, "e1", "msg");

        // 실패 응답에서도 params만 빈 맵으로 바뀌고 오류 정보는 보존된다.
        CmmResponse.DTO<String> dto = assertDoesNotThrow(input::toDTO);

        assertFalse(dto.isSuccess());
        assertEquals("e1", dto.getErrorId());
        assertEquals("msg", dto.getErrorMsg());
        assertTrue(dto.getParams().isEmpty());
    }

    @Test
    void preservesParamsAndMessageProvidedToBuilder() {
        Map<String, String> params = Map.of("page", "1", "sort", "name");
        String[] msgArgs = {"x"};
        CmmResponse.Input<String> input = CmmResponse.Input.<String>builder()
                .params(params)
                .msgId("message.id")
                .msgArgs(msgArgs)
                .build();

        // 값이 있는 params와 함께 전달된 다국어 메시지 정보도 보존된다.
        CmmResponse.DTO<String> dto = input.toDTO();

        assertEquals(params, dto.getParams());
        assertEquals("message.id", dto.getMsgId());
        assertArrayEquals(msgArgs, dto.getMsgArgs());
    }

    @Test
    void preservesEmptyParamsWhenOmittedFromBuilder() {
        CmmResponse.Input<String> input = CmmResponse.Input.<String>builder().build();

        // 빌더가 기본값으로 생성한 빈 맵도 변환 후 비어 있어야 한다.
        assertTrue(input.toDTO().getParams().isEmpty());
    }
}
