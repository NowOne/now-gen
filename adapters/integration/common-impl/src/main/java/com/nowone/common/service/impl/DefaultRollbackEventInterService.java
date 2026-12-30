package com.nowone.common.service.impl;

import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.inter.RollbackEventInterService;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service("defaultRollbackEventInterService")
public class DefaultRollbackEventInterService implements RollbackEventInterService {

    protected final EventPublisher eventPublisher;

    public DefaultRollbackEventInterService(EventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @Override
    public Runnable prepare(ShareHistory.DTO dto) {
        if (!HrUser.Event.TYPE.equals(dto.getTargetType())) {
            throw new CmException(CmErrorCode.UNSUPPORTED_OPERATION);
        }
        if (!HrUser.Event.EDIT.equals(dto.getActionType())) {
            throw new CmException(CmErrorCode.INVALID_STATUS);
        }
        HrUser.DTO before = JsonUtil.stringToObject(dto.getHistBefore(), HrUser.DTO.class);
        if (before == null
                || before.getOid() == null
                || before.getOid().isBlank()
                || !before.getOid().equals(dto.getTargetOid())) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR);
        }
        HrUser.Event event = new HrUser.Event(HrUser.Event.ROLLBACK, before, null, Map.of("historyOid", dto.getOid()));
        return () -> eventPublisher.publish(event);
    }

    @Override
    public void publish(ShareHistory.DTO dto) {
        prepare(dto).run();
    }
}
