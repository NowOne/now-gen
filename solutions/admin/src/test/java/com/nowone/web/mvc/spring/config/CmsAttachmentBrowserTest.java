package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.web.mvc.upload.controller.DefaultFileUploadController;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;

@EnabledIfEnvironmentVariable(named = "NOW_CMS_ATTACHMENT_BROWSER", matches = "true")
class CmsAttachmentBrowserTest {

    /** 모듈을 뺀 경우에도 대역 없이 실제 서버에서 등록과 재조회가 성공해야 한다. */
    @Test
    void savesWhenFileEndpointIsAbsent(@TempDir Path directory) throws Exception {
        verifyForm(directory, false);
    }

    /** 모듈을 넣으면 저장과 함께 첨부가 확정되고 로그인한 작성자가 원본을 다시 읽을 수 있다. */
    @Test
    void savesAndDownloadsWhenFileEndpointIsPresent(@TempDir Path directory) throws Exception {
        verifyForm(directory, true);
    }

    private void verifyForm(Path directory, boolean enabled) throws Exception {
        try (E2eData data = E2eData.cmsAttachments(directory, enabled)) {
            if (enabled) assertNotNull(data.bean(DefaultFileUploadController.class));
            else assertThrows(NoSuchBeanDefinitionException.class, () -> data.bean(DefaultFileUploadController.class));
            Fixture fixture = new Fixture(data);
            ProcessBuilder runner = new ProcessBuilder("node", "../../tools/verification/test/cms-attachments.cjs");
            runner.environment().put("A2UI_ORIGIN", "http://127.0.0.1:" + data.port());
            runner.environment()
                    .put(
                            "A2UI_TEST_LOGIN",
                            fixture.account(Fixture.Account.ADMIN).login());
            runner.environment().put("A2UI_TEST_PASSWORD", fixture.password(Fixture.Account.ADMIN));
            runner.environment().put("A2UI_FILES", Boolean.toString(enabled));
            Path log = directory.resolve("browser.log");
            runner.redirectErrorStream(true).redirectOutput(log.toFile());
            Process browser = runner.start();
            try {
                assertTrue(browser.waitFor(55, TimeUnit.SECONDS), "브라우저 종료 시간 초과");
                assertEquals(0, browser.exitValue(), Files.readString(log));
            } finally {
                if (browser.isAlive()) browser.destroyForcibly();
            }
            String oid =
                    data.jdbc().queryForObject("select oid from now_cms_cnt where cnt_title='모듈 선택 시험'", String.class);
            assertNotNull(oid);
            assertEquals(
                    1,
                    data.jdbc()
                            .queryForObject(
                                    "select count(*) from now_cms_cnt_rev where cnt_oid=?", Integer.class, oid));
            assertEquals(
                    enabled ? 1 : 0,
                    data.jdbc()
                            .queryForObject(
                                    "select count(*) from now_flm_attach where biz_oid=? and biz_type='CMS'",
                                    Integer.class,
                                    oid));
        }
    }
}
