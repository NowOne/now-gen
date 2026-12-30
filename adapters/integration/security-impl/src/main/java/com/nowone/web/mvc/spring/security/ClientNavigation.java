package com.nowone.web.mvc.spring.security;

import java.net.URI;
import org.springframework.security.core.Authentication;

/** 현재 접속에 허용된 Client의 명시적 이동 주소만 반환한다. */
@FunctionalInterface
public interface ClientNavigation {
    enum Route {
        START,
        LOGOUT
    }

    String resolve(Authentication authentication, Route route);

    default boolean allowed(Authentication authentication, String path) {
        return false;
    }

    /** 로그인과 로그아웃에서 동일 앱의 절대 경로만 이동 대상으로 인정한다. */
    static boolean local(String path) {
        if (path == null || !path.startsWith("/") || path.startsWith("//") || path.contains("\\")) return false;
        try {
            URI uri = URI.create(path);
            String decoded = uri.getPath();
            return uri.getRawAuthority() == null
                    && decoded != null
                    && !decoded.startsWith("//")
                    && !decoded.contains("\\")
                    && !decoded.contains("%")
                    && decoded.codePoints().noneMatch(Character::isISOControl)
                    && java.util.Arrays.stream(decoded.split("/")).noneMatch(p -> p.equals("..") || p.equals("."));
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }
}
