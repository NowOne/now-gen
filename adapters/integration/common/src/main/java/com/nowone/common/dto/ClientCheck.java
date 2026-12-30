package com.nowone.common.dto;

import com.nowone.ct.cmm.dto.CtClient;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

public class ClientCheck {

    // Client  검사 요청 ===============================================

    @Getter
    @ToString
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Request {

        /** 클라이언트 고유 아이디 */
        private String clientOid;

        /** 클라이언트  아이디 */
        private String clientId;

        private String clientSecret;

        private String grantType;

        /** 검사할 사용자 아이디 */
        private String userOid;

        /** 검사 아이피 */
        private String remoteIp;

        /** redirect uri */
        private String redirectUri;

        /** 아이피 검사 여부 */
        private boolean checkIp;

        /** 사용자 검사 여부 */
        private boolean checkUser;

        /** redirect uri 검사 여부 */
        private boolean checkUri;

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

        /** 클라이언트 고유 아이디 */
        private String clientOid;

        /** 클라이언트  아이디 */
        private String clientId;

        private String clientSecret;

        private String grantType;

        /** 검사할 사용자 아이디 */
        private String userOid;

        /** 로그인 아이피 */
        private String remoteIp;

        /** redirect uri */
        private String redirectUri;

        /** 아이피 검사 여부 */
        private boolean checkIp;

        /** 사용자 검사 여부 */
        private boolean checkUser;

        /** redirect uri 검사 여부 */
        private boolean checkUri;

        /** 추가적인 파라미터 */
        private String params;

        public Request toDTO() {

            return Request.builder()
                    .clientId(clientId)
                    .clientSecret(clientSecret)
                    .userOid(userOid)
                    .remoteIp(remoteIp)
                    .grantType(grantType)
                    .redirectUri(redirectUri)
                    .checkIp(checkIp)
                    .checkUser(checkUser)
                    .checkUri(checkUri)
                    .params(params)
                    .build();
        }
    }

    // Client 검사 응답 ===============================================

    @Getter
    @ToString
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {

        /** 검사 결과 */
        private boolean valid;

        private CtClient.DTO client;

        private Map<String, String> uriMap;
    }

    @Getter
    @Setter
    @ToString
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ResponseInput {

        /** 검사  결과 */
        private boolean valid;

        private String loginIp;

        private CtClient.DTO client;

        private Map<String, String> uriMap;

        public Response toDTO() {

            return Response.builder().valid(valid).client(client).uriMap(uriMap).build();
        }
    }
}
