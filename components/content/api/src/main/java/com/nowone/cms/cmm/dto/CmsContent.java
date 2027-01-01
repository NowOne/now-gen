/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-06 17:45:34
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

public class CmsContent {

    /** 발행 관리 화면에서 확인한 요청, 심사 작업본과 결재 버전. */
    public record ReviewTarget(String approvalOid, String draftRevOid, long version) {}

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

        public static final String TYPE = "CmsContent";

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
     *
     * <p>{@code now_cms_cnt} 테이블의 메타 컬럼과 {@code now_cms_cnt_rev} 테이블의 본문·SEO 컬럼을
     * 함께 담는다.</p>
     *
     * <p>{@link #bodyFormat} 부터 {@link #changeNote} 까지의 9개 필드는 {@code now_cms_cnt} 에 대응
     * 컬럼이 없다. 영속성 계층은 이 필드를 쓰지도 읽지도 않으며, 읽기 시
     * {@code service-default} 가 작업중 리비전({@code draft_rev_oid}) 또는 서비스중 리비전
     * ({@code live_rev_oid}) 에서 가져와 채운다. 따라서 목록 조회에서는 이 필드가 채워지지
     * 않는다.</p>
     */
    @Getter
    @ToString
    @SuperBuilder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DTO extends CmmDTO.DTO {
        private static final long serialVersionUID = 1L;

        /** 저장할 때 확정할 임시 첨부 그룹 OID. 연결 결과는 첨부의 업무 참조에 보관한다. */
        private String attachmentOid;

        private String draftRevOid;

        private String liveRevOid;

        /** 공개 리비전의 마지막 발행 시각. 구버전 이력이 없으면 미상이다. */
        private Long publishedTime;

        private String cntType;

        private String cntStatus;

        private String cntTitle;

        private String cntSummary;

        private String ownerUserOid;

        /** {@code now_cms_cnt_rev.body_format}. 본문 포맷. 서버 기본값은 {@code HTML} 다. */
        private String bodyFormat;

        /** {@code now_cms_cnt_rev.cnt_body}. 콘텐츠 본문. */
        private String cntBody;

        /** {@code now_cms_cnt_rev.meta_json}. 메타데이터 JSON. */
        private String metaJson;

        /** {@code now_cms_cnt_rev.seo_title}. SEO 제목. */
        private String seoTitle;

        /** {@code now_cms_cnt_rev.seo_description}. SEO 설명. */
        private String seoDescription;

        /** {@code now_cms_cnt_rev.canonical_url}. 정규 URL. */
        private String canonicalUrl;

        /** {@code now_cms_cnt_rev.robots}. robots 메타. */
        private String robots;

        /** {@code now_cms_cnt_rev.og_image_media_oid}. OG 이미지 미디어 OID. */
        private String ogImageMediaOid;

        /** {@code now_cms_cnt_rev.change_note}. 리비전 변경 메모. */
        private String changeNote;
    }

    /**
     * Graphql이나 Rsocket을 위한 변경 가능한 DTO
     * 내부에 toDTO 메소드를 가지고 있음
     *
     * <p>{@link DTO} 와 마찬가지로 {@code now_cms_cnt_rev} 의 본문·SEO 컬럼 9개를 담는다. 이
     * 필드들은 콘텐츠 저장 경로에서 새 리비전을 만들 때 사용된다.</p>
     */
    @Getter
    @Setter
    @ToString
    @SuperBuilder(toBuilder = true)
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Input extends CmmDTO.Input {
        private static final long serialVersionUID = 1L;

        /** 저장할 때 확정할 임시 첨부 그룹 OID. 연결 결과는 첨부의 업무 참조에 보관한다. */
        private String attachmentOid;

        private String draftRevOid;

        private String liveRevOid;

        private String cntType;

        private String cntStatus;

        private String cntTitle;

        private String cntSummary;

        private String ownerUserOid;

        /** {@code now_cms_cnt_rev.body_format}. 본문 포맷. 비어 있으면 서버가 기본값을 넣는다. */
        private String bodyFormat;

        /** {@code now_cms_cnt_rev.cnt_body}. 콘텐츠 본문. */
        private String cntBody;

        /** {@code now_cms_cnt_rev.meta_json}. 메타데이터 JSON. */
        private String metaJson;

        /** {@code now_cms_cnt_rev.seo_title}. SEO 제목. */
        private String seoTitle;

        /** {@code now_cms_cnt_rev.seo_description}. SEO 설명. */
        private String seoDescription;

        /** {@code now_cms_cnt_rev.canonical_url}. 정규 URL. */
        private String canonicalUrl;

        /** {@code now_cms_cnt_rev.robots}. robots 메타. */
        private String robots;

        /** {@code now_cms_cnt_rev.og_image_media_oid}. OG 이미지 미디어 OID. */
        private String ogImageMediaOid;

        /** {@code now_cms_cnt_rev.change_note}. 리비전 변경 메모. */
        private String changeNote;

        /**
         * Input을 DTO로 변경
         * @return
         */
        public DTO toDTO() {
            return DTO.builder()
                    .attachmentOid(attachmentOid)
                    .draftRevOid(draftRevOid)
                    .liveRevOid(liveRevOid)
                    .cntType(cntType)
                    .cntStatus(cntStatus)
                    .cntTitle(cntTitle)
                    .cntSummary(cntSummary)
                    .ownerUserOid(ownerUserOid)
                    .bodyFormat(bodyFormat)
                    .cntBody(cntBody)
                    .metaJson(metaJson)
                    .seoTitle(seoTitle)
                    .seoDescription(seoDescription)
                    .canonicalUrl(canonicalUrl)
                    .robots(robots)
                    .ogImageMediaOid(ogImageMediaOid)
                    .changeNote(changeNote)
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
     * 리뷰 요청 입력.
     *
     * <p>리뷰 제출·승인·반려 operation 의 입력이다. {@code CmsContentReviewRequest} 라는 GraphQL
     * 입력 타입에 대응한다.</p>
     *
     * <p>리뷰 처리자({@code reviewer_oid})와 이전·결과 상태({@code from_status} · {@code to_status})는
     * 서버가 현재 상태에서 계산한다. 이 클래스는 그 값들을 담지 않으므로 클라이언트가 이력 값을
     * 위조할 수 없다. {@link DTO} 처럼 {@code CmmDTO.Input} 을 상속하지 않는 이유다.</p>
     */
    @Getter
    @Setter
    @ToString
    @Builder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReviewRequest {

        /** 대상 콘텐츠 OID. */
        private String cntOid;

        /** 리뷰 피드백. 반려 시 필수다. */
        private String feedback;

        /** 공통 결재를 사용하는 회사의 승인·반려에 필요하다. */
        private ReviewTarget reviewTarget;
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
