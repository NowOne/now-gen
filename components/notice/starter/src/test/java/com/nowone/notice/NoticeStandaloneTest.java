package com.nowone.notice;

import static org.assertj.core.api.Assertions.*;

import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.service.NoticeAudience;
import com.nowone.cm.service.NoticeCenter;
import com.nowone.cm.service.NoticeTemplates;
import com.nowone.notice.persistence.NoticeRepository;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

class NoticeStandaloneTest {
    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    static class Host {}

    private boolean installSchema;
    private final JdbcDataSource source = new JdbcDataSource();
    private final ApplicationContextRunner host = new ApplicationContextRunner()
            .withUserConfiguration(Host.class)
            .withBean(DataSource.class, () -> {
                source.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
                if (installSchema)
                    new ResourceDatabasePopulator(
                                    new ClassPathResource("db/notice/notice.sql"),
                                    new ClassPathResource("db/notice/lock-rows.sql"))
                            .execute(source);

                return source;
            })
            .withPropertyValues("spring.jpa.hibernate.ddl-auto=none");

    /** 프로필을 켜지 않은 앱에서는 수신자 빈과 알림 테이블이 없어도 기동한다. */
    @Test
    void optionalInstallation() {
        host.run(context -> assertThat(context).hasNotFailed().doesNotHaveBean(NoticeCenter.class));
    }

    /** 회사 매핑이 비어 있으면 다른 회사의 기본 스키마를 추정하는 대신 기동을 거절한다. */
    @Test
    void rejectsUnscopedWorker() {
        host.withInitializer(ctx -> ctx.getEnvironment().setActiveProfiles("notice-jpa"))
                .withPropertyValues("now.notice.worker.enabled=true")
                .withBean(NoticeAudience.class, () -> (company, user, event) -> true)
                .run(context ->
                        assertThat(context).getFailure().hasRootCauseInstanceOf(IllegalArgumentException.class));
    }

    /** 수신 자격을 판정할 호스트 빈이 빠지면 전체 사용자에게 허용하지 않고 구성을 거부한다. */
    @Test
    void requiresAudience() {
        host.withInitializer(ctx -> ctx.getEnvironment().setActiveProfiles("notice-jpa"))
                .run(context -> assertThat(context).getFailure().hasMessageContaining("NoticeAudience"));
    }

    /** 호스트가 저장소를 지정하면 기본 JPA 빈이 중복되지 않고 주입한 구현을 통해 조회한다. */
    @Test
    void hostCanReplaceStorage() {
        NoticeRepository repository = Mockito.mock(NoticeRepository.class);
        host.withInitializer(ctx -> ctx.getEnvironment().setActiveProfiles("notice-jpa"))
                .withBean(NoticeRepository.class, () -> repository)
                .withBean(NoticeAudience.class, () -> (company, user, event) -> true)
                .run(context -> {
                    assertThat(context).hasNotFailed().hasSingleBean(NoticeRepository.class);
                    context.getBean(NoticeCenter.class).inbox("corp", "person", 10);
                    Mockito.verify(repository).inbox("corp", "person", 10);
                });
    }

    /** 업무 모듈 없이 예약 시각을 넘기고 조회 없이 발송한 뒤 기본 양식 서비스와 회사 격리를 확인한다. */
    @Test
    void deliversWithoutHostActivity() {
        installSchema = true;
        CountDownLatch checked = new CountDownLatch(1);
        host.withInitializer(ctx -> ctx.getEnvironment().setActiveProfiles("notice-jpa"))
                .withPropertyValues(
                        "now.notice.worker.enabled=true",
                        "now.notice.worker.tenants.corp=tenant_a",
                        "now.notice.worker.delay=1s")
                .withBean(NoticeAudience.class, () -> (company, user, event) -> {
                    if (CmScopedHelper.ctx() != null
                            && company.equals(CmScopedHelper.ctx().getCompOid())
                            && "tenant_a".equals(CmScopedHelper.ctx().getSchemaId())) checked.countDown();
                    return "corp".equals(company) && "person".equals(user);
                })
                .run(context -> {
                    assertThat(context)
                            .hasNotFailed()
                            .hasSingleBean(NoticeCenter.class)
                            .hasSingleBean(NoticeTemplates.class);

                    NoticeCenter center = context.getBean(NoticeCenter.class);
                    JdbcTemplate db = new JdbcTemplate(source);
                    long due = System.currentTimeMillis() + 250;
                    center.enqueue(
                            new NoticeCenter.Message("corp", "evt", NoticeCenter.Level.NORMAL, "제목", "본문", due),
                            List.of("person"));
                    assertThat(checked.await(8, TimeUnit.SECONDS)).isTrue();
                    String state = db.queryForObject("select state from now_notice_outbox for update", String.class);
                    assertThat(state).isEqualTo("DELIVERED");
                    assertThat(center.inbox("corp", "person", 1)).hasSize(1);
                    assertThat(center.inbox("other", "person", 1)).isEmpty();
                    assertThat(CmScopedHelper.ctx()).isNull();
                });
    }

    /** 수신함에 접속하지 않아도 회사 작업자가 상급자 알림을 등록하고 발송한다. */
    @Test
    void reportsWithoutInbox() {
        installSchema = true;
        CountDownLatch delivered = new CountDownLatch(1);
        host.withInitializer(ctx -> ctx.getEnvironment().setActiveProfiles("notice-jpa"))
                .withPropertyValues(
                        "now.notice.worker.enabled=true",
                        "now.notice.worker.tenants.corp=tenant_a",
                        "now.notice.worker.delay=1s")
                .withBean(NoticeAudience.class, () -> new NoticeAudience() {
                    @Override
                    public boolean eligible(String company, String user, String event) {
                        return true;
                    }

                    @Override
                    public java.util.Optional<String> supervisor(String company, String user, String event) {
                        return java.util.Optional.of("boss");
                    }
                })
                .withInitializer(ctx -> ctx.addApplicationListener(event -> {
                    if (event instanceof org.springframework.context.PayloadApplicationEvent<?> payload
                            && payload.getPayload() instanceof NoticeCenter.Delivered notice
                            && "boss".equals(notice.recipient())) delivered.countDown();
                }))
                .run(context -> {
                    NoticeCenter center = context.getBean(NoticeCenter.class);
                    center.enqueue(
                            new NoticeCenter.Message("corp", "evt", NoticeCenter.Level.NORMAL, "제목", "본문", 0)
                                    .requiringConfirmation(1L),
                            List.of("user"));
                    assertThat(delivered.await(8, TimeUnit.SECONDS)).isTrue();
                    assertThat(center.inbox("corp", "boss", 10)).hasSize(1);
                    assertThat(center.inbox("corp", "user", 1)
                                    .getFirst()
                                    .receipt()
                                    .escalatedAt())
                            .isNotNull();
                });
    }
}
