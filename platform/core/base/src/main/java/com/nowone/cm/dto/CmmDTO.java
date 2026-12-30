package com.nowone.cm.dto;

import com.nowone.cm.exception.CmException;
import java.io.Serializable;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Singular;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

public class CmmDTO {

    /**
     * 모든 컬럼이 Entity에 사용되지는 않는다.
     * 필요한 컬럼을 Entity에서 사용하고 필요없는 컬럼은 참고용으로 사용
     */
    @Getter
    @ToString
    @EqualsAndHashCode(
            of = {"oid"},
            callSuper = false)
    @SuperBuilder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DTO implements Serializable {
        private static final long serialVersionUID = 1L;

        protected String oid;

        protected String compOid;

        protected String itemStatus;

        protected String insertUser;

        protected Long insertTime;

        protected String updateUser;

        protected Long updateTime;

        protected String deleteUser;

        protected Long deleteTime;

        /**
         * 로그인한 사용자 아이디. 공통으로 보내 지는 컬럼.
         * 필요하면 insertUser와 updateUser에서 사용.
         * 각 Entity의 필요한 컬럼에 보내주기 위한 데이터
         */
        protected String loginOid;
    }

    /**
     * 모든 컬럼이 Entity에 사용되지는 않는다.
     * 필요한 컬럼을 Entity에서 사용하고 필요없는 컬럼은 참고용으로 사용
     */
    @Getter
    @Setter
    @ToString
    @EqualsAndHashCode(
            of = {"oid"},
            callSuper = false)
    @SuperBuilder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Input implements Serializable {
        private static final long serialVersionUID = 1L;

        protected String oid;

        protected String compOid;

        protected String itemStatus;

        protected String insertUser;

        protected Long insertTime;

        protected String updateUser;

        protected Long updateTime;

        protected String deleteUser;

        protected Long deleteTime;

        /**
         * 로그인한 사용자 아이디. 공통으로 보내 지는 컬럼.
         * 필요하면 insertUser와 updateUser에서 사용.
         * 각 Entity의 필요한 컬럼에 보내주기 위한 데이터
         */
        protected String loginOid;
    }

    @Getter
    @Setter
    @ToString
    @Builder(toBuilder = true)
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Holder {

        @Singular("data")
        private Map<String, Object> dataMap;

        @SuppressWarnings("unchecked")
        public <T> T get(String name) {

            if (dataMap == null) {
                return null;
            }

            return (T) dataMap.get(name);
        }
        /*
        public Holder set(String name, Object obj) {
        	if(name == null || obj == null) {
        		return this;
        	}

        	dataMap.put(name, obj);

        	return this;
        }
        */

    }

    /**
     * 네트워크 상의 응답 (Rsocket)
     * Get Set이 모두 필요
     */
    @Getter
    @Setter
    @ToString
    @Builder(toBuilder = true)
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Request<T> {

        private T data;

        @Singular
        private Map<String, String> params;

        public String getParam(String name) {
            if (params == null) {
                return null;
            }

            return params.get(name);
        }

        public Request(T data) {
            this.data = data;
        }
    }

    /**
     * 네트워크 상의 응답 (Rsocket)
     * Get Set이 모두 필요
     */
    @Getter
    @Setter
    @ToString
    @Builder(toBuilder = true)
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Response<T> {

        private T data;

        private boolean success; // 성공 여부

        private String errorId;

        private String errorMsg;

        /** 다국어 멘세지 코드 */
        private String msgId;

        /** 에러 메세지 추가 정보 */
        private String[] msgArgs;

        /** 검사하는 필드 이름 id */
        private String msgNameId;

        private int statusCode;

        @Singular
        private Map<String, String> params;

        public String getParam(String name) {
            if (params == null) {
                return null;
            }

            return params.get(name);
        }

        public CmException toException() {
            return CmException.builder()
                    .errorId(errorId)
                    .message(errorMsg)
                    .msgId(msgId)
                    .msgArgs(msgArgs)
                    .msgNameId(msgNameId)
                    .statusCode(statusCode)
                    .build();
        }

        public Response(T data) {
            this.success = true;
            this.data = data;
        }

        public Response(boolean valid, T data) {
            this.success = valid;
            this.data = data;
        }

        public Response(String errorId, String errorMsg) {
            this.success = false;
            this.errorId = errorId;
            this.errorMsg = errorMsg;
        }

        public Response(boolean success, String errorId, String errorMsg) {
            this.success = success;
            this.errorId = errorId;
            this.errorMsg = errorMsg;
        }

        public Response(CmException ce) {
            this.success = false;
            this.errorId = ce.getErrorId();
            this.errorMsg = ce.getMessage();
            this.msgId = ce.getMsgId();
            this.msgArgs = ce.getMsgArgs();
            this.msgNameId = ce.getMsgNameId();
            this.statusCode = ce.getStatusCode();
        }
    }
}
