package com.nowone.common.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.event.abst.AbstractEvent;
import com.nowone.cm.event.abst.AbstractEventHistoryService;
import com.nowone.cm.util.DateUtil;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.inter.ShareEventHistoryInterService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.stereotype.Service;

@Service("defaultEventHistoryService")
public class DefaultEventHistoryService extends AbstractEventHistoryService {

    private static final Logger log = LoggerFactory.getLogger(DefaultEventHistoryService.class);

    protected final ShareEventHistoryInterService shareEventHistoryInterService;

    private final Environment environment;

    public DefaultEventHistoryService(ShareEventHistoryInterService shareEventHistoryInterService) {
        this(shareEventHistoryInterService, new StandardEnvironment());
    }

    @Autowired
    public DefaultEventHistoryService(
            ShareEventHistoryInterService shareEventHistoryInterService, Environment environment) {
        this.environment = environment;
        this.shareEventHistoryInterService = shareEventHistoryInterService;
    }

    /**
     * 대상 유형이 있는 이벤트를 요청 컨텍스트 또는 합성 컨텍스트로 이력에 기록한다.
     * 대상 식별자는 생략할 수 있으므로, 더 엄격한 선택적 검증인
     * {@link AbstractEvent#hasValidTarget()}는 이 경계에서 강제하지 않는다.
     *
     * @param event 이력으로 기록할 이벤트
     */
    @Override
    public void add(AbstractEvent<?> event) {
        String targetType = event.getTargetType();
        if (targetType == null || targetType.isBlank()) {
            log.warn("이벤트 이력 저장 생략: 대상 유형이 비어 있습니다. eventType={}", event.getEventType());
            return;
        }

        HistoryPayload.Level level = environment.getProperty(
                "now.history." + targetType + ".level", HistoryPayload.Level.class, HistoryPayload.Level.SNAPSHOT);
        if (level == HistoryPayload.Level.NONE) return;
        Object before = CmConst.Event.ADD.equals(event.getEventType()) ? null : event.getBeforeDTO();
        HistoryPayload payload = HistoryPayload.capture(level, event.getEventType(), before, event.getDto());
        CmRequestContext ctx = CmScopedHelper.ctxOrSystem();

        String targetOid = event.getTargetOid();

        int requestSeq = ctx.nextRequestSeq();
        long curTime = DateUtil.currentTime();

        ShareHistory.DTO historyDTO = ShareHistory.DTO
                .builder()
                .compOid(ctx.getCompOid())
                .sessionId(ctx.getSessionId())
                .requestId(ctx.getRequestId())
                .requestSeq(requestSeq)
                .eventTime(curTime)
                .actorUserOid(
                        event.getDto() instanceof CmmDTO.DTO dto
                                ? dto.getUpdateUser() != null ? dto.getUpdateUser() : dto.getInsertUser()
                                : null)
                .histSystem(event.auditCategory().name())
                .actionType(event.getEventType())
                .targetType(targetType)
                .targetOid(targetOid)
                .histBefore(payload.before())
                .histAfter(payload.after())
                .histSummary(payload.summary())
                .build();

        shareEventHistoryInterService.addEvent(historyDTO);
    }
}
