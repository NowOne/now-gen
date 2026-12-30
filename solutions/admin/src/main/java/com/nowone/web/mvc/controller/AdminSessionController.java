package com.nowone.web.mvc.controller;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.CmClientResolver;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.web.mvc.spring.config.ClientRules;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AdminSessionController {
    private final CmClientResolver cmClientResolver;
    private final ClientRules clientRules;
    private final LoggedInfoService loggedInfoService;
    private final CmAccessChecker cmAccessChecker;

    public AdminSessionController(
            @Qualifier("securityLoggedInfoService") LoggedInfoService loggedInfoService,
            CmAccessChecker cmAccessChecker,
            CmClientResolver cmClientResolver,
            ClientRules clientRules) {
        this.cmClientResolver = cmClientResolver;
        this.clientRules = clientRules;
        this.loggedInfoService = loggedInfoService;
        this.cmAccessChecker = cmAccessChecker;
    }

    public record Proof(
            String owner,
            String generation,
            String csrfHeader,
            String csrfToken,
            String clientOid,
            String theme,
            String layout,
            int expiresInSeconds) {}

    @GetMapping("/adm/api/session")
    public ResponseEntity<Proof> session(HttpServletRequest request, @RequestParam(required = false) String page)
            throws NoSuchAlgorithmException {
        CmUserInfo user = loggedInfoService.loginUser();
        HttpSession session = request.getSession(false);
        if (user == null
                || !StringUtils.hasText(user.getOid())
                || !StringUtils.hasText(user.getCompOid())
                || session == null
                || !(session.getAttribute(CmParam.SID) instanceof String sid)
                || !StringUtils.hasText(sid)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .cacheControl(CacheControl.noStore())
                    .build();
        }

        String clientOid = cmClientResolver.resolve(user.getOid(), null);
        if (clientOid == null
                || !request.isUserInRole("ADMIN")
                || (page != null
                        && (!page.matches("[a-zA-Z0-9_-]+") || !cmAccessChecker.check(user.getOid(), "/adm/" + page)))
                || !(request.getAttribute("_csrf") instanceof CsrfToken csrf)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .cacheControl(CacheControl.noStore())
                    .build();
        }

        // 기존 HTML의 로그인 시각이 0인 경우에도 같은 계정의 재로그인을 구분한다. SID는 응답에 담지 않는다.
        String owner = user.getOid() + ":" + user.getCompOid() + ":" + user.getLoginTime();
        byte[] generation = MessageDigest.getInstance("SHA-256").digest(sid.getBytes(StandardCharsets.UTF_8));
        ClientRules.Rule rule = clientRules.rules().get(clientOid);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(new Proof(
                        owner,
                        HexFormat.of().formatHex(generation),
                        csrf.getHeaderName(),
                        csrf.getToken(),
                        clientOid,
                        rule == null ? null : rule.theme(),
                        rule == null ? null : rule.layout(),
                        session.getMaxInactiveInterval()));
    }
}
