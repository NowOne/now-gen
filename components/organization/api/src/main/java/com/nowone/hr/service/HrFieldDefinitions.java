package com.nowone.hr.service;

/** 선택한 결재 모듈이 현재 회사에서 반영이 끝난 필드 정의만 반환한다. */
public interface HrFieldDefinitions {
    /** 버전 관리 대상에 적용할 유형을 조회한다. */
    String type(String model, String key);
    /** 저장과 전환 시 같은 제약으로 검사한다. */
    static boolean accepts(String type, String value) {
        return value != null
                && !value.isBlank()
                && value.length() <= 4000
                && ("TEXT".equals(type)
                        || "INTEGER".equals(type) && value.matches("-?[0-9]{1,18}")
                        || "BOOLEAN".equals(type) && ("true".equals(value) || "false".equals(value)));
    }
}
