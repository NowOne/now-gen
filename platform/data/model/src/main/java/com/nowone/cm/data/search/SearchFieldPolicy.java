package com.nowone.cm.data.search;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import java.util.Set;

/** 실행 앱이 현재 요청의 회사·사용자와 업무별로 검색을 허용한 필드 경로를 제공한다. */
@FunctionalInterface
public interface SearchFieldPolicy {

    /** 필터와 정렬은 필드 경로, 추가 파라미터는 param.키 형식으로 지정한다. */
    Set<String> allowedFields(Class<?> controller);

    /** 검색 실행마다 다시 확인해 저장 당시의 권한이 남지 않게 한다. */
    default void validate(Class<?> controller, SearchParam search) {
        Set<String> fields = allowedFields(controller);
        if (fields == null
                || search.allColumns().anyMatch(c -> !fields.contains(c.getColumn()))
                || search.getSortList().stream().anyMatch(s -> !fields.contains(s.getColumn()))
                || search.parameterNames().stream().anyMatch(key -> !fields.contains("param." + key))) {
            throw new CmException(CmErrorCode.ACCESS_DENIED);
        }
    }
}
