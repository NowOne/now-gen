/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-06 17:45:34
 */

package com.nowone.cms.graphql.service.impl;

import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchColumn;
import com.nowone.cm.data.search.SearchGroup;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentMediaRef;
import com.nowone.cms.cmm.dto.CmsContentPubEvent;
import com.nowone.cms.cmm.dto.CmsContentReview;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import com.nowone.cms.graphql.service.CmsContentGqlService;
import com.nowone.cms.persistence.CmsContentRepository;
import com.nowone.cms.service.CmsContentMediaRefService;
import com.nowone.cms.service.CmsContentPubEventService;
import com.nowone.cms.service.CmsContentRevisionService;
import com.nowone.cms.service.CmsContentService;
import com.nowone.cms.service.CmsContentTaxonService;
import com.nowone.cms.service.CmsReviewFlow;
import com.nowone.hr.inter.HrUserInfoInterService;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service("defaultCmsContentGqlService")
public class DefaultCmsContentGqlService extends AbstractGqlService<CmsContent.DTO, String>
        implements CmsContentGqlService {

    protected final CmsContentService cmsContentService;

    protected final CmsContentTaxonService cmsContentTaxonService;

    private final CmsContentPubEventService cmsContentPubEventService;
    private final CmsContentRevisionService cmsContentRevisionService;
    private final Optional<HrUserInfoInterService> hrUserInfoInterService;
    private final CmAccessChecker gqlAmAccessChecker;
    private final CmsContentMediaRefService cmsContentMediaRefService;

    public DefaultCmsContentGqlService(
            CmsContentService cmsContentService,
            CmsContentTaxonService cmsContentTaxonService,
            CmsContentPubEventService cmsContentPubEventService,
            CmsContentRevisionService cmsContentRevisionService,
            @Qualifier("gqlAmAccessChecker") CmAccessChecker gqlAmAccessChecker,
            Optional<HrUserInfoInterService> hrUserInfoInterService,
            CmsContentMediaRefService cmsContentMediaRefService) {
        super(cmsContentService);
        this.cmsContentMediaRefService = cmsContentMediaRefService;

        this.cmsContentService = cmsContentService;

        this.cmsContentTaxonService = cmsContentTaxonService;
        this.cmsContentPubEventService = cmsContentPubEventService;
        this.cmsContentRevisionService = cmsContentRevisionService;
        this.hrUserInfoInterService = hrUserInfoInterService;
        this.gqlAmAccessChecker = gqlAmAccessChecker;
    }

    @Override
    public Page posts(String title, String board, String view, String kind, int page, int size, String user) {
        Predicate<String> allowed = op -> allowed(user, op);
        boolean trash = allowed.test("CmsContentQuery.get") && allowed.test("CmsContentMutation.remove");
        boolean boards = allowed.test("CmsBoardQuery.list");
        boolean publish = allowed.test("CmsContentQuery.publication");
        if (!allowed.test("CmsContentQuery.listWithPage")
                || ("TRASH".equals(view) && !trash)
                || (!boards && !board.isEmpty())
                || (!publish && List.of("PUBLISHED", "SCHEDULED").contains(view))) {
            throw new CmException(CmErrorCode.ACCESS_DENIED);
        }
        if (page < 0
                || size < 1
                || size > 100
                || page > Integer.MAX_VALUE / size
                || title.length() > 500
                || !List.of("", "POST", "PAGE", "DOC").contains(kind)
                || !List.of("", "DRAFT", "REVIEW", "PUBLISHED", "SCHEDULED", "TRASH")
                        .contains(view)) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"posts"});
        }
        CmsContentRepository.ListPage result =
                cmsContentService.posts(title.trim(), board, view, kind, page * size, size);
        List<String> authors = result.rows().stream()
                .map(CmsContent.DTO::getOwnerUserOid)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<String, String> names = authors.isEmpty()
                ? Map.of()
                : hrUserInfoInterService
                        .map(service -> service.listNames(authors))
                        .orElse(Map.of());
        List<Post> rows = result.rows().stream()
                .map(row -> new Post(
                        row.getOid(),
                        row.getCntTitle(),
                        row.getCntType(),
                        row.getOwnerUserOid() == null ? null : names.get(row.getOwnerUserOid()),
                        row.getDraftRevOid(),
                        row.getUpdateTime(),
                        boards ? result.boards().getOrDefault(row.getOid(), List.of()) : List.of(),
                        publish && !"TRASH".equals(view) ? publication(row, user, false) : null))
                .toList();
        boolean get = allowed.test("CmsContentQuery.get");
        List<String> histories = Stream.of("CmsContentRevision", "CmsContentReview", "CmsContentPubEvent")
                .filter(entity -> allowed.test(entity + "Query.listWithPage") && allowed.test(entity + "Query.get"))
                .toList();
        return new Page(
                rows,
                result.total(),
                allowed.test("CmsContentMutation.add"),
                get && allowed.test("CmsContentMutation.edit"),
                get,
                trash
                        && allowed.test("CmsContentMutation.trash")
                        && allowed.test("CmsContentMutation.stopPublication")
                        && allowed.test("CmsContentPubEventMutation.cancel"),
                trash,
                trash
                        && allowed.test("CmsContentMutation.recover")
                        && allowed.test("CmsContentMutation.edit")
                        && allowed.test("CmsContentPubEventMutation.cancel"),
                publish,
                boards,
                histories);
    }

    private static final List<String> TRASH_STATES = List.of("DELETED", "TRASHED");

    @Override
    public CmsContent.DTO get(String oid) {
        CmsContent.DTO row = super.get(oid);
        return row != null && row.getItemStatus() != null && TRASH_STATES.contains(row.getItemStatus()) ? null : row;
    }

    /** 일반 조회는 요청자가 OR 검색을 사용해도 휴지통 상태를 제외한다. */
    private SearchParam outsideTrash(SearchParam param, String field) {
        SearchParam input = param == null ? SearchParam.builder().build() : param;
        SearchColumn visible = new SearchColumn(field, TRASH_STATES, OpType.NOT_IN);
        SearchGroup group = new SearchGroup(
                false, List.of(visible), input.getGroup() == null ? List.of() : List.of(input.getGroup()));
        return input.toBuilder().group(group).build();
    }

    @Override
    public List<CmsContent.DTO> list(SearchParam param) {
        return super.list(outsideTrash(param, "itemStatus"));
    }

    @Override
    public PageResult<CmsContent.DTO> listWithPage(SearchParam param) {
        return super.listWithPage(outsideTrash(param, "itemStatus"));
    }

    @Override
    public Long count(SearchParam param) {
        return super.count(outsideTrash(param, "itemStatus"));
    }

    @Override
    public Long countAll() {
        return count(null);
    }

    @Override
    public Publication publication(String cntOid, String operatorOid) {
        CmsContent.DTO content = cmsContentService.getContent(cntOid);
        if (content == null || !"ENABLED".equals(content.getItemStatus())) {
            return null;
        }

        return publication(content, operatorOid, true);
    }

    // 목록은 버전 번호가 필요 없어 본문이 포함된 리비전의 추가 조회를 생략한다.
    private Publication publication(CmsContent.DTO content, String operatorOid, boolean versions) {
        String cntOid = content.getOid();
        CmsContentPubEvent.DTO pending = cmsContentPubEventService.activeSchedule(cntOid);
        CmsContent.DTO live = cmsContentService.getLiveContent(cntOid);
        String liveOid = live == null ? null : live.getLiveRevOid();
        String draftOid = content.getDraftRevOid();
        boolean post = CmsConst.ContentType.POST.equals(content.getCntType());
        boolean draft = CmsConst.ContentStatus.DRAFT.equals(content.getCntStatus());
        boolean review = CmsConst.ContentStatus.REVIEW.equals(content.getCntStatus());
        boolean reviewable = !post
                && (pending == null
                        || (CmsConst.PubStatus.WAITING.equals(pending.getPubStatus())
                                && Objects.equals(pending.getRevOid(), draftOid)));
        boolean reviewer = reviewable && review && !Objects.equals(operatorOid, content.getOwnerUserOid());
        CmsReviewFlow.Access access = reviewer && versions ? cmsContentService.reviewAccess(content) : null;
        boolean canReview = reviewer
                && (access == null || access.allowed())
                && allowed(operatorOid, "CmsContentMutation.approveReview")
                && allowed(operatorOid, "CmsContentMutation.rejectReview");
        boolean failed = pending != null && CmsConst.PubStatus.FAILED.equals(pending.getPubStatus());
        String errorCode = failed ? failureCode(pending) : null;
        boolean enabled = cmsContentPubEventService.schedulingEnabled();
        // 화면에는 실제 GraphQL 명령과 동일한 AM 경로의 판정을 사용한다. 실행 시 공통 Aspect에서 다시 검사한다.
        return new Publication(
                content.getCntType(),
                content.getCntStatus(),
                content.getCntTitle(),
                draftOid,
                versions ? version(cntOid, draftOid) : null,
                liveOid,
                versions ? version(cntOid, liveOid) : null,
                !versions || pending == null ? null : version(cntOid, pending.getRevOid()),
                pending == null
                        ? null
                        : new PublicationEvent(
                                pending.getOid(),
                                pending.getRevOid(),
                                pending.getPubStatus(),
                                pending.getScheduledTime(),
                                errorCode,
                                failed ? failureMessage(errorCode) : null),
                enabled,
                pending == null && (draft || review) && allowed(operatorOid, "CmsContentPubEventMutation.schedule"),
                post
                        && pending == null
                        && (draft || review)
                        && allowed(operatorOid, "CmsContentMutation.publishImmediately"),
                reviewable && draft && allowed(operatorOid, "CmsContentMutation.submitReview"),
                canReview,
                canReview && access != null ? access.target() : null,
                pending != null
                        && CmsConst.PubStatus.isAllowedTransition(pending.getPubStatus(), CmsConst.PubStatus.CANCELED)
                        && allowed(operatorOid, "CmsContentPubEventMutation.cancel"),
                failed && enabled && allowed(operatorOid, "CmsContentPubEventMutation.requeue"),
                liveOid != null && allowed(operatorOid, "CmsContentMutation.stopPublication"));
    }

    // 워커의 기존 PUBLISH_FAILED 이력에서 알려진 업무 오류만 노출한다. DB 예외 원문은 전달하지 않는다.
    private String failureCode(CmsContentPubEvent.DTO event) {
        if ("CLAIM_TIMEOUT".equals(event.getErrorCode())) {
            return "CLAIM_TIMEOUT";
        }
        return switch (String.valueOf(event.getErrorMessage())) {
            case CmsConst.PubEventError.CONTENT_STATUS_INVALID -> CmsConst.PubEventError.CONTENT_STATUS_INVALID;
            case CmsConst.PubEventError.REVISION_NOT_FOUND -> CmsConst.PubEventError.REVISION_NOT_FOUND;
            default -> CmsConst.PubEventError.PUBLISH_FAILED;
        };
    }

    private String failureMessage(String code) {
        return switch (code) {
            case "CLAIM_TIMEOUT" -> "예약 처리가 15분 동안 완료되지 않았습니다. 발행 상태를 확인하고 다시 시도하세요.";
            case CmsConst.PubEventError.CONTENT_STATUS_INVALID -> "게시할 수 없는 상태입니다. 글과 검토 상태를 확인한 뒤 다시 시도하세요.";
            case CmsConst.PubEventError.REVISION_NOT_FOUND -> "예약한 버전을 찾을 수 없습니다. 예약을 취소하고 작업본을 다시 예약하세요.";
            default -> "예약 발행 중 오류가 발생했습니다. 공개본을 확인한 뒤 다시 시도하세요.";
        };
    }

    private boolean allowed(String operatorOid, String operation) {
        return gqlAmAccessChecker.check(operatorOid, "GQL:" + operation);
    }

    private Integer version(String cntOid, String revOid) {
        if (revOid == null) {
            return null;
        }
        CmsContentRevision.DTO revision = cmsContentRevisionService.get(revOid);
        return revision != null && cntOid.equals(revision.getCntOid()) ? revision.getVersionNo() : null;
    }

    @Override
    public CmsContent.DTO publishImmediately(String oid, String operatorOid, String draftRevOid) {
        return cmsContentService.publishImmediately(oid, operatorOid, draftRevOid);
    }

    @Override
    public CmsContent.DTO stopPublication(String oid, String liveRevOid) {
        return cmsContentPubEventService.stopPublication(oid, liveRevOid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 콘텐츠의 리비전 이력을 버전 오름차순으로 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 버전 오름차순 리비전 목록
     */
    @Override
    public List<CmsContentRevision.DTO> listRevisions(String cntOid) {
        return get(cntOid) == null ? List.of() : cmsContentService.listRevisions(cntOid);
    }

    /**
     * 콘텐츠의 리뷰 이력을 입력 시각 오름차순으로 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 입력 시각 오름차순 리뷰 이력 목록
     */
    @Override
    public List<CmsContentReview.DTO> listReviews(String cntOid) {
        return get(cntOid) == null ? List.of() : cmsContentService.listReviews(cntOid);
    }

    /**
     * 콘텐츠를 리뷰에 제출한다.
     *
     * @param cntOid 대상 콘텐츠 OID
     * @param reviewerOid 리뷰 처리자 OID
     * @return 갱신된 콘텐츠
     */
    @Override
    public CmsContent.DTO submitReview(String cntOid, String reviewerOid) {
        return cmsContentService.submitReview(cntOid, reviewerOid);
    }

    /**
     * 리뷰를 승인한다.
     *
     * @param cntOid 대상 콘텐츠 OID
     * @param reviewerOid 리뷰 처리자 OID
     * @param feedback 승인 메모
     * @param target 화면에서 확인한 공통 결재 대상
     * @return 갱신된 콘텐츠
     */
    @Override
    public CmsContent.DTO approveReview(
            String cntOid, String reviewerOid, String feedback, CmsContent.ReviewTarget target) {
        return cmsContentService.approveReview(cntOid, reviewerOid, feedback, target);
    }

    /**
     * 리뷰를 반려한다.
     *
     * @param cntOid 대상 콘텐츠 OID
     * @param reviewerOid 리뷰 처리자 OID
     * @param feedback 반려 사유
     * @param target 화면에서 확인한 공통 결재 대상
     * @return 갱신된 콘텐츠
     */
    @Override
    public CmsContent.DTO rejectReview(
            String cntOid, String reviewerOid, String feedback, CmsContent.ReviewTarget target) {
        return cmsContentService.rejectReview(cntOid, reviewerOid, feedback, target);
    }

    @Override
    public PageResult<CmsContent.DTO> listWithPageByTaxon(SearchParam searchParam) {
        return cmsContentTaxonService.listContentByTaxon(outsideTrash(searchParam, "cmsContent.itemStatus"));
    }

    @Override
    public CmsContent.DTO restore(String oid, String revisionOid, String draftRevOid, String operatorOid) {
        require(
                operatorOid,
                "CmsContentQuery.get",
                "CmsContentQuery.revisions",
                "CmsContentMutation.edit",
                "CmsContentMutation.restore");
        require(operatorOid, "CmsContentPubEventMutation.cancel");
        return recovery(() -> cmsContentService.restore(oid, revisionOid, draftRevOid, operatorOid));
    }

    private void require(String user, String... operations) {
        for (String operation : operations)
            if (!allowed(user, operation)) throw new CmException(CmErrorCode.ACCESS_DENIED);
    }

    private CmsContent.DTO recovery(java.util.function.Supplier<CmsContent.DTO> command) {
        try {
            return command.get();
        } catch (CmException failure) {
            String key = failure.getMsgNameId();
            if (key != null
                    && List.of("draftRevisionConflict", "recoveryRouteConflict", "recoveryMediaUnavailable")
                            .contains(key))
                throw failure.toBuilder()
                        .errorId(key)
                        .msgId("error.public.fallback")
                        .build();
            throw failure;
        }
    }

    @Override
    public CmsContent.DTO remove(CmsContent.DTO dto) {
        require(
                dto.getUpdateUser(),
                "CmsContentMutation.trash",
                "CmsContentQuery.get",
                "CmsContentMutation.remove",
                "CmsContentMutation.stopPublication",
                "CmsContentPubEventMutation.cancel");
        return super.remove(dto);
    }

    @Override
    public CmsContent.DTO trash(String oid, String draftRevOid, Long updateTime, String user) {
        require(
                user,
                "CmsContentQuery.get",
                "CmsContentMutation.trash",
                "CmsContentMutation.remove",
                "CmsContentMutation.stopPublication",
                "CmsContentPubEventMutation.cancel");
        return recovery(() -> cmsContentService.trash(oid, draftRevOid, updateTime, user));
    }

    @Override
    public CmsContent.DTO recover(String oid, String draftRevOid, Long updateTime, String user) {
        require(
                user,
                "CmsContentQuery.get",
                "CmsContentMutation.recover",
                "CmsContentMutation.edit",
                "CmsContentMutation.remove",
                "CmsContentPubEventMutation.cancel");
        return recovery(() -> cmsContentService.recover(oid, draftRevOid, updateTime, user));
    }

    @Override
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public List<Version> history(String oid, String user) {
        require(user, "CmsContentQuery.get", "CmsContentQuery.revisions", "CmsContentQuery.history");
        CmsContent.DTO current = cmsContentService.getContent(oid);
        if (current == null || !"ENABLED".equals(current.getItemStatus()))
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        List<CmsContentRevision.DTO> versions = cmsContentService.listRevisions(oid).stream()
                .filter(v -> oid.equals(v.getCntOid()) && "ENABLED".equals(v.getItemStatus()))
                .toList();
        List<String> authors = versions.stream()
                .map(CmsContentRevision.DTO::getInsertUser)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<String, String> names = authors.isEmpty()
                ? Map.of()
                : hrUserInfoInterService.map(hr -> hr.listNames(authors)).orElse(Map.of());
        Map<String, List<CmsContentMediaRef.DTO>> refs = allowed(user, "CmsContentMediaRefQuery.listByRevision")
                ? cmsContentMediaRefService.listByContent(oid).stream()
                        .filter(ref -> ref.getRevOid() != null && "ENABLED".equals(ref.getItemStatus()))
                        .collect(java.util.stream.Collectors.groupingBy(CmsContentMediaRef.DTO::getRevOid))
                : Map.of();
        return versions.stream()
                .map(v -> {
                    List<CmsContentMediaRef.DTO> media = refs.getOrDefault(v.getOid(), List.of());
                    String file = media.stream()
                            .filter(r -> r.getFieldKey().matches("editor_(public|private)_file"))
                            .map(CmsContentMediaRef.DTO::getMediaOid)
                            .findFirst()
                            .orElse(null);
                    List<String> images = media.stream()
                            .filter(r -> r.getFieldKey().matches("editor_(public|private)_body"))
                            .map(CmsContentMediaRef.DTO::getMediaOid)
                            .toList();
                    return new Version(
                            v.getOid(),
                            oid,
                            v.getItemStatus(),
                            v.getVersionNo(),
                            v.getCntTitle(),
                            v.getCntSummary(),
                            v.getCntBody(),
                            v.getBodyFormat(),
                            v.getOgImageMediaOid(),
                            v.getChangeNote(),
                            v.getInsertTime(),
                            v.getInsertUser(),
                            v.getInsertUser() == null ? null : names.get(v.getInsertUser()),
                            file,
                            images);
                })
                .toList();
    }
}
