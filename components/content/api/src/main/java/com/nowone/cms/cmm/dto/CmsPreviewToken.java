/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:27
 */

package com.nowone.cms.cmm.dto;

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

public class CmsPreviewToken {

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

        public static final String TYPE = "CmsPreviewToken";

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

        private String cntOid;

        private String cntLocale;

        private String cntPath;

        private String tokenHash;

        private Long expireTime;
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

        private String cntOid;

        private String cntLocale;

        private String cntPath;

        private String tokenHash;

        private Long expireTime;

        /**
         *  Input을 DTO로 변경
         * @return
         */
        public DTO toDTO() {
            return DTO.builder()
                    .cntOid(cntOid)
                    .cntLocale(cntLocale)
                    .cntPath(cntPath)
                    .tokenHash(tokenHash)
                    .expireTime(expireTime)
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

    /**
     * 미리보기 토큰 발급 결과.
     *
     * <p>토큰 <b>원문</b>은 이 DTO 를 통해서만 노출된다. 원문은 발급 응답에서 한 번만
     * 확인할 수 있고 DB에는 SHA-256 해시만 저장되므로 재발급 없이 복원할 수 없다.</p>
     *
     * <p>{@code tokenHash} 는 이 DTO 에 담지 않는다(§5.10.2).</p>
     */
    @Getter
    @ToString
    @SuperBuilder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Issued implements Serializable {
        private static final long serialVersionUID = 1L;

        /** 토큰 원문. 발급 응답에서만 노출된다. */
        @ToString.Exclude
        private String token;

        /** 대상 콘텐츠 OID. */
        private String cntOid;

        /** 미리보기 로케일. */
        private String cntLocale;

        /** 미리보기 경로 범위. */
        private String cntPath;

        /** 만료 시각 (epoch millis). */
        private Long expireTime;
    }

    /**
     * 미리보기 토큰 검증 결과.
     *
     * <p>검증에 성공한 경우에만 반환된다. 토큰 해시는 노출하지 않는다(§5.10.7).</p>
     */
    @Getter
    @ToString
    @SuperBuilder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Validated implements Serializable {
        private static final long serialVersionUID = 1L;

        /** 대상 콘텐츠 OID. */
        private String cntOid;

        /** 미리보기 로케일. */
        private String cntLocale;

        /** 미리보기 경로 범위. */
        private String cntPath;

        /** 만료 시각 (epoch millis). */
        private Long expireTime;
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
