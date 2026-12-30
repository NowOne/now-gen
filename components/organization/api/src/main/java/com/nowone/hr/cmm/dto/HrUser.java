/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-04 13:17:54
 */

package com.nowone.hr.cmm.dto;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.event.abst.AbstractEvent;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

public class HrUser {

    /**
     * Entity Event
     *
     *
     */
    @Getter
    @ToString(onlyExplicitlyIncluded = true)
    @SuperBuilder(toBuilder = true)
    public static class Event extends AbstractEvent<DTO> {
        public static final String ADD = CmConst.Event.ADD; // 입력
        public static final String EDIT = CmConst.Event.EDIT; // 수정
        public static final String REMOVE = CmConst.Event.REMOVE; // 삭제
        public static final String ROLLBACK = CmConst.Event.ROLLBACK; // 롤백

        public static final String ID_RELEASED = "ID_RELEASED";

        public static final String TYPE = "HrUser";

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

        private String userStatus;

        private String division;

        private String deptOid;

        private String userName;

        private String familyName;

        private String givenName;

        private String middleName;

        private String userAlias;

        private String userEmail;

        private String userEmailEnc;

        private String emailVfYn;

        private String handPhone;

        private String handPhoneEnc;

        private String phoneVfYn;

        private String userGender;

        private String birthDay;

        private String personalEmail;

        private String personalEmailEnc;

        private String homePhone;

        private String homePhoneEnc;

        private String positionOid;

        private String positionName;

        private String gradeOid;

        private String gradeName;

        private String dutyOid;

        private String dutyName;

        private String userPicture;

        private String userLocale;

        private String userNote;

        private String syncYn;

        private String syncSource;

        private String delUserId;

        private String firstStr;

        private String secondStr;

        private String thirdStr;

        protected boolean isYn(String value) {
            if (value == null) return false;

            return CmConst.YES.equalsIgnoreCase(value);
        }

        public boolean isUse() {
            return CmConst.ItemStatus.ENABLED.equals(itemStatus);
        }

        // 추가 ===================================
        protected List<HrUserMeta.DTO> metaList;

        protected List<HrGroupUser.DTO> deptList;

        public boolean isEmailVerified() {
            return isYn(emailVfYn);
        }

        public boolean isPhoneVerified() {
            return isYn(phoneVfYn);
        }

        public boolean isSync() {
            return isYn(syncYn);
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

        private String userStatus;

        private String division;

        private String deptOid;

        private String userName;

        private String familyName;

        private String givenName;

        private String middleName;

        private String userAlias;

        private String userEmail;

        private String userEmailEnc;

        private String emailVfYn;

        private String handPhone;

        private String handPhoneEnc;

        private String phoneVfYn;

        private String userGender;

        private String birthDay;

        private String personalEmail;

        private String personalEmailEnc;

        private String homePhone;

        private String homePhoneEnc;

        private String positionOid;

        private String positionName;

        private String gradeOid;

        private String gradeName;

        private String dutyOid;

        private String dutyName;

        private String userPicture;

        private String userLocale;

        private String userNote;

        private String syncYn;

        private String syncSource;

        private String delUserId;

        private String firstStr;

        private String secondStr;

        private String thirdStr;

        // 추가 ===================================
        private List<HrUserMeta.Input> metaList;

        private List<HrGroupUser.Input> deptList;

        private List<HrUserMeta.DTO> toMetaListDTO() {
            List<HrUserMeta.DTO> list = new ArrayList<>();
            if (metaList == null) {
                return list;
            }

            for (HrUserMeta.Input input : metaList) {
                list.add(input.toDTO());
            }

            return list;
        }

        private List<HrGroupUser.DTO> toDeptListDTO() {
            List<HrGroupUser.DTO> list = new ArrayList<>();
            if (deptList == null) {
                return list;
            }

            for (HrGroupUser.Input input : deptList) {
                list.add(input.toDTO());
            }

            return list;
        }

        /**
         *  Input을 DTO로 변경
         * @return
         */
        public DTO toDTO() {
            return DTO.builder()
                    .oid(oid)
                    .compOid(compOid)
                    .userId(userId)
                    .userStatus(userStatus)
                    .division(division)
                    .deptOid(deptOid)
                    .userName(userName)
                    .familyName(familyName)
                    .givenName(givenName)
                    .middleName(middleName)
                    .userAlias(userAlias)
                    .userEmail(userEmail)
                    .userEmailEnc(userEmailEnc)
                    .emailVfYn(emailVfYn)
                    .handPhone(handPhone)
                    .handPhoneEnc(handPhoneEnc)
                    .phoneVfYn(phoneVfYn)
                    .userGender(userGender)
                    .birthDay(birthDay)
                    .personalEmail(personalEmail)
                    .personalEmailEnc(personalEmailEnc)
                    .homePhone(homePhone)
                    .homePhoneEnc(homePhoneEnc)
                    .positionOid(positionOid)
                    .positionName(positionName)
                    .gradeOid(gradeOid)
                    .gradeName(gradeName)
                    .dutyOid(dutyOid)
                    .dutyName(dutyName)
                    .userPicture(userPicture)
                    .userLocale(userLocale)
                    .userNote(userNote)
                    .syncYn(syncYn)
                    .syncSource(syncSource)
                    .delUserId(delUserId)
                    .firstStr(firstStr)
                    .secondStr(secondStr)
                    .thirdStr(thirdStr)
                    .itemStatus(itemStatus)
                    .insertUser(insertUser)
                    .insertTime(insertTime)
                    .updateUser(updateUser)
                    .updateTime(updateTime)
                    .deleteUser(deleteUser)
                    .deleteTime(deleteTime)
                    .metaList(toMetaListDTO())
                    .deptList(toDeptListDTO())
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
