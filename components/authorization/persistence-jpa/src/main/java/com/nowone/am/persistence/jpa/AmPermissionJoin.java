package com.nowone.am.persistence.jpa;

import jakarta.persistence.criteria.JoinType;
import java.util.HashMap;
import java.util.Map;

/** 역할과 해시의 권한 표시 필드가 가리키는 연관 경로다. */
final class AmPermissionJoin {

    static final String PATH = "amPerm";

    private AmPermissionJoin() {}

    static boolean isLabel(String column) {
        return "permName".equals(column) || "permCode".equals(column);
    }

    static Map<String, JoinType> fetchPlan() {
        Map<String, JoinType> joins = new HashMap<>();
        joins.put(PATH, JoinType.INNER);
        return joins;
    }
}
