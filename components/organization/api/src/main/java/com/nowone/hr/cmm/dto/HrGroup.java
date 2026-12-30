/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 16:03:40
 */

package com.nowone.hr.cmm.dto;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.dto.CmmTree;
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

public class HrGroup {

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
        public static final String PATH_CHANGE = CmConst.Event.PATH_CHANGE; // 패스 변경
        public static final String USE_YN_CHANGE = CmConst.Event.USE_YN_CHANGE; // 사용여부 변경

        public static final String TYPE = "HrGroup";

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
    public static class DTO extends CmmTree.DTO {
        private static final long serialVersionUID = 1L;

        private String groupType;

        private String groupId;

        private String groupName;

        private String ownerOid;

        private String groupNote;

        private String syncYn;

        private String syncSource;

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

        protected List<HrGroupMeta.DTO> metaList;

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
    @ToString
    @SuperBuilder(toBuilder = true)
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Input extends CmmTree.Input {
        private static final long serialVersionUID = 1L;

        private String groupType;

        private String groupId;

        private String groupName;

        private String ownerOid;

        private String groupNote;

        private String syncYn;

        private String syncSource;

        private String firstStr;

        private String secondStr;

        private String thirdStr;

        // 추가 ===================================
        protected List<HrGroupMeta.Input> metaList;

        private List<HrGroupMeta.DTO> toMetaListDTO() {
            List<HrGroupMeta.DTO> list = new ArrayList<>();
            if (metaList == null) {
                return list;
            }

            for (HrGroupMeta.Input input : metaList) {
                list.add(input.toDTO());
            }

            return list;
        }

        public boolean isRoot() {
            return CmmTree.isRoot(parentOid);
        }

        /**
         *  Input을 DTO로 변경
         * @return
         */
        public DTO toDTO() {
            return DTO.builder()
                    .oid(oid)
                    .compOid(compOid)
                    .parentOid(parentOid)
                    .groupType(groupType)
                    .groupId(groupId)
                    .groupName(groupName)
                    .ownerOid(ownerOid)
                    .fullPath(fullPath)
                    .groupNote(groupNote)
                    .sortOrder(sortOrder)
                    .nodeDepth(nodeDepth)
                    .syncYn(syncYn)
                    .syncSource(syncSource)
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
