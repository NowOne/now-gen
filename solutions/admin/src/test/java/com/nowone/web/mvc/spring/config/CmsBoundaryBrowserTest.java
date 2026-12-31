package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.*;

import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionListener;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

@EnabledIfEnvironmentVariable(named = "NOW_CMS_BOUNDARY", matches = "true")
class CmsBoundaryBrowserTest {
    /** 시험 앱에서만 실제 서버 세션을 무효화한다. 식별자나 인증값은 브라우저 스크립트와 교환하지 않는다. */
    static class Sessions implements HttpSessionListener {
        private final Set<HttpSession> sessions = ConcurrentHashMap.newKeySet();

        @Override
        public void sessionCreated(HttpSessionEvent event) {
            sessions.add(event.getSession());
        }

        @Override
        public void sessionDestroyed(HttpSessionEvent event) {
            sessions.remove(event.getSession());
        }

        void expire() {
            assertFalse(sessions.isEmpty());
            Set.copyOf(sessions).forEach(HttpSession::invalidate);
        }
    }

    /** 같은 글을 연 두 탭, 업로드 연결 단절과 세션 만료 중 별도 입력이 저장본을 덮어쓰지 않아야 한다. */
    @Test
    void interruptions(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.cmsMedia(directory)) {
            Fixture fixture = new Fixture(data);
            Path out = Files.createDirectories(
                    Path.of("../../build/accept11/boundary").toAbsolutePath().normalize());
            ProcessBuilder runner = new ProcessBuilder("node", "../../tools/verification/test/accept-boundary.cjs");
            runner.environment().put("A2UI_ORIGIN", "http://127.0.0.1:" + data.port());
            runner.environment()
                    .put(
                            "A2UI_TEST_LOGIN",
                            fixture.account(Fixture.Account.ADMIN).login());
            runner.environment().put("A2UI_TEST_PASSWORD", fixture.password(Fixture.Account.ADMIN));
            runner.environment().put("ACCEPT_EVIDENCE", out.toString());
            Path expire = directory.resolve("expire");
            runner.environment().put("EXPIRE_MARK", expire.toString());
            Path log = out.resolve("browser.log");
            Process browser = runner.redirectErrorStream(true)
                    .redirectOutput(log.toFile())
                    .start();
            try {
                long end = System.nanoTime() + TimeUnit.MINUTES.toNanos(2);
                while (!browser.waitFor(150, TimeUnit.MILLISECONDS) && System.nanoTime() < end) {
                    if (Files.exists(expire)) {
                        data.bean(Sessions.class).expire();
                        Files.delete(expire);
                    }
                }
                assertFalse(browser.isAlive());
                assertEquals(0, browser.exitValue(), log.toString());
                assertEquals(
                        "먼저 저장한 공지",
                        data.jdbc()
                                .queryForObject(
                                        "select cnt_title from now_cms_cnt where oid='e2eNotice'", String.class));
            } finally {
                if (browser.isAlive()) browser.destroyForcibly();
            }
        }
    }
}
