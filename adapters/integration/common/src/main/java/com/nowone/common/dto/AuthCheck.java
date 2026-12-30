package com.nowone.common.dto;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.ClrUtil;
import java.util.HashMap;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Singular;
import lombok.ToString;

/**
 * 인증 검사에 필요한 정보
 */
public class AuthCheck {

    // public static final String IDPW = "IDPW";   // id password 로그인
    // public static final String ALK = "ALK";     // alk 로그인

    // 로그인 요청 ===============================================

    @Getter
    @ToString(onlyExplicitlyIncluded = true)
    @Builder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Request {

        /** 로그인 타입 */
        @Builder.Default
        private String authMethod = CmConst.AuthMethod.IDPW; // IDPW, ALK

        @Builder.Default
        private boolean authCheckOnly = false; // 아이디 비밀번호 맞는지만 검사 여부

        /** 아이디 */
        private String userId;

        private String password;

        /** 암호화된 문자열 */
        private String trsPassword;

        /** 비밀번호 */
        private byte[] passBytes;

        private String alkType;

        private String alkSite;

        private String alkId;

        /** 로그인 아이피 */
        private String remoteIp;

        private boolean checkIp;

        private boolean isAdmin; // admin 검사 여부

        /** 중복 로그인 개수 ( 중복 로그인 개수가 초과 되었으면 다시 계산하기 위해서 ) */
        @Builder.Default
        private Integer maxDuplicateCount = 0;

        /** 비밀번호 최대 실패 수 */
        @Builder.Default
        private Integer maxFailCount = 5;

        @Builder.Default
        private Integer lockPeriod = 0; // 잠금 기간 초단위 (0보다 크면 그 시간이 지나면 해제)

        /** 추가적인 파라미터 */
        @Singular
        private Map<String, String> params;

        public boolean isAlk() {
            return CmConst.AuthMethod.ALK.equals(authMethod);
        }

        public boolean isIdPw() {
            return CmConst.AuthMethod.IDPW.equals(authMethod);
        }

        public void clear() {

            if (passBytes != null) {
                ClrUtil.clear(passBytes);
            }

            trsPassword = null;
            password = null;
            userId = null;
        }
    }

    @Getter
    @Setter
    @ToString(onlyExplicitlyIncluded = true)
    @Builder(toBuilder = true)
    @AllArgsConstructor
    @NoArgsConstructor
    public static class RequestInput {

        /** 로그인 타입 */
        @Builder.Default
        private String authMethod = CmConst.AuthMethod.IDPW; // IDPW, ALK, ADMIN,

        @Builder.Default
        private boolean authCheckOnly = false; // 아이디 비밀번호 맞는지만 검사 여부

        /** 아이디 */
        private String userId;

        private String password;

        /** 암호화된 문자열 */
        private String trsPassword;

        /** 비밀번호 */
        private byte[] passBytes;

        private String alkType;

        private String alkSite;

        private String alkId;

        /** 로그인 아이피 */
        private String remoteIp;

        private boolean checkIp;

        private boolean isAdmin; // admin 검사 여부

        @Builder.Default
        private Integer maxDuplicateCount = 0;

        /** 비밀번호 최대 실패 수 */
        @Builder.Default
        private Integer maxFailCount = 5;

        @Builder.Default
        private Integer lockPeriod = 0; // 잠금 기간 초단위 (0보다 크면 그 시간이 지나면 해제)

        /** 추가적인 파라미터 */
        @Singular
        private Map<String, String> params;

        public Request toDTO() {

            return Request.builder()
                    .authMethod(authMethod)
                    .userId(userId)
                    .password(password)
                    .authCheckOnly(authCheckOnly)
                    .passBytes(passBytes)
                    .alkType(alkType)
                    .alkSite(alkSite)
                    .alkId(alkId)
                    .remoteIp(remoteIp)
                    .checkIp(checkIp)
                    .isAdmin(isAdmin)
                    .maxFailCount(maxFailCount)
                    .lockPeriod(lockPeriod)
                    .maxDuplicateCount(maxDuplicateCount)
                    // .duplicateMethod(duplicateMethod)
                    .params(params != null ? params : new HashMap<>())
                    .build();
        }
    }

