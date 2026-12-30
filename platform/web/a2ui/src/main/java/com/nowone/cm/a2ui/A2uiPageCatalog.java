package com.nowone.cm.a2ui;

import java.util.function.Predicate;
import tools.jackson.databind.JsonNode;

/** 관리자 화면의 검증과 권한 판정에 사용하는 카탈로그다. */
public interface A2uiPageCatalog extends A2uiPageValidator {
    /** 자동 생성 시 기존 구조 검사에 더해 등록된 원본 간 관계와 조회 흐름만 허용한다. */
    void validateGenerated(String source, JsonNode spec);

    /** 등록된 원본의 관리자 경로를 반환한다. 미등록 원본은 INVALID로 거절한다. */
    String sourcePath(String source);

    /** 로그인 사용자가 조회할 수 있는 메타데이터만 반환한다. */
    JsonNode available(Predicate<String> menu, Predicate<String> graphql);

    /** 원본과 모든 데이터 원본의 메뉴 및 GraphQL 접근 권한을 검사한다. */
    boolean permits(String source, JsonNode spec, Predicate<String> menu, Predicate<String> graphql);
}
