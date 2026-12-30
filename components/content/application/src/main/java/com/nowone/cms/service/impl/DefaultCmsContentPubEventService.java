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

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentPubEvent;
import com.nowone.cms.persistence.CmsContentPubEventRepository;
import com.nowone.cms.persistence.CmsContentRepository;
import com.nowone.cms.persistence.CmsContentRevisionRepository;
import com.nowone.cms.service.CmsContentPubEventService;
import com.nowone.cms.service.CmsContentService;
import com.nowone.cms.service.util.CmsPubEventGuard;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultCmsContentPubEventService")
public class DefaultCmsContentPubEventService
        extends AbstractCmService<CmsContentPubEvent.DTO, String, CmsContentPubEventRepository>
        implements CmsContentPubEventService {

    private static final Logger log = LoggerFactory.getLogger(DefaultCmsContentPubEventService.class);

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
     * @return 등록된 이벤트가 있으면 true
     */
    private boolean existsSchedule(String cntOid, String schedKey) {
        SearchParam searchParam = SearchParam.builder()
                .addColumn("cntOid", cntOid)
                .addColumn("schedKey", schedKey)
                .build();
        return getFirst(searchParam) != null;
    }

    /** 외부 트랜잭션도 중단하여 각 후보의 선점·발행·실패를 독립적으로 커밋한다. */
    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void processDue(int limit) {
        if (limit <= 0) {
            return;
        }
        CmsContentPubEventService self = objectProvider.getObject();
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

    /** 이벤트를 최초 조회부터 잠가 최신 상태로 선점한다. 콘텐츠는 소유권 확인용으로 읽기만 한다. */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean claimDue(String oid) {
        CmsContentPubEvent.DTO event = repository.getForUpdate(oid);
        if (event == null) {
            return false;
        }
        CmsPubEventGuard.assertEvent(event, cmsContentRepository.get(event.getCntOid()));
        if (!CmsConst.PubStatus.SCHEDULED.equals(event.getPubStatus())
                || (event.getScheduledTime() != null && event.getScheduledTime() > System.currentTimeMillis())) {
            return false;
        }
        transition(event, CmsConst.PubStatus.RUNNING);
        return true;
    }

    /** 콘텐츠 발행과 이벤트 완료가 동일 트랜잭션에서 함께 커밋되거나 롤백된다. */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public CmsContentPubEvent.DTO publishClaimed(String oid) {
        CmsContentPubEvent.DTO event = lockOwned(oid);
        CmsPubEventGuard.assertTransition(event.getPubStatus(), CmsConst.PubStatus.PUBLISHED);
        CmsContent.DTO content = cmsContentRepository.getForUpdate(event.getCntOid());
        if (!CmsConst.ContentStatus.REVIEW.equals(content.getCntStatus())) {
            throw CmsPubEventGuard.error(CmsConst.PubEventError.CONTENT_STATUS_INVALID);
        }
        CmsPubEventGuard.assertRevision(event.getCntOid(), cmsContentRevisionRepository.get(event.getRevOid()));
        cmsContentService.publishRevision(event.getCntOid(), event.getRevOid());
        return edit(event.toBuilder()
                .pubStatus(CmsConst.PubStatus.PUBLISHED)
                .publishedTime(System.currentTimeMillis())
                .publishedUser(null)
                .build());
    }

    /** 발행 실패를 새 트랜잭션에서 기록하며 재큐잉 횟수는 보존한다. */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public CmsContentPubEvent.DTO failDue(String oid, String errorCode, String errorMessage) {
        CmsContentPubEvent.DTO event = lockOwned(oid);
        CmsPubEventGuard.assertTransition(event.getPubStatus(), CmsConst.PubStatus.FAILED);
        String message = errorMessage == null ? "" : errorMessage;
        return edit(event.toBuilder()
                .pubStatus(CmsConst.PubStatus.FAILED)
                .errorCode(errorCode)
                .errorMessage(message.substring(0, Math.min(message.length(), 500)))
                .failedTime(System.currentTimeMillis())
                .build());
    }

    /** 현재 작업중 리비전을 예약 시점에 고정하며 중복 키를 검사한다. */
    @Override
    @Transactional
    public CmsContentPubEvent.DTO schedule(String cntOid, Long scheduledTime) {
        CmsContent.DTO content = cmsContentRepository.getForUpdate(cntOid);
        CmsPubEventGuard.assertContent(content);
        String key = CmsPubEventGuard.buildKey(cntOid, scheduledTime);
        CmsPubEventGuard.assertRevision(cntOid, cmsContentRevisionRepository.get(content.getDraftRevOid()));
        if (existsSchedule(cntOid, key)) {
            throw CmsPubEventGuard.error(CmsConst.PubEventError.DUPLICATE_SCHEDULE);
        }
        return add(CmsContentPubEvent.DTO
                .builder()
                .cntOid(cntOid)
                .revOid(content.getDraftRevOid())
                .scheduledTime(scheduledTime)
                .schedKey(key)
                .pubStatus(CmsConst.PubStatus.SCHEDULED)
                .retryCount(0)
                .build());
    }

    /** 콘텐츠 행 다음 이벤트 행 순으로 잠그고 콘텐츠·이벤트를 원자적으로 발행한다. */
    @Override
    @Transactional
    public CmsContentPubEvent.DTO publishNow(String oid) {
        CmsContentPubEvent.DTO event = lockOwned(oid);
        String status = event.getPubStatus();
        if (!CmsConst.PubStatus.SCHEDULED.equals(status) && !CmsConst.PubStatus.FAILED.equals(status)) {
            throw new CmException(CmErrorCode.INVALID_STATUS);
        }
        if (CmsConst.PubStatus.FAILED.equals(status)) {
            CmsPubEventGuard.assertTransition(status, CmsConst.PubStatus.SCHEDULED);
            event = edit(resetFailure(event).toBuilder()
                    .retryCount(event.getRetryCount() == null ? 0 : event.getRetryCount())
                    .build());
            status = CmsConst.PubStatus.SCHEDULED;
        }
        CmsPubEventGuard.assertTransition(status, CmsConst.PubStatus.RUNNING);
        CmsContent.DTO content = cmsContentRepository.getForUpdate(event.getCntOid());
        if (!CmsConst.ContentStatus.REVIEW.equals(content.getCntStatus())) {
            throw CmsPubEventGuard.error(CmsConst.PubEventError.CONTENT_STATUS_INVALID);
        }
        CmsPubEventGuard.assertRevision(event.getCntOid(), cmsContentRevisionRepository.get(event.getRevOid()));

        event = edit(event.toBuilder().pubStatus(CmsConst.PubStatus.RUNNING).build());

        cmsContentService.publishRevision(event.getCntOid(), event.getRevOid());

        CmsPubEventGuard.assertTransition(CmsConst.PubStatus.RUNNING, CmsConst.PubStatus.PUBLISHED);
        return edit(event.toBuilder()
                .pubStatus(CmsConst.PubStatus.PUBLISHED)
                .publishedTime(System.currentTimeMillis())
                .publishedUser(event.getLoginOid())
                .build());
    }

    /** 대기 이벤트만 취소한다. */
    @Override
    @Transactional
    public CmsContentPubEvent.DTO cancel(String oid) {
        return transition(lockOwned(oid), CmsConst.PubStatus.CANCELED);
    }

    /** 콘텐츠의 live 포인터는 변경하지 않고 공개 상태만 해제한다. */
    @Override
    @Transactional
    public CmsContentPubEvent.DTO unpublish(String oid) {
        return transition(lockOwned(oid), CmsConst.PubStatus.UNPUBLISHED);
    }

    /** 실패 이벤트만 횟수를 증가시키고 실패 정보를 초기화한다. */
    @Override
    @Transactional
    public CmsContentPubEvent.DTO requeue(String oid) {
        CmsContentPubEvent.DTO event = lockOwned(oid);
        CmsPubEventGuard.assertTransition(event.getPubStatus(), CmsConst.PubStatus.SCHEDULED);
        return edit(resetFailure(event));
    }

    /** 콘텐츠 먼저 잠근 후 이벤트를 재조회하여 소유권과 참조를 검증한다. */
    private CmsContentPubEvent.DTO lockOwned(String oid) {
        CmsContentPubEvent.DTO candidate = repository.get(oid);
        if (candidate == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }
        CmsContent.DTO content = cmsContentRepository.getForUpdate(candidate.getCntOid());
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
    private CmsContentPubEvent.DTO resetFailure(CmsContentPubEvent.DTO event) {
        return event.toBuilder()
                .pubStatus(CmsConst.PubStatus.SCHEDULED)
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
