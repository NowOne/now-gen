package com.nowone.web.mvc.controller;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.service.HrContactPolicy.Channel;
import com.nowone.hr.service.HrContactVerification;
import com.nowone.hr.service.HrProfileService;
import jakarta.servlet.http.HttpSession;
import java.io.Serializable;
import java.time.Clock;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.WebUtils;

/** 인증된 계정에만 연결한 프로필과 현재 세션 안의 단일 연락처 변경을 관리한다. */
@RestController
@RequestMapping("/adm/api/profile")
public class AdminProfileController {
    private static final String KEY = AdminProfileController.class.getName();
    private static final Set<String> FIELDS =
            Set.of("userName", "userAlias", "userLocale", "userPicture", "userEmail", "handPhone");
    private final LoggedInfoService loggedInfoService;
    private final HrProfileService hrProfileService;
    private final Optional<HrContactVerification> hrContactVerification;
    private final Clock clock;

    @Autowired
    public AdminProfileController(
            @Qualifier("securityLoggedInfoService") LoggedInfoService loggedInfoService,
            HrProfileService hrProfileService,
            Optional<HrContactVerification> hrContactVerification) {
        this(loggedInfoService, hrProfileService, hrContactVerification, Clock.systemUTC());
    }

    AdminProfileController(
            LoggedInfoService loggedInfoService,
            HrProfileService hrProfileService,
            Optional<HrContactVerification> hrContactVerification,
            Clock clock) {
        this.loggedInfoService = loggedInfoService;
        this.hrProfileService = hrProfileService;
        this.hrContactVerification = hrContactVerification;
        this.clock = clock;
    }

    public record Start(Channel channel, String value) {
        @Override
        public String toString() {
            return "Start[" + channel + "]";
        }
    }

    public record Code(String code) {
        @Override
        public String toString() {
            return "Code[비공개]";
        }
    }

    private record Pending(
            String session,
            String company,
            String account,
            Channel channel,
            String value,
            String reference,
            long deadline)
            implements Serializable {
        @Override
        public String toString() {
            return "Pending[" + channel + "]";
        }
    }

    private CmUserInfo actor() {
        CmUserInfo actor = loggedInfoService.loginUser();
        if (actor == null || !StringUtils.hasText(actor.getOid()) || !StringUtils.hasText(actor.getCompOid())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return actor;
    }

    @GetMapping
    public ResponseEntity<HrProfileService.View> current() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(hrProfileService.current(actor()));
    }

    @PutMapping
    public ResponseEntity<Void> update(@RequestBody Map<String, String> changes) {
        CmUserInfo actor = actor();
        if (!FIELDS.containsAll(changes.keySet())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        HrUser.DTO patch = HrUser.DTO
                .builder()
                .oid(actor.getOid())
                .userName(changes.get("userName"))
                .userAlias(changes.get("userAlias"))
                .userLocale(changes.get("userLocale"))
                .userPicture(changes.get("userPicture"))
                .userEmail(changes.get("userEmail"))
                .handPhone(changes.get("handPhone"))
                .build();
        hrProfileService.change(actor, patch, false);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/contact/start")
    public ResponseEntity<Void> start(HttpSession session, @RequestBody Start start) {
        CmUserInfo actor = actor();
        HrContactVerification provider =
                hrContactVerification.orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT));
        if (start.channel() == null
                || !StringUtils.hasText(start.value())
                || start.value().length() > 250) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        String field = start.channel() == Channel.EMAIL ? "userEmail" : "handPhone";
        if (!hrProfileService.current(actor).editable().contains(field))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        synchronized (WebUtils.getSessionMutex(session)) {
            discard(session, actor);
            String reference = provider.start(actor.getCompOid(), actor.getOid(), start.channel(), start.value());
            if (!StringUtils.hasText(reference)) throw new ResponseStatusException(HttpStatus.CONFLICT);
            session.setAttribute(
                    KEY,
                    new Pending(
                            session.getId(),
                            actor.getCompOid(),
                            actor.getOid(),
                            start.channel(),
                            start.value(),
                            reference,
                            clock.millis() + 300000L));
        }
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/contact/cancel")
    public ResponseEntity<Void> cancel(HttpSession session) {
        synchronized (WebUtils.getSessionMutex(session)) {
            discard(session, actor());
        }
        return ResponseEntity.noContent().build();
    }

    private void discard(HttpSession session, CmUserInfo actor) {
        if (session.getAttribute(KEY) instanceof Pending) {
            Pending pending = consume(session, actor);
            hrContactVerification.ifPresent(
                    provider -> provider.cancel(actor.getCompOid(), actor.getOid(), pending.reference()));
        }
    }

    private Pending consume(HttpSession session, CmUserInfo actor) {
        Pending pending = (Pending) session.getAttribute(KEY);
        session.removeAttribute(KEY);
        if (pending == null
                || !pending.session().equals(session.getId())
                || !pending.account().equals(actor.getOid())
                || !pending.company().equals(actor.getCompOid()))
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        return pending;
    }

    @PostMapping("/contact/confirm")
    public ResponseEntity<Void> confirm(HttpSession session, @RequestBody Code input) {
        CmUserInfo actor = actor();
        Pending pending;
        synchronized (WebUtils.getSessionMutex(session)) {
            pending = consume(session, actor);
        }
        if (pending.deadline() <= clock.millis()) {
            hrContactVerification.ifPresent(
                    provider -> provider.cancel(actor.getCompOid(), actor.getOid(), pending.reference()));
            throw new ResponseStatusException(HttpStatus.GONE);
        }
        hrProfileService.confirm(actor, pending.channel(), pending.value(), pending.reference(), input.code());
        return ResponseEntity.noContent().build();
    }
}
