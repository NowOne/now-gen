package com.nowone.login.cmm.constant;

/**
 * 사용자 상태
 * @author nowone
 *
 */
public interface LoginConst {

    public static enum Status {
        INIT,
        CHANGE_PW, // 비밀 번호 변경
        ACTIVE, // 정상
        REJECT, // 회원 요청 거절
        SLEEPER, // 나중에 제거( HrUser 정보 에서 가져와야함)
        OUT, // 회원 탈퇴 (회원 탈퇴시 모든 정보는 삭제 , 하지만 user의 oid 다른 테이블과 연관 관계를 위해서 남겨둔다.
        ;

        public boolean isEqual(String status) {
            return this.name().equals(status);
        }

        public boolean isValid() {
            if (this == ACTIVE || this == CHANGE_PW) {
                return true;
            }

            return false;
        }
    }

    /**
     * Cache Key
     */
    public static class CacheKey {

        public static final String LOGIN_CONFIG_MAP = "LOGIN_CONFIG_MAP";
    }
}
