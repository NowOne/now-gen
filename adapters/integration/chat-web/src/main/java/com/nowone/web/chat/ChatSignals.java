package com.nowone.web.chat;

import com.nowone.chat.cmm.Chat.*;
import com.nowone.chat.persistence.ChatRepository;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import jakarta.annotation.PreDestroy;
import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpSession;
import jakarta.websocket.*;
import jakarta.websocket.server.*;
import java.io.IOException;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.*;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.support.TransactionTemplate;

/** 각 연결은 최초 세션의 회사와 방에 고정한다. 알림에는 순번만 싣는다. */
public class ChatSignals {
    private final ChatRepository chatRepository;
    private final ChatSession chatSession;
    private final ServletContext servletContext;
    private final boolean cluster;
    private final TransactionTemplate read;
    private final Set<Subscription> clients = ConcurrentHashMap.newKeySet();
    private final ScheduledExecutorService delivery = Executors.newSingleThreadScheduledExecutor();

    ChatSignals(
            ChatRepository chatRepository,
            ChatSession chatSession,
            ServletContext servletContext,
            PlatformTransactionManager platformTransactionManager,
            @org.springframework.beans.factory.annotation.Value("${now.chat.cluster:false}") boolean cluster) {
        this.cluster = cluster;
        this.chatRepository = chatRepository;
        this.chatSession = chatSession;
        this.servletContext = servletContext;
        this.read = new TransactionTemplate(platformTransactionManager);
        read.setReadOnly(true);
    }

    @EventListener(ApplicationStartedEvent.class)
    public void start() throws DeploymentException {
        ServerContainer container = (ServerContainer) servletContext.getAttribute(ServerContainer.class.getName());
        ServerEndpointConfig.Configurator config = new ServerEndpointConfig.Configurator() {
            @Override
            public void modifyHandshake(
                    ServerEndpointConfig config, HandshakeRequest request, HandshakeResponse response) {
                String expected = (request.getRequestURI().getScheme().equals("wss") ? "https" : "http") + "://"
                        + request.getRequestURI().getRawAuthority();
                if (request.getHeaders().getOrDefault("Origin", List.of()).equals(List.of(expected))
                        && request.getHttpSession() != null) {
                    config.getUserProperties().put("http", request.getHttpSession());
                }
            }

            @Override
            public <T> T getEndpointInstance(Class<T> type) {
                return type.cast(new Channel());
            }
        };
        container.addEndpoint(ServerEndpointConfig.Builder.create(Channel.class, "/signal/{company}/{room}")
                .configurator(config)
                .build());
        delivery.scheduleWithFixedDelay(() -> clients.forEach(client -> client.check(null)), 2, 2, TimeUnit.SECONDS);
    }

    public class Channel extends Endpoint {
        private Subscription subscription;

        @Override
        public void onOpen(Session session, EndpointConfig config) {
            HttpSession http = (HttpSession) config.getUserProperties().get("http");
            try {
                Actor actor = chatSession.identify(http);
                if (!actor.company().equals(session.getPathParameters().get("company"))) {
                    close(session);
                    return;
                }
                subscription = new Subscription(
                        session, http, actor, session.getPathParameters().get("room"));
                clients.add(subscription);
                subscription.check("ready");
            } catch (RuntimeException denied) {
                close(session);
            }
        }

        @Override
        public void onClose(Session session, CloseReason reason) {
            if (subscription != null) clients.remove(subscription);
        }
    }

    private class Subscription {
        final Session session;
        final HttpSession http;
        final Actor actor;
        final String room;
        Long joined;
        long delivered;

        Subscription(Session session, HttpSession http, Actor actor, String room) {
            this.session = session;
            this.http = http;
            this.actor = actor;
            this.room = room;
        }

        synchronized void check(String signal) {
            try {
                if (session.isOpen() && actor.equals(chatSession.identify(http))) {
                    CmRequestContext ctx =
                            new CmRequestContext(session.getId(), http.getId(), actor.company(), actor.company());
                    Long stamp = ScopedValue.where(CmScopedHelper.CTX, ctx)
                            .call(() -> read.execute(status -> chatRepository.joinedAt(actor, room)));
                    if (joined == null) joined = stamp;
                    if (stamp != null && stamp.equals(joined) && actor.equals(chatSession.identify(http))) {
                        // 이전 비동기 쓰기가 끝나기 전 다음 신호를 겹쳐 쓰지 않는다.
                        if (signal == null && cluster) {
                            long current = ScopedValue.where(CmScopedHelper.CTX, ctx)
                                    .call(() -> read.execute(status -> chatRepository
                                            .memberRoom(actor, room, false)
                                            .orElseThrow()
                                            .changeSeq()));
                            if (current > delivered) signal = Long.toString(current);
                        }
                        if (signal != null) {
                            session.getBasicRemote().sendText(signal);
                            if (!signal.equals("ready")) delivered = Math.max(delivered, Long.parseLong(signal));
                        }
                        return;
                    }
                }
            } catch (IOException transport) {
                clients.remove(this);
                try {
                    session.close();
                } catch (IOException ignored) {
                    /* 소켓 단절 */
                }
                return;
            } catch (RuntimeException failure) {
                // DB 장애 중에는 전송을 중단하되, 권한 만료로 초안을 지우지 않고 재접속 시 자격을 다시 검사한다.
                if (storageFailure(failure)) {
                    clients.remove(this);
                    close(session, new CloseReason(CloseReason.CloseCodes.UNEXPECTED_CONDITION, "unavailable"));
                    return;
                }
            }
            clients.remove(this);
            close(session);
        }
    }

    private static boolean storageFailure(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof DataAccessException
                    || cause instanceof TransactionException
                    || cause instanceof SQLException) return true;
        }
        return false;
    }

    private void close(Session session) {
        close(session, new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, "denied"));
    }

    private void close(Session session, CloseReason reason) {
        try {
            session.close(reason);
        } catch (IOException | IllegalStateException closed) {
            /* 이미 닫힌 연결 */
        }
    }

    @EventListener
    public void changed(Changed changed) {
        // 쓰기 트랜잭션의 연결을 점유한 채 다음 연결을 기다리지 않는다.
        delivery.execute(() -> {
            for (Subscription client : clients)
                if (client.actor.company().equals(changed.company()) && client.room.equals(changed.roomId()))
                    client.check(Long.toString(changed.changeSeq()));
        });
    }

    @PreDestroy
    void stop() {
        delivery.shutdownNow();
    }
}
