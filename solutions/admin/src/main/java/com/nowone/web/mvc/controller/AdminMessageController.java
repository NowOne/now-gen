package com.nowone.web.mvc.controller;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.share.service.ShareMessageService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** 로그인한 관리자의 회사에서만 조회한다. 수정은 환경 설정 권한을 추가로 검사한다. */
@RestController
public class AdminMessageController {
    private final LoggedInfoService logged;
    private final CmAccessChecker access;
    private final ShareMessageService messages;

    public AdminMessageController(
            @Qualifier("securityLoggedInfoService") LoggedInfoService logged,
            CmAccessChecker access,
            ShareMessageService messages) {
        this.logged = logged;
        this.access = access;
        this.messages = messages;
    }

    public record Labels(Map<String, String> messages, boolean canManage, String company) {}

    public record Change(String key, String value) {}

    private CmUserInfo admin(HttpServletRequest request) {
        var user = logged.loginUser();
        if (user == null || !StringUtils.hasText(user.getOid()) || !StringUtils.hasText(user.getCompOid())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        if (!request.isUserInRole("ADMIN")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return user;
    }

    @GetMapping("/adm/api/messages/{language:ko|en}")
    public ResponseEntity<Labels> labels(HttpServletRequest request, @PathVariable String language) {
        var user = admin(request);
        var labels = new Labels(
                messages.messages(user.getCompOid(), language),
                access.check(user.getOid(), "/adm/share-config"),
                user.getCompOid());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(labels);
    }

    @PutMapping("/adm/api/messages/{language:ko|en}")
    public ResponseEntity<Void> update(
            HttpServletRequest request, @PathVariable String language, @RequestBody Change change) {
        var user = admin(request);
        if (!access.check(user.getOid(), "/adm/share-config")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        try {
            messages.change(user.getCompOid(), language, change.key(), change.value());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
        return ResponseEntity.noContent().build();
    }
}
