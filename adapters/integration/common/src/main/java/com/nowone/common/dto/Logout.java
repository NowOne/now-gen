package com.nowone.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

public class Logout {

    // 로그아웃 요청 ===============================================

    @Getter
    @ToString
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Request {

        /** 로그아웃 아이디 */
        private String sid;

        /** 로그인 아이피 */
        private String remoteIp;

        private boolean checkIp;

        /** 추가적인 파라미터 */
        private String params;
    }

    @Getter
    @Setter
    @ToString
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class RequestInput {

        /** 로그아웃 아이디 */
        private String sid;

        /** 로그인 아이피 */
        private String remoteIp;

        private boolean checkIp;

        /** 추가적인 파라미터 */
        private String params;

        public Request toDTO() {

            return Request.builder()
                    .sid(sid)
                    .remoteIp(remoteIp)
                    .checkIp(checkIp)
                    .params(params)
                    .build();
        }
    }

    // 로그아웃 응답 ===============================================

    @Getter
    @ToString
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {

        /** 로그아웃 결과 */
        private boolean valid;

        private String sid;

        private String loginIp;

        public Response(boolean valid, String sid) {
            this.valid = valid;
            this.sid = sid;
        }
    }

    @Getter
    @Setter
    @ToString
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ResponseInput {

        /** 로그아웃 결과 */
        private boolean valid;

        private String sid;

        private String loginIp;

        public Response toDTO() {

            return Response.builder().valid(valid).sid(sid).loginIp(loginIp).build();
        }
    }
}
