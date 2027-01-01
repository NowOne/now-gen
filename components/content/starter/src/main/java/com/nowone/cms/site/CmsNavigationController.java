package com.nowone.cms.site;

import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.util.CmsRoutePath;
import com.nowone.cms.service.CmsRouteService;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.Serializable;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/adm/api/cms/navigation")
public class CmsNavigationController {
    private static final String KEY = CmsNavigationController.class.getName();
    private final SiteNavigation siteNavigation;
    private final CmsSiteController.Settings settings;
    private final LoggedInfoService loggedInfoService;
    private final CmAccessChecker cmAccessChecker;
    private final CmAccessChecker gqlAmAccessChecker;
    private final CmsRouteService cmsRouteService;

    public CmsNavigationController(
            SiteNavigation siteNavigation,
            CmsSiteController.Settings settings,
            LoggedInfoService loggedInfoService,
            @Qualifier("cmAccessChecker") CmAccessChecker cmAccessChecker,
            @Qualifier("gqlAmAccessChecker") CmAccessChecker gqlAmAccessChecker,
            CmsRouteService cmsRouteService) {
        this.siteNavigation = siteNavigation;
        this.settings = settings;
        this.loggedInfoService = loggedInfoService;
        this.cmAccessChecker = cmAccessChecker;
        this.gqlAmAccessChecker = gqlAmAccessChecker;
        this.cmsRouteService = cmsRouteService;
    }

    private String actor(boolean menu) {
        CmUserInfo user = loggedInfoService.loginUser();
        String company = settings.company();
        if (user == null
                || company == null
                || company.isBlank()
                || !company.equals(user.getCompOid())
                || CmScopedHelper.ctx() == null
                || !company.equals(CmScopedHelper.ctx().getCompOid())
                || !cmAccessChecker.check(user.getOid(), menu ? "/adm/cms-route" : "/adm/cms-content")
                || !gqlAmAccessChecker.check(user.getOid(), "GQL:CmsRouteQuery.list")
                || !gqlAmAccessChecker.check(
                        user.getOid(), menu ? "GQL:CmsRouteMutation.edit" : "GQL:CmsRouteMutation.add")
                || (menu
                        && (!gqlAmAccessChecker.check(user.getOid(), "GQL:CmsContentQuery.get")
                                || !gqlAmAccessChecker.check(user.getOid(), "GQL:CmsBoardQuery.list"))))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return user.getOid();
    }

    record Address(String board, String path) {}

    record Availability(String section, boolean available) {}

    @PostMapping("/address")
    Availability address(@RequestBody Address address) {
        if (settings.company() == null
                || settings.company().isBlank()
                || CmScopedHelper.ctx() == null
                || !settings.company().equals(CmScopedHelper.ctx().getCompOid())) return new Availability(null, false);
        actor(false);
        SiteNavigation.Target target =
                siteNavigation.boards().get(address.board() == null ? "pages" : "board:" + address.board());
        if (target == null) return new Availability(null, false);
        return new Availability(
                target.path(),
                CmsRoutePath.isSitePath(address.path())
                        && cmsRouteService.findOccupiedPath("ko", address.path()) == null);
    }

    record Editor(SiteNavigation.Menu menu, Map<String, SiteNavigation.Target> targets) {}

    record Preview(String token, List<SiteNavigation.Link> links) implements Serializable {}

    private record Pending(String company, String user, SiteNavigation.Menu menu, Preview preview)
            implements Serializable {}

    record Apply(String token) {}

    @GetMapping
    Editor editor() throws IOException {
        actor(true);
        return new Editor(siteNavigation.read(), siteNavigation.choices());
    }

    @PostMapping("/preview")
    Preview preview(@RequestBody SiteNavigation.Menu menu, HttpSession session) {
        String user = actor(true);
        Preview preview = new Preview(UUID.randomUUID().toString(), siteNavigation.preview(menu));
        session.setAttribute(KEY, new Pending(settings.company(), user, menu, preview));
        return preview;
    }

    @PostMapping("/apply")
    Map<String, Boolean> apply(@RequestBody Apply apply, HttpSession session) throws IOException {
        String user = actor(true);
        if (!(session.getAttribute(KEY) instanceof Pending pending)
                || !pending.company().equals(settings.company())
                || !pending.user().equals(user)
                || !pending.preview().token().equals(apply.token())
                || !pending.preview().links().equals(siteNavigation.preview(pending.menu())))
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        session.removeAttribute(KEY);
        siteNavigation.apply(pending.menu());
        return Map.of("applied", true);
    }
}
