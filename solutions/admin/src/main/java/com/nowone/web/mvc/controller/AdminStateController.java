package com.nowone.web.mvc.controller;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.CmClientResolver;
import com.nowone.cm.service.LoggedInfoService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.HashMap;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.WebUtils;

/** 단일 세션에 한정한 화면 인수 전달. 브라우저에는 임의 참조만 전달한다. */
@RestController
public class AdminStateController {
    private static final String KEY = AdminStateController.class.getName();
    private final LoggedInfoService login;
    private final CmClientResolver clients;
    private final CmAccessChecker access;
    private final Clock clock;

    @Autowired
    public AdminStateController(
            @Qualifier("securityLoggedInfoService") LoggedInfoService login,
            CmClientResolver clients,
            CmAccessChecker access) {
        this(login, clients, access, Clock.systemUTC());
    }

    AdminStateController(LoggedInfoService login, CmClientResolver clients, CmAccessChecker access, Clock clock) {
        this.login = login;
        this.clients = clients;
        this.access = access;
        this.clock = clock;
    }

    public record Write(String page, String value) {}

    public record Read(String page, String reference) {}

    public record Reference(String reference) {}

    public record Value(String value) {}

    private record Owner(String user, String company, String client, String sid, String page) implements Serializable {}

    private record Entry(Owner owner, String value, long expires) implements Serializable {}

    private static final class Entries extends HashMap<String, Entry> {}

    private Owner owner(HttpServletRequest request, HttpSession session, String page) {
        CmUserInfo user = login.loginUser();
        if (session == null
                || !request.isUserInRole("ADMIN")
                || user == null
                || !StringUtils.hasText(user.getOid())
                || !StringUtils.hasText(user.getCompOid())
                || !(session.getAttribute(CmParam.SID) instanceof String sid)
                || sid.isBlank()
                || page == null
                || !page.matches("[a-zA-Z0-9_-]{1,128}")) return null;
        String client = clients.resolve(user.getOid(), null);
        if (!StringUtils.hasText(client) || !access.check(user.getOid(), "/adm/" + page)) return null;
        return new Owner(user.getOid(), user.getCompOid(), client, sid, page);
    }

    private Entries current(HttpSession session, long now) {
        Entries entries = session.getAttribute(KEY) instanceof Entries existing ? existing : new Entries();
        entries.values().removeIf(entry -> entry.expires() <= now);
        return entries;
    }

    private static ResponseEntity.BodyBuilder response(int status) {
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore());
    }

    @PostMapping("/adm/api/state")
    public ResponseEntity<Reference> save(HttpServletRequest request, @RequestBody Write input) {
        HttpSession session = request.getSession(false);
        Owner owner = owner(request, session, input.page());
        if (owner == null) return response(403).build();
        if (input.value() == null) return response(400).build();
        if (input.value().getBytes(StandardCharsets.UTF_8).length > 65536)
            return response(413).build();
        synchronized (WebUtils.getSessionMutex(session)) {
            long now = clock.millis();
            Entries entries = current(session, now);
            if (entries.size() >= 8) return response(429).build();
            String key = UUID.randomUUID().toString();
            entries.put(key, new Entry(owner, input.value(), now + 300000L));
            session.setAttribute(KEY, entries);
            return response(200).body(new Reference(key));
        }
    }

    @PostMapping("/adm/api/state/consume")
    public ResponseEntity<Value> consume(HttpServletRequest request, @RequestBody Read input) {
        HttpSession session = request.getSession(false);
        Owner owner = owner(request, session, input.page());
        if (owner == null) return response(403).build();
        synchronized (WebUtils.getSessionMutex(session)) {
            Entries entries = current(session, clock.millis());
            Entry entry = entries.get(input.reference());
            if (entry == null || !entry.owner().equals(owner))
                return response(404).build();
            entries.remove(input.reference());
            session.setAttribute(KEY, entries);
            return response(200).body(new Value(entry.value()));
        }
    }
}
