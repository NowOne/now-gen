package com.nowone.flm.service.event;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.event.abst.AbstractEvent;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.inter.ShareEventHistoryInterService;
import java.util.Objects;

/** 파일 관리 이력의 전후 값과 요청 정보를 한 곳에서 구성한다. */
final class FlmEventHistory {

    private FlmEventHistory() {}

    static void add(ShareEventHistoryInterService service, AbstractEvent<? extends CmmDTO.DTO> event, String compOid) {
        CmRequestContext context = CmScopedHelper.ctx();
        String action = event.getEventType();
        String before = event.getBeforeDTO() == null ? null : JsonUtil.objectToString(event.getBeforeDTO());
        CmmDTO.DTO dto = Objects.requireNonNull(event.getDto());
        String after = JsonUtil.objectToString(dto);
        String targetType = event.getTargetType();
        String targetOid = dto.getOid();
        int version = service.getNextTargetVersion(targetType, targetOid);

        service.addEvent(ShareHistory.DTO
                .builder()
                .compOid(compOid)
                .sessionId(context.getSessionId())
                .requestId(context.getRequestId())
                .requestSeq(1)
                .eventTime(DateUtil.currentTime())
                .actionType(action)
                .targetType(targetType)
                .targetOid(targetOid)
                .targetVersion(version)
                .histBefore(CmConst.Event.ADD.equals(action) ? null : before)
                .histAfter(after)
                .histSummary(action)
                .build());
    }
}
