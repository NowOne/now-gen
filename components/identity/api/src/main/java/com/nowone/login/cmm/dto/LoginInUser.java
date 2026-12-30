/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-16 11:45:01
 */

package com.nowone.login.cmm.dto;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.event.abst.AbstractEvent;
import java.io.Serializable;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

public class LoginInUser {

    /**
     * Entity Event
     */
    @Getter
    @ToString
    @SuperBuilder(toBuilder = true)
    public static class Event extends AbstractEvent<DTO> {
        public static final String ADD = CmConst.Event.ADD; // 입력
        public static final String EDIT = CmConst.Event.EDIT; // 수정
        public static final String REMOVE = CmConst.Event.REMOVE; // 삭제

        public static final String TYPE = "LoginInUser";

        public Event(String eventType) {
            this(eventType, null);
        }

        public Event(String eventType, DTO dto) {
            this(eventType, dto, null);
        }

        public Event(String eventType, DTO dto, DTO paramDTO) {
            this(eventType, dto, paramDTO, null);
        }

        public Event(String eventType, DTO dto, DTO paramDTO, Map<String, Object> data) {
            super(eventType, dto, paramDTO, data);
        }

        @Override
        public String getTargetType() {
            return TYPE;
        }

        @Override
        public String getTargetOid() {

            if (dto == null) {
                return null;
            }

            return dto.getOid();
        }
    }

    /**
     * Entity ID
     */
    @Getter
    @EqualsAndHashCode
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Id implements Serializable {
        private static final long serialVersionUID = 1L;

        private String oid;
    }

    /**
     * 변경 불가능한 DTO
     */
    @Getter
    @ToString
    @SuperBuilder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DTO extends CmmDTO.DTO {
        private static final long serialVersionUID = 1L;

        private String userOid;

        private String clientOid;

        private String loginIp;

        private String authMethod;

        private String loginDevice;

        private String onceId;

        private String sessionId;

        private String deviceId;

        private String bwsEncValue;

        private String loginParam;

        private String expiredYn;

        private Long expiredTime;

        private String expiredCause;

        private Long startTime;

        private Integer nextAge;

        private Long nextExpiredTime;

        private Long maxExpiredTime;

        private Long lastConnTime;

        private String firstStr;

        private String secondStr;

        private String thirdStr;

        private String fourthStr;

        private String fifthStr;

        private String customInfo;

        protected boolean isYn(String value) {
            if (value == null) return false;

            return CmConst.YES.equalsIgnoreCase(value);
        }

        public boolean isUse() {
            return CmConst.ItemStatus.ENABLED.equals(itemStatus);
        }

        // 추가 =======================
        public boolean isExpired() {
            return isYn(expiredYn);
        }
    }

    /**
     * Graphql이나 Rsocket을 위한 변경 가능한 DTO
     * 내부에 toDTO 메소드를 가지고 있음
     */
    @Getter
    @Setter
    @ToString
    @SuperBuilder(toBuilder = true)
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Input extends CmmDTO.Input {
        private static final long serialVersionUID = 1L;

        private String userOid;

        private String clientOid;

        private String loginIp;

        private String authMethod;

        private String loginDevice;

        private String onceId;

        private String sessionId;

        private String deviceId;

        private String bwsEncValue;

        private String loginParam;

        private String expiredYn;

        private Long expiredTime;

        private String expiredCause;

        private Long startTime;

        private Integer nextAge;

        private Long nextExpiredTime;

        private Long maxExpiredTime;

        private Long lastConnTime;

        private String firstStr;

        private String secondStr;

        private String thirdStr;

        private String fourthStr;

        private String fifthStr;

        private String customInfo;

        /**
         *  Input을 DTO로 변경
         * @return
         */
        public DTO toDTO() {
            return DTO.builder()
                    .oid(oid)
                    .compOid(compOid)
                    .userOid(userOid)
                    .clientOid(clientOid)
                    .loginIp(loginIp)
                    .authMethod(authMethod)
                    .loginDevice(loginDevice)
                    .onceId(onceId)
                    .sessionId(sessionId)
                    .deviceId(deviceId)
                    .bwsEncValue(bwsEncValue)
                    .loginParam(loginParam)
                    .expiredYn(expiredYn)
                    .expiredTime(expiredTime)
                    .expiredCause(expiredCause)
                    .startTime(startTime)
                    .nextAge(nextAge)
                    .nextExpiredTime(nextExpiredTime)
                    .maxExpiredTime(maxExpiredTime)
                    .lastConnTime(lastConnTime)
                    .firstStr(firstStr)
                    .secondStr(secondStr)
                    .thirdStr(thirdStr)
                    .fourthStr(fourthStr)
                    .fifthStr(fifthStr)
                    .customInfo(customInfo)
                    .itemStatus(itemStatus)
                    .insertUser(insertUser)
                    .insertTime(insertTime)
                    .updateUser(updateUser)
                    .updateTime(updateTime)
                    .deleteUser(deleteUser)
                    .deleteTime(deleteTime)
                    .build();
        }
    }

    // RSocket 등 다른 서버에 요청및 응답에 사용하는 DTO ===============

    @Getter
    @ToString
    @Builder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Request implements Serializable {
        private static final long serialVersionUID = 1L;

        private DTO dto;

        private Map<String, String> params;
    }

    @Getter
    @Setter
    @ToString
    @Builder(toBuilder = true)
    @AllArgsConstructor
    @NoArgsConstructor
    public static class RequestInput implements Serializable {

        private static final long serialVersionUID = 1L;

        private DTO dto;

        private Map<String, String> params;

        public Request toDTO() {

            return Request.builder().dto(dto).params(params).build();
        }
    }

    @Getter
    @ToString
    @Builder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response implements Serializable {
        private static final long serialVersionUID = 1L;

        /** 결과 */
        private boolean valid;

        private DTO dto;

        private Map<String, String> params;

        private Map<String, Object> errorMap;

        public Response(DTO dto) {
            this.valid = true;
            this.dto = dto;
        }

        public Response(boolean valid, DTO dto) {
            this.valid = valid;
            this.dto = dto;
        }

        public Response(boolean valid, DTO dto, Map<String, String> params) {
            this.valid = valid;
            this.dto = dto;
            this.params = params;
        }

        public Response(Map<String, Object> errorMap) {
            this.valid = false;
            this.errorMap = errorMap;
        }
    }

    @Getter
    @Setter
    @ToString
    @Builder(toBuilder = true)
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ResponseInput implements Serializable {
        private static final long serialVersionUID = 1L;

        /** 결과 */
        private boolean valid;

        private DTO dto;

        private Map<String, String> params;

        private Map<String, Object> errorMap;

        public Response toDTO() {

            return Response.builder()
                    .valid(valid)
                    .dto(dto)
                    .params(params)
                    .errorMap(errorMap)
                    .build();
        }
    }
}
