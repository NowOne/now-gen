/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-09 10:48:32
 */

package com.nowone.am.service.event;

import com.nowone.am.cmm.dto.AmEntityHash;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.event.abst.AbstractEventListener;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.inter.ShareEventHistoryInterService;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 서비스의 이벤트를 처리 한다.
 */
public class AmEntityHashEventListener extends AbstractEventListener<AmEntityHash.Event> {

    private static final Logger log = LoggerFactory.getLogger(AmEntityHashEventListener.class);

    protected final ShareEventHistoryInterService eventHistoryService;

    public AmEntityHashEventListener(ShareEventHistoryInterService eventHistoryService) {
        this.eventHistoryService = eventHistoryService;
    }

    @Override
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(AmEntityHash.Event event) {
        super.on(Objects.requireNonNull(event));
    }

    protected void addEventHistory(AmEntityHash.Event event) {
        // 대상 유형은 필수이므로 비어 있으면 이력 저장만 건너뛴다.
        String targetType = event.getTargetType();
        if (targetType == null || targetType.isBlank()) {
            log.warn("이벤트 이력 저장 생략: 대상 유형이 비어 있습니다. eventType={}", event.getEventType());
            return;
        }

        AmEntityHash.DTO beforeDTO = event.getBeforeDTO();
        AmEntityHash.DTO dto = event.getDto();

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

        if (AmEntityHash.Event.ADD.equals(event.getEventType())) {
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

    @Override
    protected void onAdded(AmEntityHash.Event event) {
        addEventHistory(event);
    }

    @Override
    protected void onEdited(AmEntityHash.Event event) {
        addEventHistory(event);
    }

    @Override
    protected void onRemoved(AmEntityHash.Event event) {
        addEventHistory(event);
    }
}
