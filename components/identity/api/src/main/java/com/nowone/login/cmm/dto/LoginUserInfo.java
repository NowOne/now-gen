/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-16 10:43:25
 */

package com.nowone.login.cmm.dto;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.event.abst.AbstractEvent;
import com.nowone.login.cmm.constant.LoginConst;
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

public class LoginUserInfo {

    /**
     * Entity Event
     */
    @Getter
    @ToString(onlyExplicitlyIncluded = true)
    @SuperBuilder(toBuilder = true)
    public static class Event extends AbstractEvent<DTO> {
        public static final String ADD = CmConst.Event.ADD; // 입력
        public static final String EDIT = CmConst.Event.EDIT; // 수정
        public static final String REMOVE = CmConst.Event.REMOVE; // 삭제

        public static final String TYPE = "LoginUserInfo";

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
    @ToString(onlyExplicitlyIncluded = true)
    @SuperBuilder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DTO extends CmmDTO.DTO {
        private static final long serialVersionUID = 1L;

        private String userId;

        private String password;

        private String passwordSalt;

        private String loginStatus;

        private String loginEncValue;

        private String twoFactorYn;

        private String lockedYn;

        private Long lockedTime;

        /** 업무 사용자의 상태로부터 동기화된 로그인 가능 여부. */
        private String hrAccessYn;

        /** 명시적으로 N인 기본·시스템 계정만 HR 조회 없이 인증한다. */
        private String hrLinkedYn;

        private Integer passFailCount;

        private Long passFailTime;

        private Long passChangedTime;

        private Long lastLoginTime;

        private Long preLoginTime;

        private Integer loggedCount;

        private Long loginStartTime;

        private Long loginEndTime;

        protected boolean isYn(String value) {
            if (value == null) return false;

            return CmConst.YES.equalsIgnoreCase(value);
        }

        public boolean isStandalone() {
            return CmConst.NO.equals(hrLinkedYn);
        }

        public boolean isUse() {
            return CmConst.ItemStatus.ENABLED.equals(itemStatus);
        }

        // 추가 =======================

        public boolean isLocked() {
            return isYn(lockedYn);
        }

        public LoginConst.Status getStatus() {
            return LoginConst.Status.valueOf(loginStatus);
        }
    }

    /**
     * Graphql이나 Rsocket을 위한 변경 가능한 DTO
     * 내부에 toDTO 메소드를 가지고 있음
     */
    @Getter
    @Setter
    @ToString(onlyExplicitlyIncluded = true)
    @SuperBuilder(toBuilder = true)
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Input extends CmmDTO.Input {
        private static final long serialVersionUID = 1L;

        private String userId;

        private String password;

        private String passwordSalt;

        private String loginStatus;

        private String loginEncValue;

        private String twoFactorYn;

        private String lockedYn;

        private Long lockedTime;

        private Integer passFailCount;

        private Long passFailTime;

        private Long passChangedTime;

        private Long lastLoginTime;

        private Long preLoginTime;

        private Integer loggedCount;

        private Long loginStartTime;

        private Long loginEndTime;

        /**
         *  Input을 DTO로 변경
         * @return
         */
        public DTO toDTO() {
            return DTO.builder()
                    .oid(oid)
                    .compOid(compOid)
                    .userId(userId)
                    .password(password)
                    .passwordSalt(passwordSalt)
                    .loginStatus(loginStatus)
                    .loginEncValue(loginEncValue)
                    .twoFactorYn(twoFactorYn)
                    .lockedYn(lockedYn)
                    .lockedTime(lockedTime)
                    .passFailCount(passFailCount)
                    .passFailTime(passFailTime)
                    .passChangedTime(passChangedTime)
                    .lastLoginTime(lastLoginTime)
                    .preLoginTime(preLoginTime)
                    .loggedCount(loggedCount)
                    .loginStartTime(loginStartTime)
                    .loginEndTime(loginEndTime)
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
    @ToString(onlyExplicitlyIncluded = true)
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
    @ToString(onlyExplicitlyIncluded = true)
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
    @ToString(onlyExplicitlyIncluded = true)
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
    @ToString(onlyExplicitlyIncluded = true)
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
