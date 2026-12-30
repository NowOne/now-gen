package com.nowone.web.mvc.spring.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.Serializable;
import java.time.Clock;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.web.util.WebUtils;

/** 원래 HTTP 요청을 재생하지 않는다. GET 화면의 앱 내부 경로만 5분간 유지한다. */
public final class PageRequestCache extends HttpSessionRequestCache {
    private static final String KEY = PageRequestCache.class.getName();
    private final Clock clock;

    private record Page(String path, long expires) implements Serializable {}

    public PageRequestCache() {
        this(Clock.systemUTC());
    }

    public PageRequestCache(Clock clock) {
        this.clock = clock;
    }

    @Override
    public void saveRequest(HttpServletRequest request, HttpServletResponse response) {
        if (!"GET".equals(request.getMethod())) return;
        String uri = request.getRequestURI();
        if (!uri.startsWith(request.getContextPath() + "/")) return;
        String path = uri.substring(request.getContextPath().length());
        if (ClientNavigation.local(path) && path.length() <= 1024) {
            request.getSession().setAttribute(KEY, new Page(path, clock.millis() + 300000));
        }
    }

    @Override
    public void removeRequest(HttpServletRequest request, HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        if (session != null) session.removeAttribute(KEY);
    }

    static String consume(HttpSession session) {
        synchronized (WebUtils.getSessionMutex(session)) {
            Object value = session.getAttribute(KEY);
            session.removeAttribute(KEY);
            return value instanceof Page page && page.expires() > System.currentTimeMillis() ? page.path() : null;
        }
    }
}
