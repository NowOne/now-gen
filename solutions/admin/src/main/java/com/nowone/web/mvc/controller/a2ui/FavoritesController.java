package com.nowone.web.mvc.controller.a2ui;

import com.nowone.cm.a2ui.A2uiFavorites;
import com.nowone.cm.a2ui.A2uiFavorites.*;
import com.nowone.cm.a2ui.A2uiPageCatalog;
import com.nowone.cm.a2ui.A2uiPageException;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.CmClientResolver;
import com.nowone.cm.service.LoggedInfoService;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.*;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** 사용자·회사·Client와 메뉴 경로는 서버에서 확정한다. */
@RestController
@RegisterReflectionForBinding({State.class, Entry.class, Owner.class})
public class FavoritesController {
    private final LoggedInfoService login;
    private final CmClientResolver clients;
    private final CmAccessChecker access;
    private final A2uiPageCatalog catalog;
    private final A2uiFavorites favorites;

    public FavoritesController(
            @Qualifier("securityLoggedInfoService") LoggedInfoService login,
            CmClientResolver clients,
            CmAccessChecker access,
            A2uiPageCatalog catalog,
            A2uiFavorites favorites) {
        this.login = login;
        this.clients = clients;
        this.access = access;
        this.catalog = catalog;
        this.favorites = favorites;
    }

    public record Command(Action action, String page) {}

    @PostMapping("/adm/api/a2ui/favorites")
    public ResponseEntity<State> apply(HttpServletRequest request, @RequestBody Command command) throws IOException {
        CmUserInfo user = login.loginUser();
        if (!request.isUserInRole("ADMIN")
                || user == null
                || !StringUtils.hasText(user.getOid())
                || !StringUtils.hasText(user.getCompOid())
                || CmScopedHelper.ctx() == null
                || !user.getCompOid().equals(CmScopedHelper.ctx().getCompOid()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        Owner owner = new Owner(user.getCompOid(), clients.resolve(user.getOid(), null), user.getOid());
        Map<String, Boolean> permitted = new HashMap<>();
        try {
            State state = favorites.apply(
                    owner,
                    command.action(),
                    command.page(),
                    page -> permitted.computeIfAbsent(page, key -> {
                        try {
                            return access.check(user.getOid(), catalog.sourcePath(key));
                        } catch (A2uiPageException removed) {
                            return false;
                        }
                    }));
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(state);
        } catch (A2uiPageException ex) {
            throw new ResponseStatusException(
                    switch (ex.reason()) {
                        case FORBIDDEN -> HttpStatus.FORBIDDEN;
                        case CONFLICT -> HttpStatus.CONFLICT;
                        default -> HttpStatus.BAD_REQUEST;
                    });
        }
    }
}
