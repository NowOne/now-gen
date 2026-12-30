package com.nowone.am.cmm.constant;

import java.util.List;

/**
 * 공통 상수
 */
public class AmConst {

    public static class SubjectType {
        public static final String USER = "USER";
        public static final String GROUP = "GROUP";
    }

    public static List<String> allSubjectTypes() {
        return List.of(SubjectType.USER, SubjectType.GROUP);
    }

    public static class CacheKey {
        public static final String ROLE_LIST_PREFIX = "AM_ROLE_LIST:";
        public static final String PERM_LIST_PREFIX = "AM_PERM_LIST:";
        public static final String MENU_LIST_PREFIX = "AM_MENU_LIST:";
        public static final String CLIENT_MENU_PREFIX = "AM_CLIENT_MENU:";
    }
}
