package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

@EnabledIfEnvironmentVariable(named = "NOW_CODE_BROWSER", matches = "true")
class ShareCodeBrowserTest {

    /** 같은 서버에서 GraphQL과 화면의 변경 의도·충돌을 대조한다. */
    @Test
    void appliesChangesAndKeepsFirstWriter(@TempDir Path directory) throws Exception {
        try (E2eData data = E2eData.start(directory, E2eData.Scenario.BROWSER)) {
            Fixture fixture = new Fixture(data);
            ProcessBuilder runner = new ProcessBuilder("node", "../../tools/verification/test/share-code-changes.cjs");
            runner.environment().put("A2UI_ORIGIN", "http://127.0.0.1:" + data.port());
            runner.environment()
                    .put(
                            "A2UI_TEST_LOGIN",
                            fixture.account(Fixture.Account.ADMIN).login());
            runner.environment().put("A2UI_TEST_PASSWORD", fixture.password(Fixture.Account.ADMIN));
            Path log = directory.resolve("browser.log");
            runner.redirectErrorStream(true).redirectOutput(log.toFile());
            Process browser = runner.start();
            try {
                assertTrue(browser.waitFor(55, TimeUnit.SECONDS), "브라우저 종료 시간 초과");
                assertEquals(0, browser.exitValue(), Files.readString(log));
            } finally {
                if (browser.isAlive()) browser.destroyForcibly();
            }
            var row = data.jdbc()
                    .queryForMap("select code_name,code_note,sort_order from now_share_code where oid='e2eCode'");
            assertEquals("먼저 저장", row.get("code_name"));
            assertNull(row.get("code_note"));
            assertEquals(0L, row.get("sort_order"));
        }
    }
}
