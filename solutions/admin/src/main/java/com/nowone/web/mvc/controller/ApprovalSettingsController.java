package com.nowone.web.mvc.controller;

import com.nowone.approval.inter.ApprovalAdministration;
import com.nowone.approval.inter.ApprovalAdministration.Change;
import com.nowone.approval.inter.ApprovalAdministration.Settings;
import com.nowone.cm.exception.CmException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ConcurrentModificationException;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** 관리자 역할과 업무 서비스의 별도 설정 메뉴 권한을 모두 확인한다. */
@RestController
@RequestMapping("/adm/api/approval/settings")
public class ApprovalSettingsController {
    private final ObjectProvider<ApprovalAdministration> approvalAdministration;

    public ApprovalSettingsController(ObjectProvider<ApprovalAdministration> approvalAdministration) {
        this.approvalAdministration = approvalAdministration;
    }

    public record Catalog(boolean enabled, List<Settings> entries) {}

    private ApprovalAdministration service(HttpServletRequest request) {
        if (!request.isUserInRole("ADMIN")) throw new SecurityException();
        return approvalAdministration.getIfAvailable();
    }

    private static ResponseEntity.BodyBuilder response(int code) {
        return ResponseEntity.status(code).cacheControl(CacheControl.noStore());
    }

    @PostMapping("/list")
    public ResponseEntity<Catalog> list(HttpServletRequest request) {
        ApprovalAdministration admin = service(request);
        return response(200).body(new Catalog(admin != null, admin == null ? List.of() : admin.settings()));
    }

    @PostMapping("/save")
    public ResponseEntity<Settings> save(HttpServletRequest request, @RequestBody Change change) {
        ApprovalAdministration admin = service(request);
        if (admin == null) return response(503).build();
        return response(200).body(admin.update(change));
    }

    @ExceptionHandler({SecurityException.class, CmException.class})
    public ResponseEntity<Void> denied() {
        return response(403).build();
    }

    @ExceptionHandler(ConcurrentModificationException.class)
    public ResponseEntity<Void> stale() {
        return response(409).build();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Void> invalid() {
        return response(400).build();
    }
}
