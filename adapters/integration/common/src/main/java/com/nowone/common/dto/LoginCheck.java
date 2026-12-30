package com.nowone.common.dto;

import com.nowone.cm.exception.CmException;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

public class LoginCheck {

    // 로그인 검사 요청 ===============================================

    @Getter
    @ToString(onlyExplicitlyIncluded = true)
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Request {

        /** 로그인 아이디 */
        private String sid;

        /** 로그인 아이피 */
        private String remoteIp;

        private boolean checkIp;

        private Integer nextAge; // 다음 검사 시간

        /** 추가적인 파라미터 */
        private String params;
    }

    @Getter
    @Setter
    @ToString(onlyExplicitlyIncluded = true)
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class RequestInput {

        /** 로그인 아이디 */
        private String sid;

        /** 로그인 아이피 */
        private String remoteIp;

        private boolean checkIp;

        @Builder.Default
        private Integer nextAge = 0; // 다음 검사 시간

        /** 추가적인 파라미터 */
        private String params;

        public Request toDTO() {

            return Request.builder()
                    .sid(sid)
                    .remoteIp(remoteIp)
                    .checkIp(checkIp)
                    .nextAge(nextAge)
                    .params(params)
                    .build();
        }
    }

    // 로그인 검사 응답 ===============================================

    @Getter
    @ToString(onlyExplicitlyIncluded = true)
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {

        /** 로그인 결과 */
        private boolean valid;

        private String sid;

        private String loginIp;

        private CmException exception;

        @Builder.Default
        private Long nextExpiredTime = -1L;

        @Builder.Default
        private Long maxExpiredTime = -1L;

        public Response(boolean valid, String sid) {
            this.valid = valid;
            this.sid = sid;
        }
    }

    @Getter
    @Setter
    @ToString(onlyExplicitlyIncluded = true)
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ResponseInput {

        /** 로그인 결과 */
        private boolean valid;

        private String sid;

        private String loginIp;

        private CmException exception;

        @Builder.Default
        private Long nextExpiredTime = -1L;

        @Builder.Default
        private Long maxExpiredTime = -1L;

        public Response toDTO() {

            return Response.builder()
                    .valid(valid)
                    .sid(sid)
                    .loginIp(loginIp)
                    .nextExpiredTime(nextExpiredTime)
                    .maxExpiredTime(maxExpiredTime)
                    .exception(exception)
                    .build();
        }
    }
}
