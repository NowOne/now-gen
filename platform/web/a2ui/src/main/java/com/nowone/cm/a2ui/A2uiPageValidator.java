package com.nowone.cm.a2ui;

import tools.jackson.databind.JsonNode;

/** 화면의 원본과 선언된 카탈로그 규칙을 검사한다. */
@FunctionalInterface
public interface A2uiPageValidator {
    /** 저장 전과 파일 재조회 시 공백, 구분 제어 문자, BOM만으로 된 제목을 동일하게 거부한다. */
    static boolean hasTitle(JsonNode spec) {
        return spec != null && hasContent(spec.path("title"));
    }

    /** 컴포넌트 표시값과 제목이 같은 문자 집합으로 공백을 판정한다. */
    static boolean hasContent(JsonNode value) {
        return value.isString()
                && value.asString()
                        .codePoints()
                        .anyMatch(c ->
                                !Character.isWhitespace(c) && !Character.isSpaceChar(c) && c != 0x85 && c != 0xfeff);
    }

    /** 원본이나 화면 정의가 유효하지 않으면 A2uiPageException(INVALID)을 발생시킨다. */
    void validate(String source, JsonNode spec);
}
