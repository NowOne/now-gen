package com.nowone.common.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.UserStatusType;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.login.cmm.dto.LoginUserInfo;
import com.nowone.login.inter.LoginInfoInterService;
import com.nowone.login.inter.LoginUserInterService;
import java.util.Objects;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class HrLoginAccessListener {

    private final LoginUserInterService loginUserInterService;

    private final LoginInfoInterService loginInfoInterService;

    public HrLoginAccessListener(
            LoginUserInterService loginUserInterService, LoginInfoInterService loginInfoInterService) {
        this.loginUserInterService = loginUserInterService;
        this.loginInfoInterService = loginInfoInterService;
    }

    /** 업무 상태와 계정의 HR 항목을 같은 트랜잭션에서 반영한다. */
    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
    public void synchronize(HrUser.Event event) {
        HrUser.DTO user = event.getDto();
        if (user == null
                || !(HrUser.Event.ADD.equals(event.getEventType()) || HrUser.Event.EDIT.equals(event.getEventType()))) {
            return;
        }

        LoginUserInfo.DTO account = loginUserInterService.getUserInfo(user.getOid());
        if (account == null || account.isStandalone()) {
            return;
        }

        boolean allowed = isAllowed(user) && Objects.equals(account.getUserId(), user.getUserId());
        String access = allowed ? CmConst.YES : CmConst.NO;
        if (!access.equals(account.getHrAccessYn())) {
            loginUserInterService.edit(LoginUserInfo.DTO
                    .builder()
                    .oid(account.getOid())
                    .hrAccessYn(access)
                    .build());
        }
        if (CmConst.NO.equals(access)) {
            loginInfoInterService.expireAll(
                    account.getCompOid(), account.getOid(), "HR_DISABLED", user.getUpdateUser());
        }
    }

    static boolean isAllowed(HrUser.DTO user) {
        return UserStatusType.ACTIVE.isEquals(user.getUserStatus())
                && CmConst.ItemStatus.ENABLED.equals(user.getItemStatus());
    }
}
