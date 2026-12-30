package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** #323에서만 선택하는 관리자 JAR 복원 시험. */
class RollbackTest {
    /**
     * 같은 회사에서 연구소 6명과 직무 필터 1명의 결과를 기본·이전·기본 순서로 대조한다.
     * 동일한 시험 DB와 원본 문서로 버전 차이를 분리하고 제한 계정의 거부와 기본 구성 복귀까지 확인한다.
     */
    @Test
    void restoreDepartmentUsers(@TempDir Path temp) throws Exception {
        Path root = Path.of("../..").toAbsolutePath().normalize();
        Path output = Files.createTempDirectory(root.resolve("build/323"), "run-");
        String db = "jdbc:h2:file:" + temp.resolve("fixture") + ";NON_KEYWORDS=VALUE;DB_CLOSE_ON_EXIT=FALSE";
        ProcessBuilder browser = new ProcessBuilder(
                        "node",
                        "aiworks/working/2026_12/task_m0_323/restore.cjs",
                        temp.toString(),
                        output.toString(),
                        ProcessHandle.current().info().command().orElseThrow())
                .directory(root.toFile())
                .redirectErrorStream(true)
                .redirectOutput(output.resolve("steps.log").toFile());
        try (E2eData data = E2eData.openJarFixture(temp, db)) {
            Fixture fixture = new Fixture(data);
            for (Fixture.Account account : new Fixture.Account[] {Fixture.Account.ADMIN, Fixture.Account.DENIED}) {
                browser.environment()
                        .put(account.name() + "_LOGIN", fixture.account(account).login());
                browser.environment().put(account.name() + "_PASSWORD", fixture.password(account));
            }
            assertEquals(
                    fixture.account(Fixture.Account.ADMIN).company(),
                    fixture.account(Fixture.Account.DENIED).company());
            browser.environment()
                    .put("TEST_COMPANY", fixture.account(Fixture.Account.ADMIN).company());
            browser.environment().put("TEST_DB", db);
        }
        Process run = browser.start();
        try {
            assertTrue(run.waitFor(10, TimeUnit.MINUTES), "복원 시간 초과");
            assertEquals(0, run.exitValue(), "비식별 결과 확인 " + output);
        } finally {
            if (run.isAlive()) {
                run.descendants().forEach(ProcessHandle::destroyForcibly);
                run.destroyForcibly().waitFor();
            }
        }
    }
}
