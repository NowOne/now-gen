/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:29:42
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

public class CmsContentBoard {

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

        public static final String TYPE = "CmsContentBoard";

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

        private String boardOid;

        private Long sortOrder;

        private String primaryYn;

        /**
         * 조인한 콘텐츠 정보.
         *
         * <p>{@code now_cms_cnt_board.cnt_oid} 로 {@code now_cms_cnt} 를 조인해 채운다.
         * 저장 대상이 아니므로 {@link Input} 에는 없다.</p>
         */
        private String cntTitle;

        private String cntType;

        private String cntStatus;

        private String cntSummary;

        private String ownerUserOid;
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

        private String boardOid;

        private Long sortOrder;

        private String primaryYn;

        /**
         *  Input을 DTO로 변경
         * @return
         */
        public DTO toDTO() {
            return DTO.builder()
                    .cntOid(cntOid)
                    .boardOid(boardOid)
                    .sortOrder(sortOrder)
                    .primaryYn(primaryYn)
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

    /**
     * 게시글 작성 입력.
     *
     * <p>{@code CmsPostCreateInput} 이라는 GraphQL 입력 타입에 대응한다. 콘텐츠 유형과 본문 포맷은
     * 서버 소유 값이므로 이 입력에는 담지 않는다. 소유자·작업자도 서버 컨텍스트에서 얻는다.</p>
     */
    @Getter
    @Setter
    @ToString
    @Builder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PostCreateInput {

        /** 대상 게시판 OID. */
        private String boardOid;

        /** 글 제목. */
        private String cntTitle;

        /** 글 요약. 비우면 서버가 본문 앞부분에서 요약을 만든다. */
        private String cntSummary;

        /** 글 본문 HTML. */
        private String cntBody;

        /** 대표 여부 Y/N. 비우면 N 이다. */
        private String primaryYn;
    }

    /**
     * 게시글 수정 입력.
     *
     * <p>{@code CmsPostUpdateInput} 이라는 GraphQL 입력 타입에 대응한다. 고칠 수 있는 값은 제목과
     * 본문이며, 그 밖의 값은 서버가 이전 라이브 리비전 값을 유지한다.</p>
     */
    @Getter
    @Setter
    @ToString
    @Builder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PostUpdateInput {

        /** 수정할 콘텐츠 OID. */
        private String cntOid;

        /** 대상 게시판 OID. */
        private String boardOid;

        /** 글 제목. */
        private String cntTitle;

        /** 글 요약. 비우면 서버가 본문 앞부분에서 요약을 만든다. */
        private String cntSummary;

        /** 글 본문 HTML. */
        private String cntBody;
    }

    /**
     * 게시글 삭제 입력.
     *
     * <p>{@code CmsPostDeleteInput} 이라는 GraphQL 입력 타입에 대응한다.</p>
     */
    @Getter
    @Setter
    @ToString
    @Builder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PostDeleteInput {

        /** 삭제할 콘텐츠 OID. */
        private String cntOid;

        /** 대상 게시판 OID. */
        private String boardOid;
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
