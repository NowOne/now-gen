package com.nowone.web.chat;

import com.nowone.chat.cmm.Chat.*;
import com.nowone.chat.persistence.ChatRepository;
import com.nowone.chat.service.ChatException;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import jakarta.annotation.PreDestroy;
import jakarta.servlet.http.HttpSession;
import java.net.URI;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.context.event.EventListener;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/push")
public class ChatPush {
    private static final Set<String> PROVIDERS =
            Set.of("fcm.googleapis.com", "updates.push.services.mozilla.com", "web.push.apple.com");
    private final Map<String, Device> devices = new ConcurrentHashMap<>();
    private final ScheduledExecutorService clock = Executors.newSingleThreadScheduledExecutor();
    private final ExecutorService sender = Executors.newVirtualThreadPerTaskExecutor();
    private final ChatSession session;
    private final ChatRepository repository;
    private final Optional<PushTransport> transport;
    private final TransactionTemplate read;

    ChatPush(
            ChatSession session,
            ChatRepository repository,
            Optional<PushTransport> transport,
            PlatformTransactionManager manager) {
        this.session = session;
        this.repository = repository;
        this.transport = transport;
        read = new TransactionTemplate(manager);
        read.setReadOnly(true);
        if (transport.isPresent())
            clock.scheduleWithFixedDelay(() -> devices.values().forEach(Device::schedule), 2, 2, TimeUnit.SECONDS);
    }

    record Registration(String endpoint, Long expires, String previous) {}

    record Settings(String publicKey, boolean enabled) {}

    record Target(String roomId, String topic) {}

    @GetMapping
    Settings settings(HttpSession http) {
        Actor actor = session.current();
        Device device = devices.get(http.getId());
        return new Settings(
                transport.map(PushTransport::publicKey).orElse(""),
                device != null && actor.equals(device.actor) && device.active());
    }

    @PostMapping
    Settings register(HttpSession http, @RequestBody Registration registration) {
        Actor actor = session.current();
        String value = registration.endpoint();
        if (value == null || value.isBlank()) {
            devices.remove(http.getId());
            return settings(http);
        }
        if (transport.isEmpty() || value.length() > 2048) throw new ChatException(ChatException.Code.DENIED);
        URI endpoint = URI.create(value);
        long expires = registration.expires() == null ? Long.MAX_VALUE : registration.expires();
        if (!"https".equals(endpoint.getScheme())
                || endpoint.getHost() == null
                || !PROVIDERS.contains(endpoint.getHost())
                || endpoint.getUserInfo() != null
                || endpoint.getFragment() != null
                || endpoint.getPort() != -1
                || expires <= System.currentTimeMillis()) throw new ChatException(ChatException.Code.DENIED);
        Device device = new Device(actor, http, endpoint, expires);
        device.seen.putAll(device.unread());
        if (registration.previous() != null) {
            Device old = devices.get(http.getId());
            if (old == null
                    || !old.active()
                    || !actor.equals(old.actor)
                    || !old.endpoint.toString().equals(registration.previous())
                    || !devices.replace(http.getId(), old, device)) throw new ChatException(ChatException.Code.DENIED);
            return settings(http);
        }
        devices.put(http.getId(), device);
        return settings(http);
    }

    @PostMapping("/open")
    List<Target> open(HttpSession http, @RequestBody Registration registration) {
        Actor actor = session.current();
        Device device = devices.get(http.getId());
        if (device != null
                && device.actor.equals(actor)
                && device.active()
                && device.endpoint.toString().equals(registration.endpoint())) {
            var current = device.unread();
            List<Target> waiting = new ArrayList<>();
            device.pending.forEach((room, target) -> {
                if (device.pending.remove(room, target) && current.containsKey(room)) waiting.add(target);
            });
            return waiting;
        }
        throw new ChatException(ChatException.Code.DENIED);
    }

    @ExceptionHandler({ChatException.class, IllegalArgumentException.class})
    ResponseEntity<Void> denied() {
        return ResponseEntity.status(403).build();
    }

    @EventListener
    public void changed(Changed change) {
        for (Device device : devices.values()) if (device.actor.company().equals(change.company())) device.schedule();
    }

    private class Device {
        final Actor actor;
        final HttpSession http;
        final String id;
        final URI endpoint;
        final long expires;
        final AtomicBoolean busy = new AtomicBoolean();
        final Map<String, Long> seen = new HashMap<>();
        final Map<String, Target> pending = new ConcurrentHashMap<>();

        Device(Actor actor, HttpSession http, URI endpoint, long expires) {
            this.actor = actor;
            this.http = http;
            this.id = http.getId();
            this.endpoint = endpoint;
            this.expires = expires;
        }

        boolean active() {
            try {
                return devices.get(id) == this
                        && expires > System.currentTimeMillis()
                        && actor.equals(session.identify(http));
            } catch (RuntimeException expired) {
                return false;
            }
        }

        Map<String, Long> unread() {
            CmRequestContext ctx = new CmRequestContext("push", id, actor.company(), actor.company());
            return ScopedValue.where(CmScopedHelper.CTX, ctx).call(() -> read.execute(s -> repository.incoming(actor)));
        }

        void schedule() {
            if (!busy.compareAndSet(false, true)) return;
            sender.execute(() -> {
                try {
                    if (!active()) {
                        devices.remove(id, this);
                        return;
                    }
                    unread().forEach(this::deliver);
                } catch (RuntimeException unavailable) {
                    // 다음 주기에 저장 기록부터 다시 확인한다.
                } finally {
                    busy.set(false);
                }
            });
        }

        void deliver(String room, long seq) {
            if (seq <= seen.getOrDefault(room, 0L)) return;
            Target next = new Target(room, UUID.randomUUID().toString().replace("-", ""));
            for (int attempt = 0; attempt < 2; attempt++) {
                if (!active() || unread().getOrDefault(room, 0L) != seq) return;
                pending.put(room, next);
                seen.put(room, seq);
                try {
                    int status = transport.orElseThrow().send(endpoint, next.topic());
                    if (status == 404 || status == 410) devices.remove(id, this);
                    if (status < 500 && status != 429) {
                        if (status >= 400) pending.remove(room, next);
                        return;
                    }
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (Exception unavailable) {
                    // 응답이 사라져도 같은 Topic으로 한 번만 재시도한다.
                }
                if (attempt == 0) java.util.concurrent.locks.LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(300));
            }
        }
    }

    @PreDestroy
    void stop() {
        clock.shutdownNow();
        sender.shutdownNow();
        devices.clear();
    }
}
