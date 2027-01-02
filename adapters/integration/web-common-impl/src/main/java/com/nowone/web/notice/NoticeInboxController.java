package com.nowone.web.notice;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cm.service.NoticeCenter;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** 식별자를 요청에서 받지 않는다. 재연결 시 본문·권한은 매번 인박스 조회에서 확인한다. */
@RestController
@Profile("notice-jpa")
@RequestMapping("/adm/api/notices")
public class NoticeInboxController {
    private record Owner(String company, String recipient) {}

    private final LoggedInfoService loggedInfoService;
    private final NoticeCenter noticeCenter;
    private final Map<Owner, Set<SseEmitter>> streams = new ConcurrentHashMap<>();

    public NoticeInboxController(LoggedInfoService loggedInfoService, NoticeCenter noticeCenter) {
        this.loggedInfoService = loggedInfoService;
        this.noticeCenter = noticeCenter;
    }

    private Owner owner() {
        CmUserInfo user = loggedInfoService.loginUser();
        if (user == null
                || user.getOid() == null
                || user.getOid().isBlank()
                || user.getCompOid() == null
                || user.getCompOid().isBlank()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return new Owner(user.getCompOid(), user.getOid());
    }

    @GetMapping
    public ResponseEntity<List<NoticeCenter.Message>> inbox() {
        Owner owner = owner();
        noticeCenter.deliverDue(owner.company(), System.currentTimeMillis(), 100);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(noticeCenter.inbox(owner.company(), owner.recipient(), 50));
    }

    @GetMapping("/pending")
    public ResponseEntity<List<NoticeCenter.Message>> pending(@RequestParam(defaultValue = "") String after) {
        Owner owner = owner();
        if (after.length() > 128) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(noticeCenter.pending(owner.company(), owner.recipient(), after, 51));
    }

    @PutMapping("/read")
    public NoticeCenter.Receipt read(@RequestParam String eventId) {
        Owner owner = owner();
        try {
            return noticeCenter.markRead(owner.company(), owner.recipient(), eventId);
        } catch (SecurityException denied) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    @PutMapping("/confirm")
    public NoticeCenter.Receipt confirm(@RequestParam String eventId) {
        Owner owner = owner();
        try {
            return noticeCenter.confirm(owner.company(), owner.recipient(), eventId);
        } catch (SecurityException denied) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    @GetMapping("/preferences")
    public ResponseEntity<Map<NoticeCenter.Level, Boolean>> preferences() {
        Owner owner = owner();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(noticeCenter.preferences(owner.company(), owner.recipient()));
    }

    @PutMapping("/preferences")
    public void preference(@RequestParam NoticeCenter.Level level, @RequestParam boolean enabled) {
        Owner owner = owner();
        noticeCenter.preference(owner.company(), owner.recipient(), level, enabled);
    }

    @GetMapping(value = "/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter events() throws IOException {
        Owner owner = owner();
        SseEmitter stream = new SseEmitter(60000L);
        stream.onCompletion(() -> remove(owner, stream));
        stream.onTimeout(() -> {
            remove(owner, stream);
            stream.complete();
        });
        stream.onError(failure -> remove(owner, stream));
        streams.compute(owner, (key, subscribers) -> {
            Set<SseEmitter> active = subscribers == null ? ConcurrentHashMap.newKeySet() : subscribers;
            active.add(stream);
            return active;
        });
        try {
            stream.send(SseEmitter.event().name("refresh").data("inbox"));
        } catch (IOException | IllegalStateException failure) {
            remove(owner, stream);
            throw failure;
        }
        return stream;
    }

    private void remove(Owner owner, SseEmitter stream) {
        streams.computeIfPresent(owner, (key, subscribers) -> {
            subscribers.remove(stream);
            return subscribers.isEmpty() ? null : subscribers;
        });
    }

    /** 서버가 비동기 요청을 기다리기 전에 구독을 정상 종료한다. */
    @EventListener(ContextClosedEvent.class)
    public void stopEvents() {
        streams.values().forEach(active -> active.forEach(SseEmitter::complete));
        streams.clear();
    }

    @EventListener
    public void onDelivered(NoticeCenter.Delivered event) {
        refresh(new Owner(event.company(), event.recipient()));
    }

    @EventListener
    public void onReceiptChanged(NoticeCenter.ReceiptChanged event) {
        refresh(new Owner(event.company(), event.recipient()));
    }

    private void refresh(Owner owner) {
        for (SseEmitter stream : streams.getOrDefault(owner, Set.of())) {
            try {
                stream.send(SseEmitter.event().name("refresh").data("inbox"));
            } catch (IOException | IllegalStateException failure) {
                remove(owner, stream);
            }
        }
    }
}
