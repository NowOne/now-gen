package com.nowone.hr.approval;

import com.nowone.approval.inter.ApprovalService;
import com.nowone.cm.exception.CmException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** 상세 검토와 결정은 기존 공통 결재함을 이용한다. */
@RestController
public class HrFieldController {
    private final ApprovalService approvals;
    private final ApprovalService.Action<HrFieldAction.Change> action;

    public HrFieldController(ApprovalService approvals, ApprovalService.Action<HrFieldAction.Change> action) {
        this.approvals = approvals;
        this.action = action;
    }

    @PostMapping("/adm/api/hr/field-approvals")
    public ApprovalService.Receipt request(
            @RequestHeader("Idempotency-Key") String key, @RequestBody HrFieldAction.Change change) {
        return approvals.request(action, key, change);
    }

    @ExceptionHandler(CmException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public void denied() {}
}
