package com.nowone.hr.approval;

import com.nowone.approval.inter.ApprovalService;
import com.nowone.approval.inter.ApprovalService.*;
import com.nowone.cm.exception.CmException;
import java.util.Map;
import java.util.Set;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

/** 신청 대상은 로그인 사용자로 고정하고 지정한 별칭 한 필드만 받는다. */
@RestController
@RequestMapping("/adm/api/hr/profile/alias-approvals")
public class HrAliasApprovalController {
    private final ApprovalService approvalService;
    private final AliasReview aliasReview;

    public HrAliasApprovalController(ApprovalService approvalService, AliasReview aliasReview) {
        this.approvalService = approvalService;
        this.aliasReview = aliasReview;
    }

    @PostMapping
    public ResponseEntity<Receipt> request(@RequestBody Map<String, Object> input) {
        if (!input.keySet().equals(Set.of("alias", "key"))
                || !(input.get("alias") instanceof String alias)
                || !(input.get("key") instanceof String key))
            return ResponseEntity.badRequest().build();
        return result(approvalService.request(aliasReview, key, alias));
    }

    @GetMapping("/{oid}")
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public ResponseEntity<AliasReview.Details> get(@PathVariable("oid") String oid) {
        Receipt receipt = approvalService.get(aliasReview, oid);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(aliasReview.details(receipt));
    }

    @PostMapping("/{oid}/decision")
    public ResponseEntity<Receipt> decide(@PathVariable("oid") String oid, @RequestBody Map<String, Object> input) {
        if (!Set.of("version", "status", "key", "reason").containsAll(input.keySet())
                || !(input.get("version") instanceof Integer version)
                || !(input.get("key") instanceof String key)
                || !(input.get("status") instanceof String status)
                || !(status.equals("APPROVED") || status.equals("REJECTED"))
                || (input.get("reason") != null && !(input.get("reason") instanceof String)))
            return ResponseEntity.badRequest().build();
        return result(approvalService.decide(
                aliasReview, oid, new Decision(version, Status.valueOf(status), (String) input.get("reason"), key)));
    }

    private ResponseEntity<Receipt> result(Receipt receipt) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(receipt);
    }

    @ExceptionHandler(CmException.class)
    public ResponseEntity<Void> denied() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .cacheControl(CacheControl.noStore())
                .build();
    }
}
