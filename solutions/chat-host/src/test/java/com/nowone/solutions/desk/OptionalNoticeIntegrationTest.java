package com.nowone.solutions.desk;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.approval.inter.ApprovalService;
import com.nowone.solutions.desk.notice.NoticeAction;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class OptionalNoticeIntegrationTest {
    /** 결재를 소비하는 채팅 앱은 Notice 스타터와 사용자 알림 테이블 없이도 공지 게시 결재를 조립한다. */
    @Test
    void approvalWithoutNoticeStorage() {
        String password = new BCryptPasswordEncoder().encode(UUID.randomUUID().toString());
        try (ConfigurableApplicationContext host = SpringApplication.run(
                DeskApplication.class,
                "--server.address=127.0.0.1",
                "--server.port=0",
                "--spring.datasource.url=jdbc:h2:mem:" + UUID.randomUUID(),
                "--spring.jpa.hibernate.ddl-auto=create",
                "--now.chat.companies[PUBLIC]=a,b",
                "--now.chat.approval.company=PUBLIC",
                "--now.chat.approval.reviewer=b",
                "--solution.access.accounts[0].username=b",
                "--solution.access.accounts[0].password=" + password,
                "--solution.access.accounts[0].role=READER")) {
            assertNotNull(host.getBean(ApprovalService.class));
            assertEquals("DESK_NOTICE", host.getBean(NoticeAction.class).name());
            JdbcTemplate db = new JdbcTemplate(host.getBean(DataSource.class));
            assertEquals(
                    0,
                    db.queryForObject(
                            "select count(*) from information_schema.tables where table_name like 'NOW_NOTICE_%'",
                            Integer.class));
            assertEquals(0, db.queryForObject("select count(*) from now_approval_request", Integer.class));
        }
    }
}
