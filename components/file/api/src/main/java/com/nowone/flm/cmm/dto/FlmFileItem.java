/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-05 17:02:25
 */

package com.nowone.flm.cmm.dto;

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

public class FlmFileItem {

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

        public static final String TYPE = "FlmFileItem";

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

        private String fileOid;

        private String itemName;

        private String itemExt;

        private String contentType;

        private Long fileSize;

        private String fileHash;

        private String thumbnailPath;

        private String storageType;

        private String storageBucket;

        private String storageKey;

        private String textContent;

        private String uploadStatus;

        private String scanStatus;

        private String parseStatus;

        private Integer imageWidth;

        private Integer imageHeight;

        private Long videoDuration;

        private Integer pageCount;

        private Integer versionNo;
        private String sourceType;
        private String sourceId;
        private String sourceVersion;
        private String sourceUri;
        private Long sourceModifiedTime;

        protected boolean isYn(String value) {
            if (value == null) return false;

            return "Y".equalsIgnoreCase(value);
        }

        public boolean isUse() {
            return CmConst.ItemStatus.ENABLED.equals(itemStatus);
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

        private String fileOid;

        private String itemName;

        private String itemExt;

        private String contentType;

        private Long fileSize;

        private String fileHash;

        private String thumbnailPath;

        private String storageType;

        private String storageBucket;

        private String storageKey;

        private String textContent;

        private String uploadStatus;

        private String scanStatus;

        private String parseStatus;

        private Integer imageWidth;

        private Integer imageHeight;

        private Long videoDuration;

        private Integer pageCount;

        private Integer versionNo;
        private String sourceType;
        private String sourceId;
        private String sourceVersion;
        private String sourceUri;
        private Long sourceModifiedTime;

        /**
         *  Input을 DTO로 변경
         * @return
         */
        public DTO toDTO() {
            // 외부 입력은 서버 검사 결과를 대체할 수 없다.
            if (scanStatus != null) {
                throw new IllegalArgumentException("scanStatus");
            }
            return DTO.builder()
                    .oid(oid)
                    .compOid(compOid)
                    .fileOid(fileOid)
                    .itemName(itemName)
                    .itemExt(itemExt)
                    .contentType(contentType)
                    .fileSize(fileSize)
                    .fileHash(fileHash)
                    .thumbnailPath(thumbnailPath)
                    .storageType(storageType)
                    .storageBucket(storageBucket)
                    .storageKey(storageKey)
                    .textContent(textContent)
                    .uploadStatus(uploadStatus)
                    .parseStatus(parseStatus)
                    .imageWidth(imageWidth)
                    .imageHeight(imageHeight)
                    .videoDuration(videoDuration)
                    .pageCount(pageCount)
                    .versionNo(versionNo)
                    .sourceType(sourceType)
                    .sourceId(sourceId)
                    .sourceVersion(sourceVersion)
                    .sourceUri(sourceUri)
                    .sourceModifiedTime(sourceModifiedTime)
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
