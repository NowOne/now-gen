package com.nowone.web.mvc.controller;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.login.cmm.dto.LoginUserInfo;
import com.nowone.login.inter.LoginUserInterService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** 접근 권한 관리자가 현재 회사에서 특정 계정의 화면·GraphQL 판정만 확인한다. 대상 업무는 실행하지 않는다. */
@RestController
public class AdminAccessPreviewController {
    private final LoggedInfoService loggedInfoService;
    private final LoginUserInterService loginUserInterService;
    private final CmAccessChecker cmAccessChecker;
    private final CmAccessChecker gqlAmAccessChecker;

    public AdminAccessPreviewController(
            @Qualifier("securityLoggedInfoService") LoggedInfoService loggedInfoService,
            LoginUserInterService loginUserInterService,
            CmAccessChecker cmAccessChecker,
            @Qualifier("gqlAmAccessChecker") CmAccessChecker gqlAmAccessChecker) {
        this.loggedInfoService = loggedInfoService;
        this.loginUserInterService = loginUserInterService;
        this.cmAccessChecker = cmAccessChecker;
        this.gqlAmAccessChecker = gqlAmAccessChecker;
    }

    public record Input(String userOid, String path) {}

    @PostMapping("/adm/api/access/preview")
    public ResponseEntity<Boolean> preview(HttpServletRequest request, @RequestBody Input input) {
        CmUserInfo actor = loggedInfoService.loginUser();
        if (actor == null
                || !StringUtils.hasText(actor.getOid())
                || !StringUtils.hasText(actor.getCompOid())
                || !request.isUserInRole("ADMIN")
                || !cmAccessChecker.check(actor.getOid(), "/adm/am-resource")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (!StringUtils.hasText(input.userOid())
                || !StringUtils.hasText(input.path())
                || input.path().length() > 500
                || !(input.path().startsWith("/")
                        || input.path().matches("GQL:[_A-Za-z][_A-Za-z0-9]*[.][_A-Za-z][_A-Za-z0-9]*"))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        LoginUserInfo.DTO target = loginUserInterService.getUserInfo(input.userOid());
        if (target == null || !actor.getCompOid().equals(target.getCompOid()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        CmAccessChecker checker = input.path().startsWith("GQL:") ? gqlAmAccessChecker : cmAccessChecker;
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(checker.check(input.userOid(), input.path()));
    }
}
