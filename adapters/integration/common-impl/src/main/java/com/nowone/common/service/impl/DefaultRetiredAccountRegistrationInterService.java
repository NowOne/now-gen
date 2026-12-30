package com.nowone.common.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.common.inter.ConfigInterService;
import com.nowone.common.inter.RetiredAccountRegistrationInterService;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.inter.HrUserInfoInterService;
import com.nowone.login.cmm.dto.LoginUserInfo;
import com.nowone.login.inter.LoginUserInterService;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.inter.ShareEventHistoryInterService;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultRetiredAccountRegistrationInterService implements RetiredAccountRegistrationInterService {

    private static final String APPROVALS = "account.retired-id-reuse.approvals";

    private final ConfigInterService configInterService;
    private final HrUserInfoInterService hrUserInfoInterService;
    private final LoginUserInterService loginUserInterService;
    private final ShareEventHistoryInterService shareEventHistoryInterService;

    public DefaultRetiredAccountRegistrationInterService(
            ConfigInterService configInterService,
            HrUserInfoInterService hrUserInfoInterService,
            LoginUserInterService loginUserInterService,
            ShareEventHistoryInterService shareEventHistoryInterService) {
        this.configInterService = configInterService;
        this.hrUserInfoInterService = hrUserInfoInterService;
        this.loginUserInterService = loginUserInterService;
        this.shareEventHistoryInterService = shareEventHistoryInterService;
    }

    @Override
    @Transactional
    public HrUser.DTO register(String retiredOid, String approvalReference, HrUser.DTO replacement) {
        CmRequestContext context = CmScopedHelper.ctx();
        if (context == null
                || StringCheck.isEmpty(context.getCompOid())
                || StringCheck.isEmpty(retiredOid)
                || StringCheck.isEmpty(approvalReference)
                || !approved(retiredOid, approvalReference)) {
            throw new CmException(CmErrorCode.ACCESS_DENIED);
        }
        if (replacement == null
                || StringCheck.isEmpty(replacement.getUserId())
                || StringCheck.isNotEmpty(replacement.getOid())) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR);
        }

        String originalId = replacement.getUserId();
        String archivedId = "~retired~" + UUID.randomUUID();
        hrUserInfoInterService.releaseRetiredUserId(retiredOid, originalId, archivedId);
        loginUserInterService.releaseRetiredLoginId(retiredOid, context.getCompOid(), originalId, archivedId);

        HrUser.DTO saved = hrUserInfoInterService.add(replacement);
        loginUserInterService.registerLoginInfo(LoginUserInfo.DTO
                .builder()
                .oid(saved.getOid())
                .compOid(context.getCompOid())
                .userId(originalId)
                .hrAccessYn(HrLoginAccessListener.isAllowed(saved) ? CmConst.YES : CmConst.NO)
                .twoFactorYn(CmConst.NO)
                .build());

        shareEventHistoryInterService.addEvent(ShareHistory.DTO
                .builder()
                .compOid(context.getCompOid())
                .sessionId(context.getSessionId())
                .requestId(context.getRequestId())
                .requestSeq(context.nextRequestSeq())
                .eventTime(DateUtil.currentTime())
                .targetType(HrUser.Event.TYPE)
                .targetOid(retiredOid)
                .actionType(HrUser.Event.ID_RELEASED)
                .histReason(approvalReference)
                .histBefore(JsonUtil.objectToString(Map.of("userId", originalId)))
                .histAfter(JsonUtil.objectToString(Map.of("archivedId", archivedId, "replacementOid", saved.getOid())))
                .build());
        return saved;
    }

    private boolean approved(String retiredOid, String approvalReference) {
        Map<String, String> approvals = configInterService.getMap(APPROVALS, Map.of());
        return approvals != null && approvalReference.equals(approvals.get(retiredOid));
    }
}
