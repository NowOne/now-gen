package com.nowone.hr.cmm.constant;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import java.util.Map;

/**
 * HR 상수
 */
public class HrConst {

    protected HrConst() {}

    // 변수에 들어 갈수 있는 상수 값
    public static class UserMeta {
        public static final String PERSON_OID = "PERSON_OID"; // 사람과 계정별 프로필 연결, 인증 및 역할 판정과 분리
        public static final String PLANNED_DEPT = "PLANNED_DEPT"; // 입사 예정 부서
        public static final String MANAGEMENT_DEPT = "MANAGEMENT_DEPT"; // 시스템 계정 관리 책임 부서
    }

    public static class Group {
        public static final String SYSTEM_DEPT = "SYSTEM_DEPT"; // 기본 시스템 부서
    }

    /**
     * Cache Key
     */
    public static class CacheKey {

        public static final String USER_ID_PREFIX = "USER:";

        public static final String DEPT_LIST_PREFIX = "HR_DEPT_LIST:"; // 부서 전체 목록 Cache ID

        public static final String VUGROUP_LIST_PREFIX = "HR_VUGROUP_LIST:"; // 가상 그룹 전체 목록 Cache ID

        private static final String COMPANY = "compOid";

        /** 커밋 후 비동기 처리에서는 요청 스코프가 끝날 수 있으므로 발행할 때 회사 식별자만 복사한다. */
        public static Map<String, Object> groupEventParams() {
            CmRequestContext context = CmScopedHelper.ctx();
            String compOid = context == null ? null : context.getCompOid();
            return compOid == null || compOid.isBlank() ? Map.of() : Map.of(COMPANY, compOid);
        }

        /** 입력 DTO의 회사 값으로 다른 회사의 캐시를 지우지 않도록 발행 시 기록한 값만 사용한다. */
        public static String eventCompany(Map<String, Object> params) {
            return params != null && params.get(COMPANY) instanceof String company ? company : null;
        }

        /** 회사가 확정되지 않으면 공용 목록 키를 만들지 않는다. */
        public static String groupList(String groupType, String compOid) {
            if (compOid == null || compOid.isBlank()) {
                return null;
            }
            if (GroupType.DEPT.isEquals(groupType)) {
                return DEPT_LIST_PREFIX + compOid;
            }
            if (GroupType.VG.isEquals(groupType)) {
                return VUGROUP_LIST_PREFIX + compOid;
            }
            return null;
        }
    }
}
