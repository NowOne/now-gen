package com.nowone.hr.service.event;

import com.nowone.cm.cache.CmSolidCache;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.event.abst.AbstractEventListener;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.hr.cmm.constant.HrConst;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.service.HrGroupService;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.inter.ShareEventHistoryInterService;
import java.util.Objects;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 부서 전제 정보를 저장한다.
 */
public class HrGroupEventListener extends AbstractEventListener<HrGroup.Event> {

    private static final Logger log = LoggerFactory.getLogger(HrGroupEventListener.class);

    protected HrGroupService hrGroupService;

    protected final CmSolidCache<String> stringSolidCache;

    protected final ShareEventHistoryInterService eventHistoryService;

    public HrGroupEventListener(
            HrGroupService hrGroupService,
            CmSolidCache<String> stringSolidCache,
            ShareEventHistoryInterService eventHistoryService) {
        this.hrGroupService = hrGroupService;
        this.stringSolidCache = stringSolidCache;
        this.eventHistoryService = eventHistoryService;
    }

    @Override
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(HrGroup.Event event) {
        if (HrGroup.Event.PATH_CHANGE.equals(event.getEventType())) {
            onPathChanged(event);
        } else if (HrGroup.Event.USE_YN_CHANGE.equals(event.getEventType())) {
            onUseChanged(event);
        } else {
            super.on(event);
        }
    }

    /**
     * event 기록
     * @param event
     */
    protected void addEventHistory(HrGroup.Event event) {
        // 대상 유형은 필수이므로 비어 있으면 이력 저장만 건너뛴다.
        String targetType = event.getTargetType();
        if (targetType == null || targetType.isBlank()) {
            log.warn("이벤트 이력 저장 생략: 대상 유형이 비어 있습니다. eventType={}", event.getEventType());
            return;
        }

        HrGroup.DTO beforeDTO = event.getBeforeDTO();
        HrGroup.DTO dto = event.getDto();

        // 요청 컨텍스트가 바인딩되지 않은 경우 합성 컨텍스트를 사용한다.
        CmRequestContext ctx = CmScopedHelper.ctxOrSystem();

        String before = null;
        String after = null;

        if (beforeDTO != null) {
            before = JsonUtil.objectToString(event.getBeforeDTO());
        }

        if (dto != null) {
            after = JsonUtil.objectToString(dto);
        }

        if (HrGroup.Event.ADD.equals(event.getEventType())) {
            before = null;
        }

        String targetOid = dto.getOid();

        // 같은 요청의 이력 순번은 컨텍스트 카운터로 증가시킨다.
        int requestSeq = ctx.nextRequestSeq();
        long curTime = DateUtil.currentTime();

        ShareHistory.DTO historyDTO = ShareHistory.DTO
                .builder()
                .sessionId(ctx.getSessionId())
                .requestId(ctx.getRequestId())
                .requestSeq(requestSeq)
                .eventTime(curTime)
                .actionType(event.getEventType())
                .targetType(targetType)
                .targetOid(targetOid)
                .histBefore(before)
                .histAfter(after)
                .histSummary(event.getEventType())
                .build();

        eventHistoryService.addEvent(historyDTO);
    }

    /** 같은 회사·유형의 변경 전후 키는 한 번만 지운다. */
    protected void removeCache(String compOid, HrGroup.DTO... groups) {
        Stream.of(groups)
                .filter(Objects::nonNull)
                .map(group -> HrConst.CacheKey.groupList(group.getGroupType(), compOid))
                .filter(Objects::nonNull)
                .distinct()
                .forEach(stringSolidCache::remove);
    }

    protected void onUseChanged(HrGroup.Event event) {
        handleGroupChange(event);
    }

    protected void onPathChanged(HrGroup.Event event) {
        handleGroupChange(event);
    }

    @Override
    protected void onAdded(HrGroup.Event event) {
        removeCache(HrConst.CacheKey.eventCompany(event.getParams()), event.getDto());
        addEventHistory(event);
    }

    @Override
    protected void onEdited(HrGroup.Event event) {
        handleGroupChange(event);
    }

    @Override
    protected void onRemoved(HrGroup.Event event) {
        handleGroupChange(event);
    }

    /** 변경과 삭제에서 이전 대상까지 무효화하되 이력에는 원래 이벤트 종류를 남긴다. */
    private void handleGroupChange(HrGroup.Event event) {
        removeCache(HrConst.CacheKey.eventCompany(event.getParams()), event.getBeforeDTO(), event.getDto());
        addEventHistory(event);
    }
}
