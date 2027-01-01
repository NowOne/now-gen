package com.nowone.web.mvc.controller;

import com.nowone.approval.inter.ApprovalService;
import com.nowone.approval.inter.ApprovalService.*;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** 회사와 처리자는 로그인 문맥에서만 가져온다. 업무 등록과 작업자 콜백은 외부에 노출하지 않는다. */
@RestController
@RequestMapping("/adm/api/approval")
public class ApprovalInboxController {
    private final LoggedInfoService loggedInfoService;
    private final CmAccessChecker cmAccessChecker;
    private final ObjectProvider<ApprovalService> approvalService;
    private final ObjectProvider<Action<?>> actions;

    public ApprovalInboxController(
            @Qualifier("securityLoggedInfoService") LoggedInfoService loggedInfoService,
            CmAccessChecker cmAccessChecker,
            ObjectProvider<ApprovalService> approvalService,
            ObjectProvider<Action<?>> actions) {
        this.loggedInfoService = loggedInfoService;
        this.cmAccessChecker = cmAccessChecker;
        this.approvalService = approvalService;
        this.actions = actions;
    }

    public record Page(Box box, int offset, int size) {}

    public record Rows(List<Item> items, boolean more, boolean enabled) {}

    public record Target(String action, String oid) {}

    public record Change(String action, String oid, Long version, Command command, String reason, String key) {}

    private ApprovalService service(HttpServletRequest request) {
        CmUserInfo user = loggedInfoService.loginUser();
        if (user == null
                || user.getOid() == null
                || user.getOid().isBlank()
                || !request.isUserInRole("ADMIN")
                || !cmAccessChecker.check(user.getOid(), "/adm/approval-inbox")) throw new SecurityException();
        return approvalService.getIfAvailable();
    }

    private Action<?> registered(String name) {
        return actions.stream()
                .filter(action -> action.name().equals(name))
                .findFirst()
                .orElseThrow(SecurityException::new);
    }

    private static ResponseEntity.BodyBuilder response(int status) {
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore());
    }

    @ExceptionHandler({SecurityException.class, CmException.class})
    public ResponseEntity<Void> denied() {
        return response(403).build();
    }

    @PostMapping("/list")
    public ResponseEntity<Rows> list(HttpServletRequest request, @RequestBody Page page) {
        ApprovalService service = service(request);
        if (page.box() == null || page.offset() < 0 || page.size() < 1 || page.size() > 99)
            return response(400).build();
        if (service == null || actions.stream().findAny().isEmpty())
            return response(200).body(new Rows(List.of(), false, service != null));
        List<Item> rows = service.inbox(page.box(), page.offset(), page.size() + 1);
        return response(200).body(new Rows(rows.stream().limit(page.size()).toList(), rows.size() > page.size(), true));
    }

    @PostMapping("/detail")
    public ResponseEntity<Detail> detail(HttpServletRequest request, @RequestBody Target target) {
        ApprovalService service = service(request);
        if (service == null) return response(503).build();
        return response(200).body(service.detail(registered(target.action()), target.oid()));
    }

    @PostMapping("/command")
    public ResponseEntity<Void> command(HttpServletRequest request, @RequestBody Change change) {
        ApprovalService service = service(request);
        if (service == null) return response(503).build();
        if (change.command() == null || change.version() == null || change.version() < 0)
            return response(400).build();
        Action<?> action = registered(change.action());
        String oid = change.oid();
        long version = change.version();
        String reason = change.reason();
        Detail detail = service.detail(action, oid);
        if (detail.item().receipt().version() != version) return response(409).build();
        if (!detail.commands().contains(change.command())) throw new SecurityException();
        switch (change.command()) {
            case APPROVE, REJECT ->
                service.decide(
                        action,
                        oid,
                        new Decision(
                                version,
                                change.command() == Command.APPROVE ? Status.APPROVED : Status.REJECTED,
                                reason,
                                change.key()));
            case WITHDRAW -> service.withdraw(action, oid, version, reason);
            case REVOKE -> service.revoke(action, oid, version, reason);
            case CANCEL -> service.cancel(action, oid, version, reason);
            case EXECUTE -> service.execute(action, oid, version);
            case COMPENSATE -> service.compensate(action, oid, version, reason);
        }
        return response(204).build();
    }
}
