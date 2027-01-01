/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-06 17:45:34
 */

package com.nowone.cms.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.AttachmentLink;
import com.nowone.cm.service.AttachmentMedia;
import com.nowone.cm.service.AttachmentReadAccess;
import com.nowone.cm.service.NoticeCenter;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentMediaRef;
import com.nowone.cms.cmm.dto.CmsContentPubEvent;
import com.nowone.cms.cmm.dto.CmsContentReview;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import com.nowone.cms.cmm.util.CmsSceneValidator;
import com.nowone.cms.persistence.CmsContentPubEventRepository;
import com.nowone.cms.persistence.CmsContentRepository;
import com.nowone.cms.persistence.CmsContentReviewRepository;
import com.nowone.cms.persistence.CmsContentRevisionRepository;
import com.nowone.cms.persistence.CmsContentTaxonRepository;
import com.nowone.cms.service.CmsContentReviewService;
import com.nowone.cms.service.CmsContentRevisionService;
import com.nowone.cms.service.CmsContentService;
import com.nowone.cms.service.util.CmsContentGuard;
import com.nowone.cms.service.util.CmsPubEventGuard;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultCmsContentService")
public class DefaultCmsContentService extends AbstractCmService<CmsContent.DTO, String, CmsContentRepository>
        implements CmsContentService, AttachmentReadAccess {

    /** 관리자 즉시 발행이 남기는 리뷰 이력 메모. */
    private static final String IMMEDIATE_PUBLISH_FEEDBACK = "관리자 즉시 발행";

    protected final CmsContentRevisionRepository revisionRepository;

    protected final CmsContentReviewRepository reviewRepository;

    protected final CmsContentRevisionService revisionService;

    protected final CmsContentReviewService reviewService;

    protected final EventPublisher eventPublisher;

    /** 콘텐츠 수정 시 활성 분류 매핑의 리비전을 따라가게 하는 매핑 저장소. */
    protected final CmsContentTaxonRepository cmsContentTaxonRepository;

    private com.nowone.cms.service.CmsReviewFlow reviewFlow;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void setReviewFlow(com.nowone.cms.service.CmsReviewFlow reviewFlow) {
        this.reviewFlow = reviewFlow;
    }

    private final CmsContentPubEventRepository cmsContentPubEventRepository;

    private final com.nowone.cms.service.CmsContentMediaRefService mediaRefs;

    private final org.springframework.beans.factory.ObjectProvider<com.nowone.cm.service.AttachmentMedia>
            attachmentMedia;

    private final Optional<AttachmentLink> attachments;
    private final Optional<NoticeCenter> notices;

    public DefaultCmsContentService(
            IdGenerator idGenerator,
            CmsContentRepository cmsContentRepository,
            CmsContentRevisionRepository revisionRepository,
            CmsContentReviewRepository reviewRepository,
            CmsContentRevisionService revisionService,
            CmsContentReviewService reviewService,
            EventPublisher eventPublisher,
            CmsContentTaxonRepository cmsContentTaxonRepository,
            CmsContentPubEventRepository cmsContentPubEventRepository) {
        this(
                idGenerator,
                cmsContentRepository,
                revisionRepository,
                reviewRepository,
                revisionService,
                reviewService,
                eventPublisher,
                cmsContentTaxonRepository,
                cmsContentPubEventRepository,
                Optional.empty(),
                Optional.empty());
    }

    public DefaultCmsContentService(
            IdGenerator idGenerator,
            CmsContentRepository cmsContentRepository,
            CmsContentRevisionRepository revisionRepository,
            CmsContentReviewRepository reviewRepository,
            CmsContentRevisionService revisionService,
            CmsContentReviewService reviewService,
            EventPublisher eventPublisher,
            CmsContentTaxonRepository cmsContentTaxonRepository,
            CmsContentPubEventRepository cmsContentPubEventRepository,
            Optional<AttachmentLink> attachments,
            Optional<NoticeCenter> notices) {
        this(
                idGenerator,
                cmsContentRepository,
                revisionRepository,
                reviewRepository,
                revisionService,
                reviewService,
                eventPublisher,
                cmsContentTaxonRepository,
                cmsContentPubEventRepository,
                attachments,
                notices,
                null,
                null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultCmsContentService(
            IdGenerator idGenerator,
            CmsContentRepository cmsContentRepository,
            CmsContentRevisionRepository revisionRepository,
            CmsContentReviewRepository reviewRepository,
            CmsContentRevisionService revisionService,
            CmsContentReviewService reviewService,
            EventPublisher eventPublisher,
            CmsContentTaxonRepository cmsContentTaxonRepository,
            CmsContentPubEventRepository cmsContentPubEventRepository,
            Optional<AttachmentLink> attachments,
            Optional<NoticeCenter> notices,
            com.nowone.cms.service.CmsContentMediaRefService cmsContentMediaRefService,
            org.springframework.beans.factory.ObjectProvider<com.nowone.cm.service.AttachmentMedia> attachmentMedia) {
        super(idGenerator, cmsContentRepository);

        this.mediaRefs = cmsContentMediaRefService;
        this.attachmentMedia = attachmentMedia;
        this.cmsContentPubEventRepository = cmsContentPubEventRepository;
        this.attachments = attachments;
        this.notices = notices;
        this.revisionRepository = revisionRepository;
        this.reviewRepository = reviewRepository;
        this.revisionService = revisionService;
        this.reviewService = reviewService;
        this.eventPublisher = eventPublisher;
        this.cmsContentTaxonRepository = cmsContentTaxonRepository;
    }

    /**
     * 콘텐츠와 최초 리비전을 하나의 트랜잭션으로 저장한다.
     *
     * <p>리비전은 DBML 상 필수이므로 항상 새 리비전 1건을 만들고 작업중 리비전 포인터를 이동시킨다.
     * 서비스중 리비전 포인터는 변경하지 않는다.</p>
     *
     * @param dto 저장할 콘텐츠. 콘텐츠 OID 는 없어야 한다
     * @return 저장된 콘텐츠
     */
    @Override
    @Transactional
    public CmsContent.DTO add(CmsContent.DTO dto) {
        return save(dto, true);
    }

    /**
     * 콘텐츠와 새 리비전을 하나의 트랜잭션으로 저장한다.
     *
     * <p>기존 리비전을 덮어쓰지 않고 다음 버전의 리비전을 만든다. 작업중 리비전 포인터가 새
     * 리비전으로 이동하며 서비스중 리비전 포인터는 변경하지 않는다.</p>
     *
     * @param dto 수정할 콘텐츠. 콘텐츠 OID 가 있어야 한다
     * @return 저장된 콘텐츠
     */
    @Override
    @Transactional
    public CmsContent.DTO edit(CmsContent.DTO dto) {
        return save(dto, false);
    }

    /**
     * 콘텐츠 저장 경로의 공통 처리.
     *
     * <p>리비전 insert 와 포인터 갱신이 하나의 서비스 트랜잭션에 있으므로, 리비전 insert 가
     * 실패하면 포인터와 메타가 함께 롤백된다. 버전 번호 할당도 함께 롤백되므로 실패한 저장은
     * 번호를 소비하지 않는다.</p>
     *
     * @param command 저장 명령
     * @param creating 최초 저장인지 수정인지
     * @return 저장된 콘텐츠
     */
    private CmsContent.DTO save(CmsContent.DTO command, boolean creating) {
        CmsContentGuard.validateSaveCommand(command);

        if (creating) {
            CmsContentGuard.assertNewContent(command.getOid());
        } else {
            CmsContentGuard.assertExistingContent(command.getOid());
        }

        /*
         * SCENE 콘텐츠는 일반 저장 경로가 항상 새 작업(DRAFT) 리비전을 만들므로 작성용(초안 허용)
         * 검증을 적용한다(§22.2). 본문 포맷은 Scene JSON 이므로 JSON 이어야 한다.
         */
        assertSceneBodyFormat(command);
        if (CmsConst.ContentType.SCENE.equals(command.getCntType())) {
            CmsSceneValidator.validateAuthoring(command.getCntBody());
        }

        String compOid = command.getCompOid();
        String userOid = command.getOwnerUserOid();
        String contentOid = creating ? newOid() : command.getOid();

        CmsContent.DTO before = null;
        if (!creating) {
            before = repository.getForUpdate(contentOid);
            CmsContentGuard.assertOwned(before);
            CmsContentPubEvent.DTO reservation = cmsContentPubEventRepository.active(contentOid);
            if (reservation != null && CmsConst.PubStatus.WAITING.equals(reservation.getPubStatus())) {
                throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"pendingReview"});
            }
            CmsContentGuard.assertEditable(before);
            CmsContentGuard.assertDraftUnchanged(command.getDraftRevOid(), before.getDraftRevOid());
        }

        int versionNo = nextVersionNo(creating ? null : contentOid);

        if (command.getCntBody() != null
                && java.util.regex.Pattern.compile("(?i)data\\s*:[^,]{0,150};\\s*base64\\s*,")
                        .matcher(command.getCntBody())
                        .find()) throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"cntBody"});
        CmsContentRevision.DTO savedRevision =
                revisionRepository.add(buildRevision(command, contentOid, compOid, userOid, versionNo));

        CmsContent.DTO savedContent;
        if (creating) {
            savedContent = repository.add(command.toBuilder()
                    .oid(contentOid)
                    .ownerUserOid(userOid)
                    .cntStatus(CmsConst.ContentStatus.DRAFT)
                    .liveRevOid(null)
                    .draftRevOid(savedRevision.getOid())
                    .itemStatus(CmConst.ItemStatus.ENABLED)
                    .insertUser(userOid)
                    .updateUser(userOid)
                    .build());
        } else {
            CmsContent.DTO updated = before.toBuilder()
                    .cntTitle(command.getCntTitle())
                    .cntSummary(command.getCntSummary())
                    .cntStatus(CmsConst.ContentStatus.DRAFT)
                    .draftRevOid(savedRevision.getOid())
                    .updateUser(userOid)
                    .build();

            CmsContentGuard.assertLivePointerUnchanged(before.getLiveRevOid(), updated.getLiveRevOid());

            savedContent = repository.edit(updated);

            /*
             * 활성 분류 매핑이 지금 수정하는 리비전을 따라가도록 같은 트랜잭션에서 옮긴다.
             * 관리자 화면의 분류별 목록은 매핑의 rev_oid 로 리비전 내용을 찾기 때문이다.
             */
            cmsContentTaxonRepository.updateRevOidByCntOid(contentOid, savedRevision.getOid(), DateUtil.currentTime());
        }

        String traceId = (command.getAttachmentOid() == null ? "cms-save-" : CmsConst.ATTACHMENT_EVENT_PREFIX)
                + savedRevision.getOid();
        if (command.getAttachmentOid() != null) {
            attachments
                    .orElseThrow(() -> new CmException("attachmentOid", CmErrorCode.DATA_VALIDATE_ERROR))
                    .confirm(command.getAttachmentOid(), "CMS", contentOid, userOid);
            notices.ifPresent(center -> center.enqueue(
                    new NoticeCenter.Message(
                            compOid, traceId, NoticeCenter.Level.NORMAL, "첨부 저장 완료", "콘텐츠와 첨부 파일이 함께 저장되었습니다.", 0),
                    List.of(userOid)));
        }

        Map<String, Object> correlation = Map.of("traceId", traceId);
        eventPublisher.publish(new CmsContent.Event(
                creating ? CmsContent.Event.ADD : CmsContent.Event.EDIT, savedContent, before, correlation));
        eventPublisher.publish(
                new CmsContentRevision.Event(CmsContentRevision.Event.ADD, savedRevision, null, correlation));

        return applyRevision(savedContent, savedRevision);
    }

    /**
     * 콘텐츠의 리비전 이력을 버전 오름차순으로 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 버전 오름차순 리비전 목록
     */
    @Override
    @Transactional(readOnly = true)
    public List<CmsContentRevision.DTO> listRevisions(String cntOid) {
        CmsContentGuard.assertOwned(repository.get(cntOid));

        return revisionService.listByContent(cntOid);
    }

    /**
     * 콘텐츠를 조회하고 작업중 리비전의 본문을 채운다.
     *
     * <p>단건 조회만 본문·SEO 를 채운다. 목록 조회는 N+1 조회와 본문 TEXT 로딩을 피하기 위해
     * 채우지 않는다.</p>
     *
     * @param oid 조회할 콘텐츠 OID
     * @return 콘텐츠. 없으면 null
     */
    @Override
    @Transactional(readOnly = true)
    public CmsContent.DTO get(String oid) {
        CmsContent.DTO content = super.get(oid);

        if (content == null) {
            return null;
        }

        return applyRevision(content, findDraftRevision(content));
    }

    @Override
    @Transactional(readOnly = true)
    public CmsContentRepository.ListPage posts(
            String title, String board, String view, String kind, int offset, int size) {
        return repository.posts(title, board, view, kind, offset, size);
    }

    /**
     * 콘텐츠를 조회한다.
     *
     * <p>작업중 리비전의 본문·SEO 를 채워서 돌려준다.</p>
     *
     * @param oid 조회할 콘텐츠 OID
     * @return 콘텐츠. 없으면 null
     */
    @Override
    @Transactional(readOnly = true)
    public CmsContent.DTO getContent(String oid) {
        CmsContent.DTO content = findOwnedContent(oid);

        if (content == null) {
            return null;
        }

        return applyRevision(content, findDraftRevision(content));
    }

    /**
     * 서비스중 리비전의 본문이 담긴 콘텐츠를 조회한다.
     *
     * <p>공개 렌더링 경로다. 공개할 수 없는 콘텐츠는 메타데이터도 반환하지 않는다.</p>
     *
     * @param oid 조회할 콘텐츠 OID
     * @return 콘텐츠. 없으면 null
     */
    @Override
    @Transactional(readOnly = true)
    public CmsContent.DTO getLiveContent(String oid) {
        CmsContent.DTO content = findOwnedContent(oid);

        if (content == null
                || content.getLiveRevOid() == null
                || !CmConst.ItemStatus.ENABLED.equals(content.getItemStatus())
                || CmsConst.ContentStatus.ARCHIVED.equals(content.getCntStatus())) {
            return null;
        }
        CmsContentPubEvent.DTO publication =
                cmsContentPubEventRepository.latestPublication(oid, content.getLiveRevOid());
        if (publication != null && CmsConst.PubStatus.UNPUBLISHED.equals(publication.getPubStatus())) {
            return null;
        }
        CmsContentRevision.DTO revision = revisionRepository.get(content.getLiveRevOid());
        if (revision == null
                || !oid.equals(revision.getCntOid())
                || !CmConst.ItemStatus.ENABLED.equals(revision.getItemStatus())) {
            return null;
        }
        // 공개 응답만 편집 상태와 작업본 식별자를 제외한다. 버전 복원에는 작업본 충돌 검사가 필요하다.
        CmsContent.DTO published = content.toBuilder()
                .publishedTime(publication == null ? null : publication.getPublishedTime())
                .draftRevOid(null)
                .cntStatus(CmsConst.ContentStatus.PUBLISHED)
                .build();
        return applyRevision(published, revision, true);
    }

    /**
     * 콘텐츠를 조회한다.
     *
     * @param oid 조회할 콘텐츠 OID
     * @return 콘텐츠. 없으면 null
     */
    private CmsContent.DTO findOwnedContent(String oid) {
        CmsContent.DTO content = repository.get(oid);

        if (content == null) {
            return null;
        }

        CmsContentGuard.assertOwned(content);

        return content;
    }

    /**
     * 작업중 리비전을 찾는다.
     *
     * @param content 대상 콘텐츠
     * @return 작업중 리비전. 아직 저장된 리비전이 없으면 null
     */
    private CmsContentRevision.DTO findDraftRevision(CmsContent.DTO content) {
        if (content.getDraftRevOid() == null) {
            return null;
        }

        return revisionRepository.get(content.getDraftRevOid());
    }

    /**
     * 서비스중 리비전 포인터와 게시 상태를 원자적으로 전환한다.
     *
     * <p>호출자의 트랜잭션에 참여한다. 발행 이벤트 상태 갱신과 같은 트랜잭션 경계에서 호출하면
     * 발행 성공과 서비스중 리비전 전환이 함께 커밋되거나 함께 롤백된다.</p>
     *
     * @param oid 대상 콘텐츠 OID
     * @param liveRevOid 서비스중으로 전환할 리비전 OID
     * @return 갱신된 콘텐츠
     */
    @Override
    @Transactional
    public CmsContent.DTO publishRevision(String oid, String liveRevOid) {
        CmsContent.DTO before = repository.getForUpdate(oid);
        CmsContentGuard.assertOwned(before);

        CmsContentPubEvent.DTO active = cmsContentPubEventRepository.active(oid);
        if (reviewFlow != null) reviewFlow.publishing(before, active, liveRevOid);
        CmsPublicationPolicy.checkPublication(before, active, liveRevOid, System.currentTimeMillis());

        CmsContentRevision.DTO revision = revisionRepository.get(liveRevOid);
        CmsContentGuard.assertRevisionBelongsTo(revision, oid);

        // PUBLISHED 대상 전이는 실행 대상이므로 SCENE 리비전은 실행용 완전 검증을 통과해야 한다.
        assertSceneRevisionRunnable(before, revision);

        // 검토와 예약 사이에 회수된 첨부를 공개하지 않는다. 회사는 현재 업무 스키마로 고정한다.
        if (mediaRefs != null) {
            for (com.nowone.cms.cmm.dto.CmsContentMediaRef.DTO ref : mediaRefs.listByRevision(oid, liveRevOid)) {
                if (!ref.getFieldKey().startsWith("editor_public_")) continue;
                com.nowone.cm.service.AttachmentMedia media = attachmentMedia.getIfAvailable();
                if (media == null) throw new CmException(CmErrorCode.ACCESS_DENIED);
                media.verifyPublication(ref.getMediaOid(), revision.getInsertUser());
            }
        }
        CmsContent.DTO published = repository.publishLiveRevision(oid, liveRevOid);

        eventPublisher.publish(new CmsContent.Event(CmsContent.Event.EDIT, published, before));

        return published;
    }

    /**
     * 관리자 즉시 발행.
     *
     * <p>{@code DRAFT → REVIEW → PUBLISHED} 2단 전이를 수행한다.
     * {@code DRAFT → PUBLISHED} 는 허용 전이가 아니므로 나눠 수행한다.
     * 상태 전이 규칙과 발행 전환 전용 operation, 리뷰 이력은 그대로 사용하고
     * 자기리뷰 금지 규칙만 우회한다. 누가 즉시 공개했는지는 리뷰 이력에 남는다.</p>
     *
     * <p>이미 {@code REVIEW} 인 콘텐츠는 제출 단계가 끝난 상태이므로 승인 단계만 수행한다.</p>
     *
     * <p>이 경로는 **게시판 글({@code cnt_type=POST}) 전용**이다. 공식 콘텐츠는 다른 사람이
     * 승인해야 하므로 {@code DATA_VALIDATE_ERROR} 로 거부한다. 게시판의 글은 쓴 사람이 바로
     * 보일 수 있어야 하기 때문이다.</p>
     *
     * @param oid 발행할 콘텐츠 OID
     * @param operatorOid 작업자 OID
     * @return 발행된 콘텐츠
     */
    @Override
    @Transactional
    public CmsContent.DTO publishImmediately(String oid, String operatorOid, String expectedRevOid) {
        CmsContent.DTO content = repository.getForUpdate(oid);
        CmsContentGuard.assertOwned(content);
        CmsContentGuard.assertDraftUnchanged(expectedRevOid, content.getDraftRevOid());
        return publishImmediately(oid, operatorOid);
    }

    @Override
    @Transactional
    public CmsContent.DTO publishImmediately(String oid, String operatorOid) {
        CmsContent.DTO before = repository.getForUpdate(oid);

        CmsContentGuard.assertOwned(before);

        // 즉시 발행(자기리뷰 금지 우회)은 게시판 글(POST) 에만 적용된다.
        // 화면이 아니라 도메인 규칙이므로 API 를 직접 호출해도 같은 제약이 적용된다.
        CmsContentGuard.assertPostContent(before);

        if (cmsContentPubEventRepository.active(oid) != null) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"activeSchedule"});
        }

        // 이미 공개된 콘텐츠는 발행 단계가 필요 없다.
        if (CmsConst.ContentStatus.PUBLISHED.equals(before.getCntStatus())) {
            return before;
        }

        String draftRevOid = before.getDraftRevOid();

        if (StringCheck.isEmpty(draftRevOid, true)) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"draftRevOid"});
        }

        CmsContentGuard.assertRevisionBelongsTo(revisionRepository.get(draftRevOid), oid);

        // DRAFT → REVIEW. 이미 REVIEW 면 제출 단계는 끝난 상태다.
        if (CmsConst.ContentStatus.DRAFT.equals(before.getCntStatus())) {
            review(oid, operatorOid, null, CmsConst.ReviewType.SUBMIT, true, null);
        }

        // REVIEW → PUBLISHED. 발행 전환 전용 operation 이 서비스중 포인터를 옮긴다.
        return review(oid, operatorOid, IMMEDIATE_PUBLISH_FEEDBACK, CmsConst.ReviewType.APPROVE, true, null);
    }

    /** 기존 단건 삭제도 같은 잠금과 게시 중단을 거친다. */
    @Override
    @Transactional
    public CmsContent.DTO remove(CmsContent.DTO dto) {
        CmsContent.DTO before = repository.getForUpdate(dto.getOid());
        if (before == null) return null;
        return deleteLocked(before, dto.getUpdateUser());
    }

    private CmsContent.DTO checked(String oid, String draftRevOid, Long updateTime) {
        CmsContent.DTO before = repository.getForUpdate(oid);
        CmsContentGuard.assertOwned(before);
        CmsContentGuard.assertDraftUnchanged(draftRevOid, before.getDraftRevOid());
        if (updateTime == null || !updateTime.equals(before.getUpdateTime()))
            throw new CmException("draftRevisionConflict", CmErrorCode.DATA_VALIDATE_ERROR);
        return before;
    }

    @Override
    @Transactional
    public CmsContent.DTO trash(String oid, String draftRevOid, Long updateTime, String operatorOid) {
        return deleteLocked(checked(oid, draftRevOid, updateTime), operatorOid);
    }

    private CmsContent.DTO deleteLocked(CmsContent.DTO before, String operatorOid) {
        if (!CmConst.ItemStatus.ENABLED.equals(before.getItemStatus()))
            throw new CmException(CmErrorCode.INVALID_STATUS);
        String oid = before.getOid();
        if (reviewFlow != null) reviewFlow.checkSchedule(before);
        cancelReservation(oid);
        if (before.getLiveRevOid() != null) {
            CmsContentPubEvent.DTO event = cmsContentPubEventRepository.latestPublication(oid, before.getLiveRevOid());
            if (event != null && CmsConst.PubStatus.PUBLISHED.equals(event.getPubStatus()))
                changeEventStatus(event, CmsConst.PubStatus.UNPUBLISHED);
            repository.withdraw(oid);
        }
        CmsContent.DTO removed = repository.remove(
                CmsContent.DTO.builder().oid(oid).updateUser(operatorOid).build());
        eventPublisher.publish(new CmsContent.Event(CmsContent.Event.REMOVE, removed, before));
        return removed;
    }

    private void cancelReservation(String oid) {
        CmsContentPubEvent.DTO active = cmsContentPubEventRepository.active(oid);
        if (active != null) changeEventStatus(active, CmsConst.PubStatus.CANCELED);
    }

    /** 콘텐츠 잠금 후 예약·발행 이력을 변경한다. 허용되지 않은 전이는 저장 전에 거부한다. */
    private void changeEventStatus(CmsContentPubEvent.DTO event, String target) {
        CmsPubEventGuard.assertTransition(event.getPubStatus(), target);
        CmsContentPubEvent.DTO after = cmsContentPubEventRepository.edit(
                event.toBuilder().pubStatus(target).build());
        eventPublisher.publish(new CmsContentPubEvent.Event(CmsContentPubEvent.Event.EDIT, after, event));
    }

    @Override
    @Transactional
    public CmsContent.DTO recover(String oid, String draftRevOid, Long updateTime, String operatorOid) {
        CmsContent.DTO before = checked(oid, draftRevOid, updateTime);
        if (!CmConst.ItemStatus.DELETED.equals(before.getItemStatus())
                && !CmConst.ItemStatus.TRASHED.equals(before.getItemStatus()))
            throw new CmException(CmErrorCode.INVALID_STATUS);
        CmsContentRevision.DTO revision = usableRevision(oid, draftRevOid);
        if (repository.recoveryRouteConflict(oid))
            throw new CmException("recoveryRouteConflict", CmErrorCode.ALREADY_REGISTERED_VALUE);
        if (reviewFlow != null) reviewFlow.checkSchedule(before);
        cancelReservation(oid);
        CmsContent.DTO recovered = repository.recoverDraft(oid, operatorOid);
        // 첨부 접근 검사는 활성 콘텐츠를 요구한다. 확인 실패 시 초안 전환까지 롤백한다.
        checkedMedia(revision, operatorOid);
        eventPublisher.publish(new CmsContent.Event(CmsContent.Event.EDIT, recovered, before));
        return applyRevision(recovered, revision, true);
    }

    /**
     * 다음 리비전 버전 번호를 계산한다.
     *
     * <p>최초 저장은 1 이다. 수정 시에는 콘텐츠 행을 잠근 상태에서 최대 버전 번호에 1 을 더한다.</p>
     *
     * @param contentOid 콘텐츠 OID. 최초 저장이면 null
     * @return 할당할 버전 번호
     */
    private int nextVersionNo(String contentOid) {
        if (contentOid == null) {
            return 1;
        }

        Integer maxVersionNo = revisionRepository.findMaxVersionNo(contentOid);

        return (maxVersionNo == null ? 0 : maxVersionNo) + 1;
    }

    /**
     * 저장할 리비전을 만든다.
     *
     * <p>OID·버전 번호·회사·감사 사용자·행 상태는 서버가 결정한다. 제목과 요약은 콘텐츠 메타 값을
     * 스냅샷으로 기록한다. 본문 포맷은 없으면 DBML 기본값을 사용한다.</p>
     *
     * @param command 저장 명령
     * @param contentOid 콘텐츠 OID
     * @param compOid 회사 OID
     * @param userOid 사용자 OID
     * @param versionNo 할당된 버전 번호
     * @return 저장할 리비전
     */
    private CmsContentRevision.DTO buildRevision(
            CmsContent.DTO command, String contentOid, String compOid, String userOid, int versionNo) {
        String bodyFormat = command.getBodyFormat();
        if (StringCheck.isEmpty(bodyFormat, true)) {
            // SCENE 본문은 Scene JSON 이므로 기본 포맷을 JSON 으로 한다.
            bodyFormat = CmsConst.ContentType.SCENE.equals(command.getCntType())
                    ? CmsConst.BodyFormat.JSON
                    : CmsContentGuard.DEFAULT_BODY_FORMAT;
        }

        return CmsContentRevision.DTO
                .builder()
                .oid(newOid())
                .compOid(compOid)
                .cntOid(contentOid)
                .versionNo(versionNo)
                .cntTitle(command.getCntTitle())
                .cntSummary(command.getCntSummary())
                .bodyFormat(bodyFormat)
                .cntBody(command.getCntBody())
                .metaJson(command.getMetaJson())
                .seoTitle(command.getSeoTitle())
                .seoDescription(command.getSeoDescription())
                .canonicalUrl(command.getCanonicalUrl())
                .robots(command.getRobots())
                .ogImageMediaOid(command.getOgImageMediaOid())
                .changeNote(command.getChangeNote())
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .insertUser(userOid)
                .updateUser(userOid)
                .build();
    }

    /**
     * 리비전 내용을 콘텐츠 DTO 에 옮긴다.
     *
     * <p>{@code CmsContent.DTO} 의 {@code now_cms_cnt_rev} 대응 9개 필드는 영속성 계층이 채우지
     * 않는다. 이 메서드가 그 유일한 채움 지점이다. 목록 조회에서는 호출하지 않는다.</p>
     *
     * @param content 대상 콘텐츠
     * @param revision 내용을 옮길 리비전
     * @return 본문·SEO 필드가 채워진 콘텐츠
     */
    private CmsContent.DTO applyRevision(CmsContent.DTO content, CmsContentRevision.DTO revision) {
        return applyRevision(content, revision, false);
    }

    private CmsContent.DTO applyRevision(CmsContent.DTO content, CmsContentRevision.DTO revision, boolean live) {
        if (content == null || revision == null) {
            return content;
        }

        // 콘텐츠 행의 제목과 요약은 미발행 초안일 수 있다. 공개 조회는 발행 시점의 null도 유지한다.
        var result = content.toBuilder();
        if (live) {
            result.cntTitle(revision.getCntTitle()).cntSummary(revision.getCntSummary());
        }
        return result.bodyFormat(revision.getBodyFormat())
                .cntBody(revision.getCntBody())
                .metaJson(revision.getMetaJson())
                .seoTitle(revision.getSeoTitle())
                .seoDescription(revision.getSeoDescription())
                .canonicalUrl(revision.getCanonicalUrl())
                .robots(revision.getRobots())
                .ogImageMediaOid(revision.getOgImageMediaOid())
                .changeNote(revision.getChangeNote())
                .build();
    }

    /**
     * 콘텐츠를 리뷰에 제출한다.
     *
     * @param oid 대상 콘텐츠 OID
     * @param reviewerOid 리뷰 처리자 OID
     * @return 갱신된 콘텐츠
     */
    @Override
    @Transactional
    public CmsContent.DTO submitReview(String oid, String reviewerOid) {
        return review(oid, reviewerOid, null, CmsConst.ReviewType.SUBMIT);
    }

    @Override
    @Transactional(readOnly = true)
    public com.nowone.cms.service.CmsReviewFlow.Access reviewAccess(CmsContent.DTO content) {
        return reviewFlow == null
                ? new com.nowone.cms.service.CmsReviewFlow.Access(true, null)
                : reviewFlow.reviewAccess(content);
    }

    /**
     * 리뷰를 승인한다.
     *
     * @param oid 대상 콘텐츠 OID
     * @param reviewerOid 리뷰 처리자 OID
     * @param feedback 승인 메모
     * @return 갱신된 콘텐츠
     */
    @Override
    @Transactional
    public CmsContent.DTO approveReview(String oid, String reviewerOid, String feedback) {
        return review(oid, reviewerOid, feedback, CmsConst.ReviewType.APPROVE);
    }

    @Override
    @Transactional
    public CmsContent.DTO approveReview(
            String oid, String reviewerOid, String feedback, CmsContent.ReviewTarget target) {
        return review(oid, reviewerOid, feedback, CmsConst.ReviewType.APPROVE, false, target);
    }

    /**
     * 리뷰를 반려한다.
     *
     * @param oid 대상 콘텐츠 OID
     * @param reviewerOid 리뷰 처리자 OID
     * @param feedback 반려 사유
     * @return 갱신된 콘텐츠
     */
    @Override
    @Transactional
    public CmsContent.DTO rejectReview(String oid, String reviewerOid, String feedback) {
        return review(oid, reviewerOid, feedback, CmsConst.ReviewType.REJECT);
    }

    @Override
    @Transactional
    public CmsContent.DTO rejectReview(
            String oid, String reviewerOid, String feedback, CmsContent.ReviewTarget target) {
        return review(oid, reviewerOid, feedback, CmsConst.ReviewType.REJECT, false, target);
    }

    /**
     * 콘텐츠의 리뷰 이력을 입력 시각 오름차순으로 조회한다.
     *
     * @param cntOid 조회할 콘텐츠 OID
     * @return 입력 시각 오름차순 리뷰 이력 목록
     */
    @Override
    @Transactional(readOnly = true)
    public List<CmsContentReview.DTO> listReviews(String cntOid) {
        CmsContentGuard.assertOwned(repository.get(cntOid));

        return reviewService.listByContent(cntOid);
    }

    /**
     * 리뷰 액션의 공통 처리.
     *
     * <p>처리 순서는 다음과 같다.</p>
     * <ol>
     *   <li>콘텐츠 행을 비관적 잠금으로 읽는다.</li>
     *   <li>소유권, 액션의 필요 이전 상태, 자기 승인 여부, 필수 피드백을 검사한다.</li>
     *   <li>상태를 전환한다.</li>
     *   <li>리뷰 이력 1건을 기록한다.</li>
     * </ol>
     *
     * <p>상태 전환과 이력 insert 는 하나의 서비스 트랜잭션에 있으므로 이력 insert 가 실패하면 상태
     * 전환도 함께 롤백된다. 잠금을 먼저 잡고 상태를 재검사하기 때문에 동시에 여러 리뷰 요청이 들어와도
     * 하나만 성공한다.</p>
     *
     * @param oid 대상 콘텐츠 OID
     * @param reviewerOid 리뷰 처리자 OID
     * @param feedback 리뷰 피드백
     * @param reviewType 리뷰 액션 타입
     * @return 갱신된 콘텐츠
     */
    private CmsContent.DTO review(String oid, String reviewerOid, String feedback, String reviewType) {
        return review(oid, reviewerOid, feedback, reviewType, false, null);
    }

    /**
     * 리뷰 액션을 수행한다.
     *
     * @param oid 대상 콘텐츠 OID
     * @param reviewerOid 리뷰 처리자 OID
     * @param feedback 리뷰 피드백
     * @param reviewType 리뷰 액션 타입
     * @param allowSelfReview 자기리뷰 금지 규칙을 우회할지 여부. 관리자 즉시 발행 경로에서만 참이다
     * @return 갱신된 콘텐츠
     */
    private CmsContent.DTO review(
            String oid,
            String reviewerOid,
            String feedback,
            String reviewType,
            boolean allowSelfReview,
            CmsContent.ReviewTarget target) {
        CmsContent.DTO before = repository.getForUpdate(oid);

        CmsContentGuard.assertOwned(before);
        CmsContentGuard.assertReviewActionAllowed(reviewType, before.getCntStatus());

        if (!allowSelfReview) {
            CmsContentGuard.assertNotSelfReview(reviewType, before, reviewerOid);
        }

        CmsContentGuard.assertFeedbackRequired(reviewType, feedback);

        /*
         * SCENE 콘텐츠가 REVIEW(SUBMIT) 또는 PUBLISHED(APPROVE) 로 가는 전이는 실행 대상
         * 저장이므로 작업중 리비전 본문에 실행용 완전 검증을 적용한다(§22.2). REJECT 는
         * DRAFT 로 되돌리므로 작성용 수준을 유지한다.
         */
        if (CmsConst.ContentType.SCENE.equals(before.getCntType())
                && (CmsConst.ReviewType.SUBMIT.equals(reviewType) || CmsConst.ReviewType.APPROVE.equals(reviewType))) {
            assertSceneDraftRevisionRunnable(before);
        }

        CmsContentPubEvent.DTO schedule = cmsContentPubEventRepository.active(oid);
        if (reviewFlow != null && !allowSelfReview) {
            CmsContent.DTO routed = reviewFlow.route(before, reviewerOid, feedback, reviewType, target);
            if (routed != null) return routed;
        }
        if (target != null) throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"reviewTarget"});
        CmsPublicationPolicy.ReviewDecision decision =
                CmsPublicationPolicy.review(reviewType, before.getDraftRevOid(), schedule);
        CmsContent.DTO after = switch (decision) {
            case CmsPublicationPolicy.UpdateSchedule(String scheduleStatus, String contentStatus) -> {
                changeEventStatus(schedule, scheduleStatus);
                yield saveReviewStatus(before, reviewerOid, contentStatus);
            }
            case CmsPublicationPolicy.Publish(String revision) -> publishReviewed(oid, revision, reviewerOid);
            case CmsPublicationPolicy.ChangeStatus(String status) -> saveReviewStatus(before, reviewerOid, status);
        };

        CmsContentReview.DTO savedReview =
                reviewRepository.add(buildReview(before, reviewerOid, feedback, reviewType, after.getCntStatus()));

        if (reviewFlow != null && !allowSelfReview) reviewFlow.recorded(before, savedReview);
        eventPublisher.publish(new CmsContentReview.Event(CmsContentReview.Event.ADD, savedReview));

        return after;
    }

    private CmsContent.DTO saveReviewStatus(CmsContent.DTO before, String reviewerOid, String status) {
        CmsContent.DTO after = repository.edit(
                before.toBuilder().cntStatus(status).updateUser(reviewerOid).build());
        eventPublisher.publish(new CmsContent.Event(CmsContent.Event.EDIT, after, before));
        return after;
    }

    private CmsContent.DTO publishReviewed(String oid, String liveRevOid, String reviewerOid) {
        CmsContent.DTO after = publishRevision(oid, liveRevOid);
        // 즉시 발행도 별도 이력을 남겨 같은 리비전을 중단·재게시한 경우를 구분한다.
        String eventOid = newOid();
        CmsContentPubEvent.DTO published = cmsContentPubEventRepository.add(CmsContentPubEvent.DTO
                .builder()
                .oid(eventOid)
                .cntOid(oid)
                .revOid(liveRevOid)
                .pubStatus(CmsConst.PubStatus.PUBLISHED)
                .publishedTime(System.currentTimeMillis())
                .publishedUser(reviewerOid)
                .schedKey("immediate:" + eventOid)
                .retryCount(0)
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build());
        eventPublisher.publish(new CmsContentPubEvent.Event(CmsContentPubEvent.Event.ADD, published, published));
        return after;
    }

    /**
     * SCENE 콘텐츠의 본문 포맷을 검증한다.
     *
     * <p>SCENE 리비전의 본문은 Scene JSON 이다. 명시된 포맷이 JSON 이 아니면 거부한다. 생략하면
     * {@link #buildRevision} 이 JSON 기본값을 채운다.</p>
     *
     * @param command 저장 명령
     */
    private void assertSceneBodyFormat(CmsContent.DTO command) {
        if (!CmsConst.ContentType.SCENE.equals(command.getCntType())) {
            return;
        }

        if (command.getBodyFormat() != null && !CmsConst.BodyFormat.JSON.equals(command.getBodyFormat())) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"bodyFormat"});
        }
    }

    /**
     * SCENE 콘텐츠의 작업중 리비전을 실행용 검증으로 통과시킨다.
     *
     * <p>REVIEW/PUBLISHED 대상 전이에서 호출한다. 작업중 리비전이 콘텐츠 소속인지도 함께
     * 검사한다.</p>
     *
     * @param content 대상 콘텐츠
     */
    private void assertSceneDraftRevisionRunnable(CmsContent.DTO content) {
        String draftRevOid = content.getDraftRevOid();

        if (StringCheck.isEmpty(draftRevOid, true)) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"draftRevOid"});
        }

        assertSceneRevisionRunnable(content, revisionRepository.get(draftRevOid));
    }

    /**
     * SCENE 리비전 본문을 실행용 완전 검증으로 통과시킨다.
     *
     * <p>실행 불가 정의(필수 속성 누락, 참조 계약 위반, 허용되지 않은 조합)는 저장 단계에서
     * 거부한다(§22.2). SCENE 이 아닌 콘텐츠는 검증하지 않는다.</p>
     *
     * @param content 대상 콘텐츠
     * @param revision 검증할 리비전
     */
    private void assertSceneRevisionRunnable(CmsContent.DTO content, CmsContentRevision.DTO revision) {
        if (!CmsConst.ContentType.SCENE.equals(content.getCntType())) {
            return;
        }

        CmsContentGuard.assertRevisionBelongsTo(revision, content.getOid());

        CmsSceneValidator.validateRuntime(revision.getCntBody());
    }

    /**
     * 리뷰 이력 행을 만든다.
     *
     * <p>이전 상태, 결과 상태, 리뷰 처리자는 서버가 계산한다. 클라이언트 입력값을 쓰지 않는다.</p>
     *
     * @param before 리뷰 전 콘텐츠
     * @param reviewerOid 리뷰 처리자 OID
     * @param feedback 리뷰 피드백
     * @param reviewType 리뷰 액션 타입
     * @param toStatus 검토 결과로 저장한 상태
     * @return 저장할 리뷰 이력
     */
    private CmsContentReview.DTO buildReview(
            CmsContent.DTO before, String reviewerOid, String feedback, String reviewType, String toStatus) {
        return CmsContentReview.DTO
                .builder()
                .oid(newOid())
                .compOid(before.getCompOid())
                .cntOid(before.getOid())
                .reviewType(reviewType)
                .reviewerOid(reviewerOid)
                .feedback(feedback)
                .fromStatus(before.getCntStatus())
                .toStatus(toStatus)
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .insertUser(reviewerOid)
                .updateUser(reviewerOid)
                .loginOid(reviewerOid)
                .build();
    }

    /** 첨부를 읽을 때도 현재 회사의 콘텐츠 상태와 작성자를 다시 확인한다. */
    @Override
    @Transactional(readOnly = true)
    public boolean mayReadAttachment(String businessType, String businessOid, String actorOid) {
        if (!"CMS".equals(businessType)
                || StringCheck.isEmpty(businessOid, true)
                || StringCheck.isEmpty(actorOid, true)) {
            return false;
        }
        CmsContent.DTO current = repository.get(businessOid);
        return current != null
                && CmConst.ItemStatus.ENABLED.equals(current.getItemStatus())
                && actorOid.equals(current.getOwnerUserOid());
    }

    @Override
    @Transactional
    public CmsContent.DTO restore(String oid, String revisionOid, String draftRevOid, String operatorOid) {
        CmsContent.DTO current = repository.getForUpdate(oid);
        CmsContentGuard.assertOwned(current);
        CmsContentGuard.assertEditable(current);
        CmsContentGuard.assertDraftUnchanged(draftRevOid, current.getDraftRevOid());
        CmsContentRevision.DTO revision = usableRevision(oid, revisionOid);
        List<CmsContentMediaRef.DTO> references = checkedMedia(revision, operatorOid);
        if (reviewFlow != null) reviewFlow.checkSchedule(current);
        cancelReservation(oid);
        CmsContent.DTO restored = applyRevision(current, revision, true).toBuilder()
                .ownerUserOid(operatorOid)
                .changeNote("RESTORE " + revision.getOid())
                .build();
        CmsContent.DTO saved = save(restored, false);
        for (CmsContentMediaRef.DTO ref : references) {
            if (ref.getFieldKey().startsWith("editor_"))
                mediaRefs.bindFile(oid, saved.getDraftRevOid(), ref.getFieldKey(), ref.getMediaOid());
            else
                mediaRefs.connect(
                        oid, saved.getDraftRevOid(), ref.getFieldKey(), ref.getMediaOid(), ref.getSortOrder());
        }
        return saved;
    }

    private CmsContentRevision.DTO usableRevision(String oid, String revisionOid) {
        CmsContentRevision.DTO revision = revisionRepository.get(revisionOid);
        CmsContentGuard.assertRevisionBelongsTo(revision, oid);
        if (!CmConst.ItemStatus.ENABLED.equals(revision.getItemStatus()))
            throw new CmException(CmErrorCode.INVALID_STATUS);
        return revision;
    }

    /** 해제된 원본 참조를 다시 활성화하거나 다른 버전의 파일로 대체하지 않는다. */
    private List<CmsContentMediaRef.DTO> checkedMedia(CmsContentRevision.DTO revision, String operatorOid) {
        List<CmsContentMediaRef.DTO> refs =
                mediaRefs == null ? List.of() : mediaRefs.listByRevision(revision.getCntOid(), revision.getOid());
        Set<String> covers = new HashSet<>();
        Set<String> body = new HashSet<>();
        for (CmsContentMediaRef.DTO ref : refs) {
            switch (ref.getFieldKey()) {
                case "editor_public_cover", "editor_private_cover", CmsConst.MediaRef.OG_IMAGE_FIELD_KEY ->
                    covers.add(ref.getMediaOid());
                case "editor_public_body", "editor_private_body" -> body.add(ref.getMediaOid());
                default -> {}
            }
        }
        String image = revision.getOgImageMediaOid();
        Set<String> expectedCover = image == null || image.isBlank() ? Set.of() : Set.of(image);
        if (!covers.equals(expectedCover)
                || ("HTML".equals(revision.getBodyFormat())
                        && revision.getCntBody() != null
                        && !body.containsAll(Jsoup.parseBodyFragment(revision.getCntBody())
                                .select("img[data-media-oid]")
                                .eachAttr("data-media-oid"))))
            throw new CmException("recoveryMediaUnavailable", CmErrorCode.DATA_VALIDATE_ERROR);
        if (mediaRefs == null) return List.of();
        List<CmsContentMediaRef.DTO> disabled = mediaRefs.list(SearchParam.builder()
                .addColumn("cntOid", revision.getCntOid())
                .addColumn("revOid", revision.getOid())
                .addColumn("itemStatus", CmConst.ItemStatus.DISABLED)
                .build());
        if (disabled.stream().anyMatch(ref -> ref.getFieldKey().startsWith("editor_")))
            throw new CmException("recoveryMediaUnavailable", CmErrorCode.DATA_VALIDATE_ERROR);
        for (CmsContentMediaRef.DTO ref : refs) {
            if (!ref.getFieldKey().startsWith("editor_")) continue;
            AttachmentMedia files = attachmentMedia.getIfAvailable();
            if (files == null) throw new CmException("recoveryMediaUnavailable", CmErrorCode.DATA_VALIDATE_ERROR);
            try {
                AttachmentMedia.File file = files.editor(ref.getMediaOid(), operatorOid);
                if (file.temporary() || (!ref.getFieldKey().endsWith("_file") && !file.image()))
                    throw new CmException(CmErrorCode.INVALID_STATUS);
            } catch (RuntimeException unavailable) {
                CmException error = new CmException("recoveryMediaUnavailable", CmErrorCode.DATA_VALIDATE_ERROR);
                error.initCause(unavailable);
                throw error;
            }
        }
        return refs;
    }
}
