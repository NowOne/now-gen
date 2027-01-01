package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.action.CmDataMap;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.util.ClrUtil;
import com.nowone.common.action.PasswordGenCmAction;
import com.nowone.common.inter.PasswordInterService;
import com.nowone.share.cmm.dto.ShareServerKey;
import com.nowone.share.service.ShareServerKeyService;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 관리자 E2E의 실행 단위. 서버와 전용 H2 연결의 생명주기를 함께 관리한다. */
final class E2eData implements AutoCloseable {
    // 같은 테스트 클래스패스에 있는 별도 모의 서버 설정은 로드하지 않는다.
    @EnableAutoConfiguration
    @ComponentScan(
            basePackages = "com.nowone",
            excludeFilters =
                    @ComponentScan.Filter(
                            type = FilterType.REGEX,
                            pattern = {"com[.]nowone[.]NowAdminMvcServerApplication", ".*Test.*"}))
    static class E2eTestApplication {
        @org.springframework.context.annotation.Bean
        @org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
                name = "now.approval.browser",
                havingValue = "true")
        ApprovalBrowserTestAction approvalBrowserTestAction(JdbcTemplate jdbcTemplate) {
            return new ApprovalBrowserTestAction(jdbcTemplate);
        }

        @org.springframework.context.annotation.Bean
        @org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
                name = "now.cms.boundary",
                havingValue = "true")
        CmsBoundaryBrowserTest.Sessions sessions() {
            return new CmsBoundaryBrowserTest.Sessions();
        }
    }

    enum Scenario {
        HR("hr/department.sql"),
        HR_STATUS("hr/user-status.sql"),
        LOCKED("login/locked-account.sql"),
        EXPIRED("login/expired-account.sql"),
        SHARE("share/common-code.sql"),
        CMS("cms/content.sql"),
        DRAFT("cms/draft.sql"),
        TENANT("tenant/companies.sql"),
        BROWSER("a2ui/menu.sql", "a2ui/file.sql");

        private final List<String> scripts;

        Scenario(String... scripts) {
            this.scripts = List.of(scripts);
        }
    }

    private final Connection owner;
    private ConfigurableApplicationContext context;

    private E2eData(Connection owner) {
        this.owner = owner;
    }

    /** 데모 목록을 통째로 대체한다. 열거 순서로 의존성을 정렬하고 중복 요청은 한 번만 실행한다. */
    private static String locations(Scenario... requested) {
        EnumSet<Scenario> selected = EnumSet.noneOf(Scenario.class);
        selected.addAll(List.of(requested));
        if (selected.contains(Scenario.BROWSER)) {
            selected.addAll(EnumSet.of(Scenario.HR, Scenario.SHARE, Scenario.DRAFT));
        }
        if (selected.contains(Scenario.HR_STATUS)) selected.add(Scenario.HR);
        if (selected.contains(Scenario.DRAFT)) selected.add(Scenario.CMS);
        List<String> files = new ArrayList<>(List.of(
                "classpath:/sql/h2/base/share.sql",
                "classpath:/sql/h2/base/login.sql",
                "classpath:/e2e/common/company.sql",
                "classpath:/e2e/common/client.sql",
                "classpath:/e2e/common/account.sql",
                "classpath:/sql/h2/base/am.sql",
                "classpath:/sql/h2/optional/admin-menu.sql",
                "classpath:/e2e/common/permission.sql"));
        for (Scenario scenario : selected) {
            if (scenario == Scenario.BROWSER) files.add("classpath:/sql/h2/init-flm-data.sql");
            for (String script : scenario.scripts) files.add("classpath:/e2e/" + script);
        }
        return String.join(",", files);
    }

    /** 호출자가 try-with-resources로 닫는다. 외부 URL이나 임의의 SQL 경로를 입력받지 않는다. */
    static E2eData start(Path directory, Scenario... requested) throws SQLException {
        return open(directory, List.of("--spring.sql.init.data-locations=" + locations(requested)));
    }

    /** 업로드 경로와 DB를 테스트별로 분리하고 실제 파일 HTTP 인가를 사용한다. */
    static E2eData browserWithFiles(Path directory) throws SQLException {
        return open(
                directory,
                List.of(
                        "--now.approval.browser=true",
                        "--file.upload.path=" + directory.resolve("uploads"),
                        "--spring.sql.init.data-locations=" + locations(Scenario.BROWSER)));
    }

    /** 파일 HTTP 모듈 유무만 달리해 같은 CMS 편집을 실행한다. */
    static E2eData cmsAttachments(Path directory, boolean enabled) throws SQLException {
        return open(
                directory,
                List.of(
                        "--spring.profiles.group.test=" + (enabled ? "test-db,http-upload" : "test-db"),
                        "--file.upload.path=" + directory.resolve("uploads"),
                        "--spring.sql.init.data-locations=" + locations(Scenario.BROWSER)));
    }

    /** 단일 사이트의 회사와 공개 게시판을 서버 설정으로 고정한다. */
    static E2eData cmsSite(Path directory) throws SQLException {
        return open(
                directory,
                List.of(
                        "--now.cms.site.company=corpcompany0001",
                        "--now.cms.site.notices=notice",
                        "--now.cms.site.news=news",
                        "--now.cms.site.faq=faq",
                        "--spring.sql.init.data-locations=" + locations(Scenario.BROWSER)
                                + ",classpath:/e2e/cms/site.sql"));
    }

    /** 독립 설치에서만 사용한다. 시험 DB를 초기화하고 서버 실행 전에 연결을 닫는다. */
    static E2eData cmsInstall(Path directory, String url) throws SQLException {
        return open(
                directory,
                url,
                List.of("--spring.sql.init.data-locations=" + locations(Scenario.BROWSER)
                        + ",classpath:/e2e/cms/site.sql"));
    }

    /** 공개 사이트와 파일 업로드를 함께 구성한다. */
    static E2eData cmsMedia(Path directory) throws SQLException {
        return open(
                directory,
                List.of(
                        "--spring.profiles.group.test=test-db,http-upload",
                        "--file.upload.path=" + directory.resolve("uploads"),
                        "--now.cms.site.company=corpcompany0001",
                        "--now.cms.site.notices=notice",
                        "--now.cms.site.news=news",
                        "--now.cms.site.faq=faq",
                        "--spring.sql.init.data-locations=" + locations(Scenario.BROWSER)
                                + ",classpath:/e2e/cms/site.sql"));
    }

    /** 예약을 실제 시각에 처리하는 동안 같은 시험 회사의 공개 주소로 공개본을 확인한다. */
    static E2eData cmsPublicationSite(Path directory) throws SQLException {
        return open(
                directory,
                List.of(
                        "--spring.datasource.hikari.connection-init-sql=CREATE SCHEMA IF NOT EXISTS \"corpcompany0001\"; SET SCHEMA \"corpcompany0001\"",
                        "--now.cms.pub-event.worker.enabled=true",
                        "--now.cms.pub-event.worker.comp-oids=corpcompany0001",
                        "--now.cms.pub-event.worker.fixed-delay=1000",
                        "--now.cms.site.company=corpcompany0001",
                        "--now.cms.site.notices=notice",
                        "--spring.sql.init.data-locations=" + locations(Scenario.BROWSER)
                                + ",classpath:/e2e/cms/site.sql"));
    }

    /** 시험 회사의 발행 워커만 켜고 관리자 CMS 메뉴와 공개본, 수정본을 함께 준비한다. */
    static E2eData cmsPublication(Path directory) throws SQLException {
        return open(
                directory,
                List.of(
                        "--spring.datasource.hikari.connection-init-sql=CREATE SCHEMA IF NOT EXISTS \"corpcompany0001\"; SET SCHEMA \"corpcompany0001\"",
                        "--now.cms.pub-event.worker.enabled=true",
                        "--now.cms.pub-event.worker.comp-oids=corpcompany0001",
                        "--now.cms.pub-event.worker.fixed-delay=1000",
                        "--spring.sql.init.data-locations=" + locations(Scenario.BROWSER)));
    }

    /** 저장 범위를 두 필드와 지정한 CMS 화면으로 제한한다. */
    static E2eData cmsDrafts(Path directory) throws SQLException {
        String policy = """
                {"cms-content":{"model":"CmsContent","schema":"1","fields":["cntTitle","cntBody"],"autoSeconds":2}}
                """.strip();
        return open(
                directory,
                List.of(
                        "--ssx.web.drafts=" + policy,
                        "--spring.sql.init.data-locations=" + locations(Scenario.BROWSER)));
    }

    /** 회사별 인사 데이터와 선택 알림을 한 H2에 조립한다. */
    static E2eData notices(Path directory) throws SQLException {
        return open(
                directory,
                List.of(
                        "--spring.profiles.include=notice-jdbc",
                        "--spring.sql.init.data-locations=" + locations(Scenario.HR, Scenario.SHARE, Scenario.CMS)
                                + ",classpath:/db/notice/notice.sql"));
    }

    /** 로컬 데모 구성을 검사할 때도 기존 DB에 연결하지 않는다. */
    static E2eData demo(Path directory) throws SQLException {
        return open(directory, List.of());
    }

    private static E2eData open(Path directory, List<String> init) throws SQLException {
        String db = "jdbc:h2:mem:e2e_" + UUID.randomUUID();
        return open(directory, db + ";DB_CLOSE_DELAY=0;DB_CLOSE_ON_EXIT=FALSE;NON_KEYWORDS=VALUE", init);
    }

    /** 실행 JAR가 별도 JVM에서 열 수 있도록 임시 파일 H2에 HR 데이터를 준비한다. */
    static E2eData openJarFixture(Path directory, String url) throws SQLException {
        return open(directory, url, List.of("--spring.sql.init.data-locations=" + locations(Scenario.HR)));
    }

    private static E2eData open(Path directory, String url, List<String> init) throws SQLException {
        return open(directory, url, init, !init.isEmpty());
    }

    /** 복구한 파일 DB는 원래 회사 키와 접근 정책까지 그대로 검증하므로 초기화와 계정 준비를 생략한다. */
    static E2eData cmsSnapshot(Path directory, boolean restored) throws SQLException {
        String url = "jdbc:h2:file:" + directory.resolve("cms") + ";NON_KEYWORDS=VALUE;DB_CLOSE_ON_EXIT=FALSE";
        List<String> args = new ArrayList<>(List.of(
                "--spring.profiles.group.test=test-db,http-upload",
                "--file.upload.path=" + directory.resolve("uploads"),
                "--now.cms.site.company=corpcompany0001",
                "--now.cms.site.notices=notice"));
        if (restored) {
            args.add("--spring.sql.init.mode=never");
            args.add("--spring.jpa.hibernate.ddl-auto=none");
            args.add("--spring.jpa.properties.hibernate.hbm2ddl.auto=none");
            url += ";IFEXISTS=TRUE";
        } else {
            args.add(
                    "--spring.sql.init.data-locations=" + locations(Scenario.BROWSER) + ",classpath:/e2e/cms/site.sql");
        }
        return open(directory, url, args, !restored);
    }

    private static E2eData open(Path directory, String url, List<String> init, boolean seed) throws SQLException {
        List<String> args = arguments(directory, url);
        args.addAll(init);
        E2eData data = new E2eData(DriverManager.getConnection(url, "sa", ""));
        try {
            data.context = SpringApplication.run(E2eTestApplication.class, args.toArray(String[]::new));
            try (Connection connection = data.context.getBean(DataSource.class).getConnection()) {
                assertEquals(url.split(";", 2)[0], connection.getMetaData().getURL());
            }
            if (seed) data.prepare();
            return data;
        } catch (SQLException | RuntimeException | Error failure) {
            try (data) {
                throw failure;
            }
        }
    }

    /** 같은 H2에 두 번째 앱만 연결한다. 기존 원장과 업무 테이블을 초기화하지 않는다. */
    ConfigurableApplicationContext secondClient(Path directory) throws SQLException {
        List<String> args = arguments(directory, url() + ";NON_KEYWORDS=VALUE");
        args.add("--spring.jpa.hibernate.ddl-auto=none");
        args.add("--spring.jpa.properties.hibernate.hbm2ddl.auto=none");
        args.add("--spring.sql.init.mode=never");
        args.add("--ssx.default.client.oid=clientExtra");
        args.add("--ssx.client.rules[clientExtra].theme=dark");
        args.add("--ssx.client.rules[clientExtra].layout=compact");
        return SpringApplication.run(E2eTestApplication.class, args.toArray(String[]::new));
    }

    private static List<String> arguments(Path directory, String url) {
        return new ArrayList<>(List.of(
                "--spring.profiles.active=test",
                "--server.port=0",
                "--server.address=127.0.0.1",
                "--now.a2ui.directory=" + directory,
                "--ssx.client.menu.client0001.E2E_Aclient0001=PUBLIC",
                "--ssx.client.menu.client0001.E2E_Bclient0001=PUBLIC",
                "--ssx.client.menu.clientExtra.E2E_AclientExtra=PUBLIC",
                "--ssx.client.menu.clientExtra.E2E_BclientExtra=PUBLIC",
                "--ssx.client.menu.client0001.migrated=PUBLIC",
                "--ssx.client.menu.client0001.inherited=INHERIT",
                "--ssx.client.menu.client0001.hidden=HIDDEN",
                "--spring.datasource.url=" + url,
                "--spring.datasource.hikari.jdbc-url=" + url,
                "--spring.datasource.username=sa",
                "--spring.datasource.password=",
                "--logging.level.root=WARN",
                "--logging.level.org.springframework.graphql=WARN"));
    }

    <T> T bean(Class<T> type) {
        return context.getBean(type);
    }

    JdbcTemplate jdbc() {
        return new JdbcTemplate(context.getBean(DataSource.class));
    }

    String url() throws SQLException {
        return owner.getMetaData().getURL();
    }

    String port() {
        return context.getEnvironment().getRequiredProperty("local.server.port");
    }

    /** Hikari가 정리한 뒤 이 실행에서 생성한 H2 연결로만 종료한다. */
    @Override
    public void close() throws SQLException {
        try (owner;
                Statement statement = owner.createStatement()) {
            try {
                if (context != null) context.close();
            } finally {
                statement.execute("SHUTDOWN");
            }
        }
    }

    private void prepare() {
        JdbcTemplate jdbc = jdbc();
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from now_login_user_info where oid='sysuseroid' and login_status='ACTIVE'",
                        Integer.class));
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from now_ct_client where oid='client0001' and item_status='ENABLED'",
                        Integer.class));
        ShareServerKeyService keys = context.getBean(ShareServerKeyService.class);
        ScopedValue.where(CmScopedHelper.CTX, fixture("corpcompany0001")).run(() -> {
            for (String type : List.of("ENCRYPT", "SIGN")) {
                ShareServerKey.DTO key = keys.add(ShareServerKey.DTO
                        .builder()
                        .keyType(type)
                        .expired("N")
                        .expiredTime(0L)
                        .insertUser("sysuseroid")
                        .updateUser("sysuseroid")
                        .build());
                assertTrue(keys.enable(key.getOid(), "sysuseroid").isUse());
            }
        });
    }

    private static CmRequestContext fixture(String company) {
        return new CmRequestContext("a2ui-e2e", "fixture", company, CmConst.Tenant.NO_SCHEMA);
    }

    /** 테스트 프로세스에서만 사용할 비밀번호를 서비스로 설정하고 실제 일치 여부를 확인한다. */
    String password(String company, String account) {
        PasswordInterService passwords = context.getBean(PasswordInterService.class);
        String secret = testPassword();
        ScopedValue.where(CmScopedHelper.CTX, fixture(company)).run(() -> {
            char[] initial = bean(PasswordGenCmAction.class)
                    .perform(CmDataMap.builder()
                            .attr("type", "random")
                            .attr("oid", account)
                            .build());
            try {
                TransactionTemplate transaction = new TransactionTemplate(bean(PlatformTransactionManager.class));
                transaction.executeWithoutResult(
                        status -> passwords.initPassword(account, initial, "sysuseroid", false));
                transaction.executeWithoutResult(
                        status -> passwords.changePassword(account, initial, secret.toCharArray()));
                char[] verification = secret.toCharArray();
                try {
                    assertTrue(passwords.checkPassword(account, verification));
                } finally {
                    ClrUtil.clear(verification);
                }
            } finally {
                ClrUtil.clear(initial);
            }
        });
        return secret;
    }

    /** 임의 UUID의 반복 문자가 비밀번호 정책에 걸리지 않도록 테스트마다 다른 문자 종류를 교대로 생성한다. */
    private static String testPassword() {
        SecureRandom random = new SecureRandom();
        StringBuilder secret = new StringBuilder();
        for (int i = 0; i < 5; i++) {
            secret.append((char) ('a' + random.nextInt(26)))
                    .append((char) ('0' + random.nextInt(10)))
                    .append((char) ('A' + random.nextInt(26)));
        }
        return secret.append('!').toString();
    }
}
