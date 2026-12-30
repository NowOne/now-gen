package com.nowone.common.dto;

import com.nowone.cm.exception.CmException;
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
 * AuthCode 인증 검사에 필요한 정보
 */
public class AuthCode {

    // 로그인 요청 ===============================================

    @Getter
    @ToString
    @Builder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Request {

        private String oid;

        private String compOid;

        private String userOid;

        private String userId;

        private String clientOid;

        private String clientId;

        private String sid;

        private String queryString;

        private String customInfo;

        private Long maxExpiredTime;

        /** 추가적인 파라미터 */
        @Singular
        private Map<String, String> params;
    }

    @Getter
    @Setter
    @ToString
    @Builder(toBuilder = true)
    @AllArgsConstructor
    @NoArgsConstructor
    public static class RequestInput {

        private String oid;

        private String compOid;

        private String userOid;

        private String userId;

        private String clientOid;

        private String clientId;

        private String sid;

        private String queryString;

        private String customInfo;

        private String expired;

        private Long maxExpiredTime;

        /** 추가적인 파라미터 */
        @Singular
        private Map<String, String> params;

        public Request toDTO() {

            return Request.builder()
                    .oid(oid)
                    .userOid(userOid)
                    .userId(userId)
                    .clientOid(clientOid)
                    .clientId(clientId)
                    .sid(sid)
                    .queryString(queryString)
                    .customInfo(customInfo)
                    .maxExpiredTime(maxExpiredTime)
                    .params(params != null ? params : new HashMap<>())
                    .build();
        }
    }

    // 로그인 응답 ===============================================

    @Getter
    @ToString
    @Builder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {

        private String oid;

        private String compOid;

        private String userOid;

        private String userId;

        private String clientOid;

        private String clientId;

        private String sid;

        private String queryString;

        private String customInfo;

        private Long expiredTime;

        private String expired;

        @Singular
        private Map<String, String> params;

        private CmException exception;
    }

    @Getter
    @Setter
    @ToString
    @Builder(toBuilder = true)
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ResponseInput {

        private String oid;

        private String compOid;

        private String userOid;

        private String userId;

        private String clientOid;

        private String clientId;

        private String sid;

        private String queryString;

        private String customInfo;

        private Long expiredTime;

        private String expired;

        @Singular
        private Map<String, String> params;

        private CmException exception;

        public Response toDTO() {

            return Response.builder()
                    .oid(oid)
                    .compOid(compOid)
                    .userOid(userOid)
                    .userId(userId)
                    .clientOid(clientOid)
                    .clientId(clientId)
                    .sid(sid)
                    .queryString(queryString)
                    .customInfo(customInfo)
                    .expired(expired)
                    .expiredTime(expiredTime)
                    .params(params != null ? params : new HashMap<>())
                    .build();
        }
    }
}