    // 로그인 응답 ===============================================

    @Getter
    @ToString(onlyExplicitlyIncluded = true)
    @Builder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {

        /** HR 연결 없이 인증한 기본·시스템 계정인지 나타낸다. */
        private boolean standalone;

        /** 로그인 결과 */
        @Builder.Default
        private boolean valid = false;

        /** 로그인 타입 */
        @Builder.Default
        private String authMethod = CmConst.AuthMethod.IDPW; // IDPW, ALK, ADMIN,

        private String userOid;

        private String compOid;

        private String userId;

        private String twoFactorYn;

        private String loginStatus; // 상태 CHANGE_PW 등등

        private Integer loggedCount; // 이미 동일 로그인된 수 (현재 미포함)

        // private String errorId;

        // private String errorMsg;

        /** 비밀번호 실패 수 */
        @Builder.Default
        private Integer passFailCount = 0;

        /** 비밀번호 최대 실패 수 */
        @Builder.Default
        private Integer maxFailCount = 0;

        @Builder.Default
        private Long passChangedTime = 0L;

        @Builder.Default
        private Long lastLoginTime = 0L;

        @Builder.Default
        private Long preLoginTime = 0L;

        @Builder.Default
        private boolean isChangePw = false;

        /** 중복 로그인 수 초과 */
        @Builder.Default
        private boolean exceedDuplicate = false;

        @Singular
        private Map<String, String> params;

        private CmException exception;

        public Response(boolean valid, String userOid, String userId) {
            this.valid = valid;
            this.userOid = userOid;
            this.userId = userId;
        }
    }

    @Getter
    @Setter
    @ToString(onlyExplicitlyIncluded = true)
    @Builder(toBuilder = true)
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ResponseInput {

        /** 로그인 결과 */
        @Builder.Default
        private boolean valid = false;

        /** 로그인 타입 */
        @Builder.Default
        private String authMethod = CmConst.AuthMethod.IDPW; // IDPW, ALK, ADMIN,

        private String userOid;

        private String compOid;

        private String userId;

        private String twoFactorYn;

        private String loginStatus; // 상태 CHANGE_PW 등등

        private Integer loggedCount; // 이미 동일 로그인된 수 (현재 미포함)

        /** 비밀번호 실패 수 */
        @Builder.Default
        private Integer passFailCount = 0;

        /** 비밀번호 최대 실패 수 */
        @Builder.Default
        private Integer maxFailCount = 0;

        @Builder.Default
        private Long passChangedTime = 0L;

        @Builder.Default
        private Long lastLoginTime = 0L;

        @Builder.Default
        private Long preLoginTime = 0L;

        @Builder.Default
        private boolean isChangePw = false;

        /** 중복 로그인 수 초과 */
        @Builder.Default
        private boolean exceedDuplicate = false;

        @Singular
        private Map<String, String> params;

        private CmException exception;

        public Response toDTO() {

            return Response.builder()
                    .valid(valid)
                    .userOid(userOid)
                    .compOid(compOid)
                    .authMethod(authMethod)
                    .userId(userId)
                    .loginStatus(loginStatus)
                    .twoFactorYn(twoFactorYn)
                    .loggedCount(loggedCount)
                    .isChangePw(isChangePw)
                    .passChangedTime(passChangedTime)
                    .lastLoginTime(lastLoginTime)
                    .preLoginTime(preLoginTime)
                    .params(params != null ? params : new HashMap<>())
                    // .errorId(errorId)
                    // .errorMsg(errorMsg)
                    .passFailCount(passFailCount)
                    .exceedDuplicate(exceedDuplicate)
                    .exception(exception)
                    .build();
        }
    }
}
