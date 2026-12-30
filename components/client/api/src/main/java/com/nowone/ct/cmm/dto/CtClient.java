/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-12 22:36:09
 */

package com.nowone.ct.cmm.dto;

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

public class CtClient {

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

        public static final String TYPE = "CtClient";

        public Event(String eventType) {
            this(eventType, null);
        }

        public Event(String eventType, DTO dto) {
            this(eventType, dto, null);
        }

        public Event(String eventType, DTO dto, DTO beforeDTO) {
            this(eventType, dto, beforeDTO, null);
        }

        public Event(String eventType, DTO dto, DTO beforeDTO, Map<String, Object> data) {
            super(eventType, dto, beforeDTO, data);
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

        private String groupOid;

        private String clientId;

        private String clientSecret;

        private String clientName;

        private String clientApp;

        private String clientType;

        private String grantTypes;

        private String checkUriYn;

        private String checkIpYn;

        private String checkUserYn;

        private String twoFactorYn;

        private Long clientValidTime;

        private Integer maxLoginCount;

        private Integer nextAge;

        private Integer maxAge;

        private Long startTime;

        private Long endTime;

        private Long sortOrder;

        private String eamYn;

        private String httpLink;

        private String customType;

        private String firstStr;

        private String secondStr;

        private String thirdStr;

        private String fourthStr;

        private String fifthStr;

        private String sixthStr;

        protected boolean isYn(String value) {
            if (value == null) return false;

            return "Y".equalsIgnoreCase(value);
        }

        public boolean isUse() {
            return CmConst.ItemStatus.ENABLED.equals(itemStatus);
        }

        // 추가 ==========================

        public boolean isCheckUser() {
            return isYn(checkUserYn);
        }

        public boolean isCheckIp() {
            return isYn(checkIpYn);
        }

        public boolean isCheckUri() {
            return isYn(checkUriYn);
        }

        public boolean isEam() {
            return isYn(eamYn);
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

        private String groupOid;

        private String clientId;

        private String clientSecret;

        private String clientName;

        private String clientApp;

        private String clientType;

        private String grantTypes;

        private String checkUriYn;

        private String checkIpYn;

        private String checkUserYn;

        private String twoFactorYn;

        private Long clientValidTime;

        private Integer maxLoginCount;

        private Integer nextAge;

        private Integer maxAge;

        private Long startTime;

        private Long endTime;

        private Long sortOrder;

        private String eamYn;

        private String httpLink;

        private String customType;

        private String firstStr;

        private String secondStr;

        private String thirdStr;

        private String fourthStr;

        private String fifthStr;

        private String sixthStr;

        private String useYn;

        /**
         *  Input을 DTO로 변경
         * @return
         */
        public DTO toDTO() {
            return DTO.builder()
                    .groupOid(groupOid)
                    .clientId(clientId)
                    .clientSecret(clientSecret)
                    .clientName(clientName)
                    .clientApp(clientApp)
                    .clientType(clientType)
                    .grantTypes(grantTypes)
                    .checkUriYn(checkUriYn)
                    .checkIpYn(checkIpYn)
                    .checkUserYn(checkUserYn)
                    .twoFactorYn(twoFactorYn)
                    .clientValidTime(clientValidTime)
                    .maxLoginCount(maxLoginCount)
                    .nextAge(nextAge)
                    .maxAge(maxAge)
                    .startTime(startTime)
                    .endTime(endTime)
                    .sortOrder(sortOrder)
                    .eamYn(eamYn)
                    .httpLink(httpLink)
                    .customType(customType)
                    .firstStr(firstStr)
                    .secondStr(secondStr)
                    .thirdStr(thirdStr)
                    .fourthStr(fourthStr)
                    .fifthStr(fifthStr)
                    .sixthStr(sixthStr)
                    .oid(oid)
                    .compOid(compOid)
                    .itemStatus(itemStatus)
                    .insertUser(insertUser)
                    .insertTime(insertTime)
                    .updateUser(updateUser)
                    .updateTime(updateTime)
                    .deleteUser(deleteUser)
                    .deleteTime(deleteTime)
                    .loginOid(loginOid)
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
