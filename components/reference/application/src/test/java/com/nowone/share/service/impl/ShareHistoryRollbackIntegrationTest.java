package com.nowone.share.service.impl;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.retention.RetentionPolicy;
import com.nowone.cm.data.retention.RetentionPolicy.Action;
import com.nowone.cm.data.retention.RetentionPolicy.Hold;
import com.nowone.cm.data.retention.RetentionPolicy.Target;
import com.nowone.cm.util.ShaUtil;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.cmm.util.ShareHistoryChecksum;
import com.nowone.share.persistence.jpa.ShareHistoryJPAdapterRepository;
import com.nowone.share.persistence.jpa.entity.ShareHistoryEntity;
import com.nowone.share.persistence.jpa.repository.ShareHistoryJPARepository;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.persistenceunit.PersistenceManagedTypes;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;

class ShareHistoryRollbackIntegrationTest {

    /** 요청이 있는 롤백 한 건과 요청 없는 두 건에서 건당 한 번만 채번하고 저장된 요청 키와 해시를 검증한다. */
    @Test
    void rollbackPersistsDistinctRequestKeysAndChecksums() {
        String url = "jdbc:h2:mem:rollback_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
        DriverManagerDataSource dataSource = new DriverManagerDataSource(url, "sa", "");
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        LocalContainerEntityManagerFactoryBean factory = new LocalContainerEntityManagerFactoryBean();
        factory.setDataSource(dataSource);
        factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
        factory.setManagedTypes(PersistenceManagedTypes.of(ShareHistoryEntity.class.getName()));
        List<String> versionQueries = new ArrayList<>();
        StatementInspector inspector = sql -> {
            String query = sql.toLowerCase(Locale.ROOT);
            if (query.contains("max(") && query.contains("target_version")) {
                versionQueries.add(sql);
            }
            return sql;
        };
        factory.setJpaPropertyMap(Map.of(
                "hibernate.hbm2ddl.auto", "create-drop", "hibernate.session_factory.statement_inspector", inspector));
        factory.afterPropertiesSet();
        try (EntityManager em = factory.getObject().createEntityManager()) {
            jdbc.execute("ALTER TABLE now_share_history ADD CONSTRAINT uk_share_history_request_seq "
                    + "UNIQUE (request_id, request_seq)");
            IdGenerator ids = () -> UUID.randomUUID().toString();
            ShareHistoryJPARepository jpa = new JpaRepositoryFactory(em).getRepository(ShareHistoryJPARepository.class);
            ShareHistoryJPAdapterRepository repository =
                    new ShareHistoryJPAdapterRepository(jpa, em, new ModelMapper(), ids);
            DefaultShareHistoryService service = new DefaultShareHistoryService(ids, repository, event -> {});
            em.getTransaction().begin();
            CmRequestContext context = new CmRequestContext("request", "session", "company");
            Map<String, String> checksums = new HashMap<>();
            for (String key : new String[] {"A", "B", "C"}) {
                ShareHistory.DTO original = ShareHistory.DTO
                        .builder()
                        .oid(key)
                        .sessionId("session")
                        .requestId(context.getRequestId())
                        .requestSeq(context.nextRequestSeq())
                        .actionType("EDIT")
                        .targetType("HrUser")
                        .targetOid(key)
                        .eventTime(123L)
                        .histBefore("{\"oid\":\"" + key + "\",\"userId\":\"old\"}")
                        .histAfter("{\"oid\":\"" + key + "\",\"userId\":\"new\"}")
                        .build();
                String checksum = ShareHistoryChecksum.calculate(original);
                checksums.put(key, checksum);
                repository.add(original.toBuilder().histChecksum(checksum).build());
            }
            em.flush();
            em.clear();
            assertEquals(3, versionQueries.size(), "원본 이력 3건의 버전 조회 횟수");
            ScopedValue.where(CmScopedHelper.CTX, context).run(() -> {
                RetentionPolicy policy = new RetentionPolicy(
                        "company",
                        "ShareHistory",
                        Duration.ofMillis(2000),
                        Action.DESTROY,
                        List.of(new Hold("A", 2123, 2200L)));
                assertTrue(service.previewRetention("B", policy, 2122).isEmpty());
                assertEquals(Optional.of(new Target("B", Action.DESTROY)), service.previewRetention("B", policy, 2123));
                assertTrue(service.previewRetention("A", policy, 2123).isEmpty());
                assertEquals(Optional.of(new Target("A", Action.DESTROY)), service.previewRetention("A", policy, 2200));
            });
            em.flush();
            em.clear();
            assertEquals(3, jpa.count());
            versionQueries.clear();
            ScopedValue.where(CmScopedHelper.CTX, context).run(() -> service.rollback("A", "취소"));
            service.rollback("B", "취소");
            service.rollback("C", "취소");
            em.getTransaction().commit();
            em.clear();

            assertEquals(3, versionQueries.size(), "롤백 이력 3건의 버전 조회 횟수");
            assertEquals(6, jpa.count());
            int rollbackCount = 0;
            for (ShareHistoryEntity row : jpa.findAll()) {
                if (row.getRollbackOid() == null) {
                    assertEquals(checksums.get(row.getOid()), row.getHistChecksum());
                    assertEquals("EDIT", row.getActionType());
                    assertEquals(1, row.getTargetVersion());
                    continue;
                }
                rollbackCount++;
                assertEquals(row.getTargetOid(), row.getRollbackOid());
                assertEquals(2, row.getTargetVersion());
                if ("A".equals(row.getRollbackOid())) {
                    assertEquals("request", row.getRequestId());
                    assertEquals(4, row.getRequestSeq());
                } else {
                    assertEquals(CmScopedHelper.SYSTEM_SESSION_ID, row.getSessionId());
                    assertNotEquals("request", row.getRequestId());
                    assertEquals(1, row.getRequestSeq());
                }
                String input = String.join(
                        "\u001F",
                        "ROLLBACK",
                        "HrUser",
                        row.getTargetOid(),
                        "{\"oid\":\"" + row.getTargetOid() + "\",\"userId\":\"new\"}",
                        "{\"oid\":\"" + row.getTargetOid() + "\",\"userId\":\"old\"}",
                        row.getEventTime().toString());
                assertEquals(ShaUtil.toSha256Hex(input.getBytes(StandardCharsets.UTF_8)), row.getHistChecksum());
            }
            assertEquals(3, rollbackCount);
        } finally {
            factory.destroy();
            jdbc.execute("SHUTDOWN");
        }
    }
}
