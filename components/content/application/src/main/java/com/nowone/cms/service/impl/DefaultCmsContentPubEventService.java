/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:30:48
 */

package com.nowone.cms.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.constant.CmsConst.PubStatus;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentPubEvent;
import com.nowone.cms.persistence.CmsContentPubEventRepository;
import com.nowone.cms.persistence.CmsContentRepository;
import com.nowone.cms.persistence.CmsContentRevisionRepository;
import com.nowone.cms.service.CmsContentPubEventService;
import com.nowone.cms.service.CmsContentService;
import com.nowone.cms.service.util.CmsPubEventGuard;
import java.time.Duration;
import java.util.Arrays;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultCmsContentPubEventService")
public class DefaultCmsContentPubEventService
        extends AbstractCmService<CmsContentPubEvent.DTO, String, CmsContentPubEventRepository>
        implements CmsContentPubEventService {

    private static final Logger log = LoggerFactory.getLogger(DefaultCmsContentPubEventService.class);

    private static final long CLAIM_TIMEOUT = Duration.ofMinutes(15).toMillis();

    @Value("${now.cms.pub-event.worker.enabled:false}")
    private boolean enabled;

    @Value("${now.cms.pub-event.worker.comp-oids:}")
    private String companies;

    protected final EventPublisher eventPublisher;
    private final CmsContentRepository cmsContentRepository;
    private final CmsContentRevisionRepository cmsContentRevisionRepository;
    private final CmsContentService cmsContentService;
    private final ObjectProvider<CmsContentPubEventService> objectProvider;

    public DefaultCmsContentPubEventService(
            IdGenerator idGenerator,
            CmsContentPubEventRepository cmsContentPubEventRepository,
            EventPublisher eventPublisher,
            CmsContentRepository cmsContentRepository,
            CmsContentRevisionRepository cmsContentRevisionRepository,
            CmsContentService cmsContentService) {
        this(
                idGenerator,
                cmsContentPubEventRepository,
                eventPublisher,
                cmsContentRepository,
                cmsContentRevisionRepository,
                cmsContentService,
                null);
    }

    /** 자기 참조는 지연 조회하여 각 건의 호출이 반드시 트랜잭션 프록시를 통과하게 한다. */
    @Autowired
    public DefaultCmsContentPubEventService(
            IdGenerator idGenerator,
            CmsContentPubEventRepository cmsContentPubEventRepository,
            EventPublisher eventPublisher,
            CmsContentRepository cmsContentRepository,
            CmsContentRevisionRepository cmsContentRevisionRepository,
            CmsContentService cmsContentService,
            ObjectProvider<CmsContentPubEventService> objectProvider) {
        super(idGenerator, cmsContentPubEventRepository);

        this.eventPublisher = eventPublisher;
        this.cmsContentRepository = cmsContentRepository;
        this.cmsContentRevisionRepository = cmsContentRevisionRepository;
        this.cmsContentService = cmsContentService;
        this.objectProvider = objectProvider;
    }

    /**
     * 현재 스키마의 콘텐츠·스케줄 키 조합이 이미 등록되었는지 확인한다.
     *
     * @param cntOid 콘텐츠
     * @param schedKey 스케줄 키
     * @return 앞서 같은 시각에 등록한 이벤트. 없으면 null
     */
    private CmsContentPubEvent.DTO previousSchedule(String cntOid, String schedKey) {
        SearchParam searchParam = SearchParam.builder()
                .addColumn("cntOid", cntOid)
                .addColumn("schedKey", schedKey)
                .build();
        return getFirst(searchParam);
    }

    /** 외부 트랜잭션도 중단하여 각 후보의 선점·발행·실패를 독립적으로 커밋한다. */
    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void processDue(int limit) {
        if (limit <= 0) {
            return;
        }
        CmsContentPubEventService self = objectProvider.getObject();
        for (String oid : repository.expiredClaims(System.currentTimeMillis() - CLAIM_TIMEOUT, limit)) {
            try {
                self.recoverClaim(oid);
            } catch (RuntimeException exception) {
                log.warn("CMS 장기 선점 확인 실패: oid={}", oid, exception);
            }
        }
        for (CmsContentPubEvent.DTO candidate : repository.findDue(System.currentTimeMillis(), limit)) {
            boolean claimed = false;
            try {
                claimed = self.claimDue(candidate.getOid());
                if (claimed) {
                    self.publishClaimed(candidate.getOid());
                }
            } catch (RuntimeException exception) {
                log.warn("CMS 발행 실패:  oid={}", candidate.getOid(), exception);
                if (claimed) {
                    try {
                        self.failDue(
                                candidate.getOid(),
                                CmsConst.PubEventError.PUBLISH_FAILED,
                                exception.getMessage() == null
                                        ? exception.getClass().getSimpleName()
                                        : exception.getMessage());
                    } catch (RuntimeException failure) {
                        log.error("CMS 발행 실패 기록 실패:  oid={}", candidate.getOid(), failure);
                    }
                }
            }
        }
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recoverClaim(String oid) {
        // 발행 중인 트랜잭션은 콘텐츠와 이벤트 잠금을 보유한다. 잠금을 얻은 시점에 다시 판정한다.
        CmsContentPubEvent.DTO event = lockOwned(oid);
        if (PubStatus.running(event.getPubStatus())
                && event.getUpdateTime() != null
                && event.getUpdateTime() <= System.currentTimeMillis() - CLAIM_TIMEOUT) {
            markFailed(event, "CLAIM_TIMEOUT", "예약 처리가 15분 동안 완료되지 않았습니다. 발행 상태를 확인하고 다시 시도하세요.");
        }
    }

    @Override
    public boolean schedulingEnabled() {
        if (!enabled || CmScopedHelper.ctx() == null) {
            return false;
        }
        String company = CmScopedHelper.ctx().getCompOid();
        return company != null
                && !company.isBlank()
                && Arrays.stream(companies.split(",")).map(String::trim).anyMatch(company::equals);
    }

    @Override
    @Transactional(readOnly = true)
    public CmsContentPubEvent.DTO activeSchedule(String cntOid) {
        CmsContentPubEvent.DTO event = repository.active(cntOid);
        // 관리 화면에서는 처리·실패를 공통 상태로 보여 주되 저장소의 승인 증거는 유지한다.
        if (event == null) {
            return null;
        }
        return switch (event.getPubStatus()) {
            case PubStatus.APPROVED_RUNNING ->
                event.toBuilder().pubStatus(PubStatus.RUNNING).build();
            case PubStatus.APPROVED_FAILED ->
                event.toBuilder().pubStatus(PubStatus.FAILED).build();
            default -> event;
        };
    }

    /** 이벤트를 최초 조회부터 잠가 최신 상태로 선점한다. 콘텐츠는 소유권 확인용으로 읽기만 한다. */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean claimDue(String oid) {
        CmsContentPubEvent.DTO event = repository.getForUpdate(oid);
        if (event == null) {
            return false;
        }
        CmsContent.DTO content = cmsContentRepository.get(event.getCntOid());
        CmsPubEventGuard.assertEvent(event, content);
        if (PubStatus.SCHEDULED.equals(event.getPubStatus())
                && !CmsConst.ContentType.POST.equals(content.getCntType())) {
            // 구버전의 미승인 예약이 다른 예약의 처리를 막지 않도록 대기열에서 제외한다.
            transition(event, PubStatus.WAITING);
            return false;
        }
        if (!ready(event, content) || !due(event)) {
            return false;
        }
        claim(event);
        return true;
    }

    /** 콘텐츠 발행과 이벤트 완료가 동일 트랜잭션에서 함께 커밋되거나 롤백된다. */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public CmsContentPubEvent.DTO publishClaimed(String oid) {
        CmsContentPubEvent.DTO event = lockOwned(oid);
        return complete(event, null);
    }

    private CmsContentPubEvent.DTO claim(CmsContentPubEvent.DTO event) {
        return transition(
                event,
                PubStatus.APPROVED.equals(event.getPubStatus()) ? PubStatus.APPROVED_RUNNING : PubStatus.RUNNING);
    }

    private boolean due(CmsContentPubEvent.DTO event) {
        return event.getScheduledTime() == null || event.getScheduledTime() <= System.currentTimeMillis();
    }

    private boolean ready(CmsContentPubEvent.DTO event, CmsContent.DTO content) {
        // 이전 버전에서 만들어진 공식 문서의 SCHEDULED는 승인 근거가 없으므로 공개하지 않는다.
        return CmsConst.ContentType.POST.equals(content.getCntType())
                ? PubStatus.SCHEDULED.equals(event.getPubStatus())
                : PubStatus.APPROVED.equals(event.getPubStatus());
    }

    private CmsContentPubEvent.DTO complete(CmsContentPubEvent.DTO event, String actor) {
        CmsPubEventGuard.assertTransition(event.getPubStatus(), PubStatus.PUBLISHED);
        CmsContent.DTO content = cmsContentRepository.getForUpdate(event.getCntOid());
        if (!due(event)
                || !(CmsConst.ContentStatus.REVIEW.equals(content.getCntStatus())
                        || (CmsConst.ContentStatus.DRAFT.equals(content.getCntStatus())
                                && event.getScheduledTime() != null))) {
            throw CmsPubEventGuard.error(CmsConst.PubEventError.CONTENT_STATUS_INVALID);
        }
        CmsPubEventGuard.assertRevision(event.getCntOid(), cmsContentRevisionRepository.get(event.getRevOid()));
        cmsContentService.publishRevision(event.getCntOid(), event.getRevOid());
        return edit(event.toBuilder()
                .pubStatus(PubStatus.PUBLISHED)
                .publishedTime(System.currentTimeMillis())
                .publishedUser(actor)
                .build());
    }

    /** 발행 실패를 새 트랜잭션에서 기록하며 재큐잉 횟수는 보존한다. */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public CmsContentPubEvent.DTO failDue(String oid, String errorCode, String errorMessage) {
        CmsContentPubEvent.DTO event = lockOwned(oid);
        return markFailed(event, errorCode, errorMessage);
    }

    private CmsContentPubEvent.DTO markFailed(CmsContentPubEvent.DTO event, String errorCode, String errorMessage) {
        String failure =
                PubStatus.APPROVED_RUNNING.equals(event.getPubStatus()) ? PubStatus.APPROVED_FAILED : PubStatus.FAILED;
        CmsPubEventGuard.assertTransition(event.getPubStatus(), failure);
        String message = errorMessage == null ? "" : errorMessage;
        return edit(event.toBuilder()
                .pubStatus(failure)
                .errorCode(errorCode)
                .errorMessage(message.substring(0, Math.min(message.length(), 500)))
                .failedTime(System.currentTimeMillis())
                .build());
    }

    @Override
    @Transactional
    public CmsContentPubEvent.DTO schedule(String cntOid, Long scheduledTime, String expectedRevOid) {
        if (scheduledTime == null || scheduledTime <= System.currentTimeMillis() || expectedRevOid == null) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR);
        }
        CmsContent.DTO content = cmsContentRepository.getForUpdate(cntOid);
        CmsPubEventGuard.assertContent(content);
        if (!expectedRevOid.equals(content.getDraftRevOid())
                || expectedRevOid.equals(content.getLiveRevOid())
                || !(CmsConst.ContentStatus.DRAFT.equals(content.getCntStatus())
                        || CmsConst.ContentStatus.REVIEW.equals(content.getCntStatus()))
                || !CmConst.ItemStatus.ENABLED.equals(content.getItemStatus())) {
            throw new CmException(CmErrorCode.INVALID_STATUS);
        }
        return schedule(cntOid, scheduledTime);
    }

    /** 현재 작업중 리비전을 예약 시점에 고정하며 중복 키를 검사한다. */
    @Override
    @Transactional
    public CmsContentPubEvent.DTO schedule(String cntOid, Long scheduledTime) {
        CmsContent.DTO content = cmsContentRepository.getForUpdate(cntOid);
        CmsPubEventGuard.assertContent(content);
        if (!schedulingEnabled()) {
            throw CmsPubEventGuard.error("SCHEDULING_DISABLED");
        }
        String key = CmsPubEventGuard.buildKey(cntOid, scheduledTime);
        CmsPubEventGuard.assertRevision(cntOid, cmsContentRevisionRepository.get(content.getDraftRevOid()));
        CmsContentPubEvent.DTO previous = previousSchedule(cntOid, key);
        if (repository.active(cntOid) != null
                || (previous != null && !PubStatus.CANCELED.equals(previous.getPubStatus()))) {
            throw CmsPubEventGuard.error(CmsConst.PubEventError.DUPLICATE_SCHEDULE);
        }
        // 같은 시각으로 다시 예약하면 취소 이력과 구별한다. 콘텐츠 행 잠금으로 동시 등록을 막는다.
        if (previous != null) {
            key = "reschedule:" + newOid();
        }
        return add(CmsContentPubEvent.DTO
                .builder()
                .cntOid(cntOid)
                .revOid(content.getDraftRevOid())
                .scheduledTime(scheduledTime)
                .schedKey(key)
                .pubStatus(
                        CmsConst.ContentType.POST.equals(content.getCntType())
                                ? PubStatus.SCHEDULED
                                : PubStatus.WAITING)
                .itemStatus("ENABLED")
                .retryCount(0)
                .build());
    }

    /** 콘텐츠 행 다음 이벤트 행 순으로 잠그고 콘텐츠·이벤트를 원자적으로 발행한다. */
    @Override
    @Transactional
    public CmsContentPubEvent.DTO publishNow(String oid) {
        if (!schedulingEnabled()) {
            throw CmsPubEventGuard.error("SCHEDULING_DISABLED");
        }
        CmsContentPubEvent.DTO event = lockOwned(oid);
        CmsContent.DTO content = cmsContentRepository.getForUpdate(event.getCntOid());
        if (PubStatus.failed(event.getPubStatus())) {
            event = edit(resetFailure(event, content));
        }
        if (!ready(event, content) || !due(event)) {
            throw new CmException(CmErrorCode.INVALID_STATUS);
        }
        return complete(claim(event), event.getLoginOid());
    }

    /** 대기 이벤트만 취소한다. */
    @Override
    @Transactional
    public CmsContentPubEvent.DTO cancel(String oid) {
        CmsContentPubEvent.DTO event = lockOwned(oid);
        CmsContent.DTO content = cmsContentRepository.getForUpdate(event.getCntOid());
        CmsPubEventGuard.assertTransition(event.getPubStatus(), PubStatus.CANCELED);
        // 대기 중인 검토를 닫아 취소 직후 도착한 승인 요청이 즉시 발행으로 바뀌지 않게 한다.
        if (content != null
                && CmsConst.ContentStatus.REVIEW.equals(content.getCntStatus())
                && !CmsConst.ContentType.POST.equals(content.getCntType())
                && event.getRevOid().equals(content.getDraftRevOid())) {
            CmsContent.DTO after = cmsContentRepository.edit(
                    content.toBuilder().cntStatus(CmsConst.ContentStatus.DRAFT).build());
            eventPublisher.publish(new CmsContent.Event(CmsContent.Event.EDIT, after, content));
        }
        return transition(event, PubStatus.CANCELED);
    }

    /** 잠근 콘텐츠의 현재 공개 버전과 일치하는 이벤트만 중단한다. */
    @Override
    @Transactional
    public CmsContentPubEvent.DTO unpublish(String oid) {
        CmsContentPubEvent.DTO event = lockOwned(oid);
        CmsPubEventGuard.assertTransition(event.getPubStatus(), PubStatus.UNPUBLISHED);
        CmsContent.DTO content = cmsContentRepository.getForUpdate(event.getCntOid());
        CmsContentPubEvent.DTO latest = repository.latestPublication(event.getCntOid(), event.getRevOid());
        if (!event.getRevOid().equals(content.getLiveRevOid()) || latest == null || !oid.equals(latest.getOid())) {
            throw new CmException(CmErrorCode.INVALID_STATUS);
        }
        withdraw(content);
        return transition(event, PubStatus.UNPUBLISHED);
    }

    @Override
    @Transactional
    public CmsContent.DTO stopPublication(String cntOid, String expectedLiveRevOid) {
        CmsContent.DTO content = cmsContentRepository.getForUpdate(cntOid);
        CmsPubEventGuard.assertContent(content);
        if (expectedLiveRevOid == null || !expectedLiveRevOid.equals(content.getLiveRevOid())) {
            throw new CmException(CmErrorCode.INVALID_STATUS);
        }
        CmsContentPubEvent.DTO event = repository.latestPublication(cntOid, expectedLiveRevOid);
        if (event != null) {
            transition(event, PubStatus.UNPUBLISHED);
        }
        return withdraw(content);
    }

    private CmsContent.DTO withdraw(CmsContent.DTO content) {
        CmsContent.DTO after = cmsContentRepository.withdraw(content.getOid());
        eventPublisher.publish(new CmsContent.Event(CmsContent.Event.EDIT, after, content));
        return after;
    }

    /** 실패 이벤트만 횟수를 증가시키고 실패 정보를 초기화한다. */
    @Override
    @Transactional
    public CmsContentPubEvent.DTO requeue(String oid) {
        CmsContentPubEvent.DTO event = lockOwned(oid);
        if (!schedulingEnabled()) {
            throw CmsPubEventGuard.error("SCHEDULING_DISABLED");
        }
        return edit(resetFailure(event, cmsContentRepository.getForUpdate(event.getCntOid())));
    }

    /** 콘텐츠 먼저 잠근 후 이벤트를 재조회하여 소유권과 참조를 검증한다. */
    private CmsContentPubEvent.DTO lockOwned(String oid) {
        String cntOid = repository.contentId(oid);
        if (cntOid == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }
        CmsContent.DTO content = cmsContentRepository.getForUpdate(cntOid);
        CmsContentPubEvent.DTO event = repository.getForUpdate(oid);
        CmsPubEventGuard.assertEvent(event, content);
        return event;
    }

    /** 허용된 단일 전이를 저장하고 기존 EDIT 이력을 발행한다. */
    private CmsContentPubEvent.DTO transition(CmsContentPubEvent.DTO event, String target) {
        CmsPubEventGuard.assertTransition(event.getPubStatus(), target);
        return edit(event.toBuilder().pubStatus(target).build());
    }

    /** FAILED 경로의 수동 재시도 횟수 및 실패 정보를 초기화한다. */
    private CmsContentPubEvent.DTO resetFailure(CmsContentPubEvent.DTO event, CmsContent.DTO content) {
        if (!PubStatus.failed(event.getPubStatus())) {
            throw new CmException(CmErrorCode.INVALID_STATUS);
        }
        String target = PubStatus.APPROVED_FAILED.equals(event.getPubStatus())
                ? PubStatus.APPROVED
                : CmsConst.ContentType.POST.equals(content.getCntType()) ? PubStatus.SCHEDULED : PubStatus.WAITING;
        CmsPubEventGuard.assertTransition(event.getPubStatus(), target);
        return event.toBuilder()
                .pubStatus(target)
                .retryCount(event.getRetryCount() == null ? 1 : Math.addExact(event.getRetryCount(), 1))
                .errorCode(null)
                .errorMessage(null)
                .failedTime(null)
                .build();
    }

    @Override
    @Transactional
    public CmsContentPubEvent.DTO add(CmsContentPubEvent.DTO dto) {

        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        CmsContentPubEvent.DTO savedDTO = super.add(dto);

        // 이벤트 발행
        eventPublisher.publish(new CmsContentPubEvent.Event(CmsContentPubEvent.Event.ADD, savedDTO, dto));

        return savedDTO;
    }

    @Override
    @Transactional
    public CmsContentPubEvent.DTO edit(CmsContentPubEvent.DTO dto) {
        CmsContentPubEvent.DTO preDTO = get(dto.getOid());

        CmsContentPubEvent.DTO savedDTO = super.edit(dto);

        // 이벤트 발행
        eventPublisher.publish(new CmsContentPubEvent.Event(CmsContentPubEvent.Event.EDIT, savedDTO, preDTO));

        return savedDTO;
    }

    @Override
    @Transactional
    public CmsContentPubEvent.DTO remove(CmsContentPubEvent.DTO dto) {
        CmsContentPubEvent.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null) {
            return null;
        }

        CmsContentPubEvent.DTO savedDTO = super.remove(dto);

        // 이벤트 발행
        eventPublisher.publish(new CmsContentPubEvent.Event(CmsContentPubEvent.Event.REMOVE, savedDTO, beforeDTO));

        return savedDTO;
    }
}
