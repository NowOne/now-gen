package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

@EnabledIfEnvironmentVariable(named = "NOW_TEST_MODE", matches = "hr|cms|visual|perf")
class NowBrowserTest {
    /** 선택한 시나리오에 실행 전용 계정과 포트를 전달한다. 자격 증명은 인자와 로그에 남기지 않는다. */
    @Test
    void checksAdminScenario(@TempDir Path directory) throws Exception {
        try (E2eData data =
                E2eData.start(directory, E2eData.Scenario.HR, E2eData.Scenario.SHARE, E2eData.Scenario.DRAFT)) {
            Fixture fixture = new Fixture(data);
            if ("perf".equals(System.getenv("NOW_TEST_MODE"))) {
                for (int i = 0; i < 12; i++) fixture.user().build();
                assertEquals(20, data.jdbc().queryForObject("select count(*) from now_hr_user", Integer.class));
            }
            ProcessBuilder builder = new ProcessBuilder("node", "../../tools/verification/test/browser.cjs");
            builder.environment().put("A2UI_ORIGIN", "http://127.0.0.1:" + data.port());
            builder.environment()
                    .put(
                            "A2UI_TEST_LOGIN",
                            fixture.account(Fixture.Account.ADMIN).login());
            builder.environment().put("A2UI_TEST_PASSWORD", fixture.password(Fixture.Account.ADMIN));
            builder.redirectOutput(ProcessBuilder.Redirect.DISCARD);
            builder.redirectError(ProcessBuilder.Redirect.DISCARD);
            Process test = builder.start();
            try {
                assertTrue(test.waitFor(3, TimeUnit.MINUTES), "브라우저 실행 시간 초과");
                assertEquals(0, test.exitValue(), "실행 폴더의 trace.json 확인");
            } finally {
                test.destroyForcibly();
            }
        }
    }
}
