package com.nowone.notice;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.service.NoticeCenter;
import com.nowone.notice.service.DefaultNoticeCenter;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.support.TransactionTemplate;

class JpaNoticeProcessTest {
    private static final String TRACE = "business-commit-21";
    private static final long DUE = 4102444800000L;

    /** 세 번 독립적으로 기동해 커밋 직후 중단, 복구 전달, 재전달 방지를 확인한다. */
    @Test
    void resumesAfterProcessExit(@TempDir Path directory) throws Exception {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        String path = System.getProperty("notice.classpath", System.getProperty("java.class.path"));
        for (String action : List.of("commit", "recover", "repeat")) {
            Process child = new ProcessBuilder(
                            java,
                            "-Xmx96m",
                            "-cp",
                            path,
                            JpaNoticeProcessTest.class.getName(),
                            directory.resolve("outbox").toAbsolutePath().toString(),
                            action)
                    .inheritIO()
                    .start();
            try {
                assertTrue(child.waitFor(30, TimeUnit.SECONDS), action);
                assertEquals(0, child.exitValue(), action);
            } finally {
                if (child.isAlive()) child.destroyForcibly();
            }
        }
    }

    /** DB 파일만 공유한다. 프로세스 메모리나 외부 브로커를 사용하지 않는다. */
    public static void main(String[] args) {
        JdbcDataSource source = new JdbcDataSource();
        source.setURL("jdbc:h2:file:" + args[0] + ";DB_CLOSE_ON_EXIT=FALSE");
        JdbcTemplate db = new JdbcTemplate(source);
        if ("commit".equals(args[1]))
            new ResourceDatabasePopulator(
                            new ClassPathResource("db/notice/notice.sql"),
                            new ClassPathResource("db/notice/lock-rows.sql"))
                    .execute(source);
        try (NoticeJpaFixture fixture = new NoticeJpaFixture(source)) {
            List<Object> signals = new ArrayList<>();
            NoticeCenter notices = new DefaultNoticeCenter(
                    fixture.repository,
                    fixture.manager,
                    (company, user, id) -> TRACE.equals(id),
                    signals::add,
                    List.of());
            if ("commit".equals(args[1])) {

                db.execute("create table work_item(trace_id varchar(128) primary key)");
                new TransactionTemplate(fixture.manager).executeWithoutResult(tx -> {
                    db.update("insert into work_item values (?)", TRACE);
                    notices.enqueue(
                            new NoticeCenter.Message("corp", TRACE, NoticeCenter.Level.NORMAL, "제목", "", DUE),
                            List.of("user"));
                    assertTrue(signals.isEmpty());
                });
                assertEquals("PENDING", db.queryForObject("select state from now_notice_outbox", String.class));
                assertTrue(signals.isEmpty());
                return;
            }
            assertEquals(
                    TRACE,
                    db.queryForObject(
                            "select trace_id from work_item join now_notice_outbox on trace_id=event_id",
                            String.class));
            assertEquals(0, notices.deliverDue("corp", DUE - 1, 10));
            boolean recover = "recover".equals(args[1]);
            assertEquals(recover ? 1 : 0, notices.deliverDue("corp", DUE, 10));
            assertEquals(recover ? List.of(new NoticeCenter.Delivered("corp", "user", TRACE)) : List.of(), signals);
            assertEquals(
                    List.of(TRACE),
                    notices.inbox("corp", "user", 10).stream()
                            .map(NoticeCenter.Message::eventId)
                            .toList());
            assertEquals(
                    List.of(TRACE),
                    db.queryForList("select event_id from now_notice_attempt where state='DELIVERED'", String.class));
        }
    }
}
