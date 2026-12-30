package com.nowone.common.dto;

import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Singular;
import lombok.ToString;

/**
 * 로그인 정보 저장에 필요한 정보
 */
public interface Login {

    @Getter
    @ToString(onlyExplicitlyIncluded = true)
    @Builder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Info {
        private String userOid;

        private String userId;

        private String compOid;

        private String clientOid;

        private String clientId;

        private String authMethod;

        @Singular("data")
        private Map<String, Object> dataMap;

        @SuppressWarnings("unchecked")
        public <T> T get(String name) {

            if (dataMap != null) {
                return null;
            }

            return (T) dataMap.get(name);
        }
    }

    @Getter
    @Setter
    @ToString(onlyExplicitlyIncluded = true)
    @Builder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InfoInput {
        private String userOid;

        private String userId;

        private String compOid;

        private String clientOid;

        private String clientId;

        private String authMethod;

        @Singular("data")
        private Map<String, Object> dataMap;

        @SuppressWarnings("unchecked")
        public <T> T get(String name) {

            if (dataMap != null) {
                return null;
            }

            return (T) dataMap.get(name);
        }

        public Info toDTO() {

            return Info.builder()
                    .userOid(userOid)
                    .userId(userId)
                    .compOid(compOid)
                    .clientOid(clientOid)
                    .clientId(clientId)
                    .authMethod(authMethod)
                    .dataMap(dataMap)
                    .build();
        }
    }

    @Getter
    @ToString(onlyExplicitlyIncluded = true)
    @Builder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Request {

        /** 중복 로그인 수 초과 */
        @Builder.Default
        private boolean exceedDuplicate = false;

        @Builder.Default
        private String duplicateMethod = "LOGOUT"; // 중복 초과시 처리 방법 (마지막 로그아웃(LOGOUT), or 에러 발생(ERROR)

        private String loginDevice; // 로그인 기기 별로 중복 검사 여부 (WEB, MOBILE) NULL이면 전체 검사

        private Info info;
    }

    @Getter
    @Setter
    @ToString(onlyExplicitlyIncluded = true)
    @Builder(toBuilder = true)
    @AllArgsConstructor
    @NoArgsConstructor
    public static class RequestInput {

        /** 중복 로그인 수 초과 */
        @Builder.Default
        private boolean exceedDuplicate = false;

        @Builder.Default
        private String duplicateMethod = "LOGOUT"; // 중복 초과시 처리 방법 (마지막 로그아웃(LOGOUT), or 에러 발생(ERROR)

        private String loginDevice; // 로그인 기기 별로 중복 검사 여부 (WEB, MOBILE) NULL이면 전체 검사

        private InfoInput info;

        public Request toDTO() {

            return Request.builder()
                    .exceedDuplicate(exceedDuplicate)
                    .duplicateMethod(duplicateMethod)
                    .loginDevice(loginDevice)
                    .info(info.toDTO())
                    .build();
        }
    }

    @Getter
    @ToString(onlyExplicitlyIncluded = true)
    @Builder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {

        /** 로그인 결과 */
        @Builder.Default
        private boolean valid = false;

        /** sid */
        private String sid;

        /** 중복 로그인 수 초과 */
        @Builder.Default
        private boolean exceedDuplicate = false;

        @Builder.Default
        private String duplicateMethod = "LOGOUT"; // 중복 초과시 처리 방법 (마지막 로그아웃(LOGOUT), or 에러 발생(ERROR)

        private Info info;

        private List<String> expiredList; // 중복 로그인 만료처리된 sid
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

        /** sid */
        private String sid;

        /** 중복 로그인 수 초과 */
        @Builder.Default
        private boolean exceedDuplicate = false;

        @Builder.Default
        private String duplicateMethod = "LOGOUT"; // 중복 초과시 처리 방법 (마지막 로그아웃(LOGOUT), or 에러 발생(ERROR)

        private Info info;

        private List<String> expiredList; // 중복 로그인 만료처리된 sid

        public Response toDTO() {

            return Response.builder()
                    .valid(valid)
                    .sid(sid)
                    .exceedDuplicate(exceedDuplicate)
                    .duplicateMethod(duplicateMethod)
                    .info(info)
                    .expiredList(expiredList)
                    .build();
        }
    }
}
