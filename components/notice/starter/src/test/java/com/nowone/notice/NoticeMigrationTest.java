package com.nowone.notice;

import static org.junit.jupiter.api.Assertions.*;

import java.util.UUID;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

class NoticeMigrationTest {
    /** 기존 전달 행에 발송 시각이 있어도 확인 기한을 추정하지 않으며 기존 본문과 전달 상태를 보존한다. */
    @Test
    void existingRowsDoNotRequireAcknowledgement() {
        JdbcDataSource source = new JdbcDataSource();
        source.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        JdbcTemplate db = new JdbcTemplate(source);
        new ResourceDatabasePopulator(new ClassPathResource("legacy-notice.sql")).execute(source);
        db.update("insert into now_notice_outbox values('A','old','u','NORMAL','제목','원문',1,1,1,'DELIVERED',2)");
        db.update("insert into now_notice_attempt values('A','old','u',1,2,'DELIVERED')");
        db.update("insert into now_notice_muted values('A','u','OPTIONAL')");
        db.update("insert into now_notice_template values('A','event','ko','inbox',3,'제목','본문')");
        new ResourceDatabasePopulator(
                        new ClassPathResource("db/notice/h2-prepare-068.sql"),
                        new ClassPathResource("db/notice/notice.sql"),
                        new ClassPathResource("db/notice/lock-rows.sql"),
                        new ClassPathResource("db/notice/h2-copy-068.sql"))
                .execute(source);
        try (NoticeJpaFixture migrated = new NoticeJpaFixture(source)) {
            assertEquals("원문", migrated.repository.inbox("A", "u", 1).getFirst().body());
            assertTrue(migrated.repository.muted("A", "u", com.nowone.cm.service.NoticeCenter.Level.OPTIONAL));
            assertEquals(
                    3,
                    migrated.templates.latest(
                            "A", new com.nowone.cm.service.NoticeTemplates.Key("event", "ko", "inbox")));
            assertTrue(migrated.repository.overdue("A", Long.MAX_VALUE, "", 10).isEmpty());
        }
        assertEquals(
                1,
                db.queryForObject(
                        "select count(oid) from now_notice_attempt where attempt_no=1 and state='DELIVERED'",
                        Integer.class));
        assertThrows(
                org.springframework.dao.DuplicateKeyException.class,
                () -> db.update("insert into now_notice_muted values('another','A','u','OPTIONAL')"));
        assertEquals(1, db.queryForObject("""
            select count(*) from now_notice_outbox where state='DELIVERED' and body='원문' and due_at=1 and delivered_at=2
              and ack_required=false and read_at is null and ack_due_at is null and ack_at is null and escalated_at is null
            """, Integer.class));
    }
}
