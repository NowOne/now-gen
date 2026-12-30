package com.nowone.hr.service.event;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.event.abst.AbstractEvent;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.inter.ShareEventHistoryInterService;
import org.slf4j.Logger;

/** 부서와 사용자 메타 이력은 삭제 시 변경 전 DTO만으로도 대상을 찾는다. */
final class HrMetaHistory {

    private HrMetaHistory() {}

    static void add(ShareEventHistoryInterService history, AbstractEvent<? extends CmmDTO.DTO> event, Logger log) {
        String targetType = event.getTargetType();
        String action = event.getEventType();
        if (targetType == null || targetType.isBlank()) {
            log.warn("이벤트 이력 저장 생략: 대상 유형이 비어 있습니다. eventType={}", action);
            return;
        }

        CmmDTO.DTO previous = event.getBeforeDTO();
        CmmDTO.DTO current = event.getDto();
        CmRequestContext context = CmScopedHelper.ctxOrSystem();
        String before = previous == null ? null : JsonUtil.objectToString(previous);
        String after = current == null ? null : JsonUtil.objectToString(current);
        CmmDTO.DTO target = current != null ? current : previous;
        if (target == null || target.getOid() == null) {
            return;
        }

        history.addEvent(ShareHistory.DTO
                .builder()
                .sessionId(context.getSessionId())
                .requestId(context.getRequestId())
                .requestSeq(context.nextRequestSeq())
                .eventTime(DateUtil.currentTime())
                .actionType(action)
                .targetType(targetType)
                .targetOid(target.getOid())
                .histBefore(CmConst.Event.ADD.equals(action) ? null : before)
                .histAfter(CmConst.Event.REMOVE.equals(action) ? null : after)
                .histSummary(action)
                .build());
    }
}
