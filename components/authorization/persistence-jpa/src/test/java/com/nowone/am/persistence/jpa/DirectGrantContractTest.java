package com.nowone.am.persistence.jpa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.nowone.am.cmm.dto.AmPermSubject;
import com.nowone.am.persistence.jpa.entity.AmPermSubjectEntity;
import com.nowone.am.persistence.jpa.repository.AmPermSubjectJPARepository;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.UUID;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;

class DirectGrantContractTest {
    /** 직접 부여의 저장 누락과 부분 수정을 구별하도록 등록·수정 후 문맥을 비우고 실제 산정 SQL의 경계까지 대조한다. */
    @Test
    void roundTrip() throws Exception {
        Configuration config = new Configuration()
                .addAnnotatedClass(AmPermSubjectEntity.class)
                .setProperty("hibernate.connection.url", "jdbc:h2:mem:" + UUID.randomUUID())
                .setProperty("hibernate.hbm2ddl.auto", "create-drop");
        try (SessionFactory factory = config.buildSessionFactory();
                Session session = factory.openSession()) {
            session.beginTransaction();
            AmPermSubjectJPARepository repository =
                    new JpaRepositoryFactory(session).getRepository(AmPermSubjectJPARepository.class);
            AmPermSubjectJPAdapterRepository adapter = new AmPermSubjectJPAdapterRepository(
                    repository, session, new ModelMapper(), mock(IdGenerator.class));
            AmPermSubject.Input input = AmPermSubject.Input.builder()
                    .oid("grant")
                    .permOid("read")
                    .subjectType("USER")
                    .effectType("ALLOW")
                    .subjectOid("user")
                    .subjectName("합성")
                    .startTime(100L)
                    .endTime(200L)
                    .insertUser("test")
                    .updateUser("test")
                    .build();
            adapter.add(input.toDTO());
            reload(session, adapter, 100L, 200L);
            assertThat(active(session, 99)).isFalse();
            assertThat(active(session, 100)).isTrue();
            assertThat(active(session, 200)).isTrue();
            assertThat(active(session, 201)).isFalse();
            adapter.edit(AmPermSubject.DTO
                    .builder()
                    .oid("grant")
                    .startTime(300L)
                    .endTime(400L)
                    .build());
            reload(session, adapter, 300L, 400L);
            assertThat(active(session, 200)).isFalse();
            assertThat(active(session, 300)).isTrue();
            adapter.edit(AmPermSubject.DTO.builder().oid("grant").endTime(500L).build());
            reload(session, adapter, 300L, 500L);
            assertThatThrownBy(() -> adapter.edit(AmPermSubject.DTO
                            .builder()
                            .oid("grant")
                            .startTime(501L)
                            .build()))
                    .isInstanceOf(IllegalArgumentException.class);
            reload(session, adapter, 300L, 500L);
            adapter.add(input.toBuilder()
                    .oid("default")
                    .subjectOid("second")
                    .startTime(null)
                    .endTime(null)
                    .build()
                    .toDTO());
            session.flush();
            session.clear();
            AmPermSubject.DTO defaults = adapter.get("default");
            assertThat(defaults.getStartTime()).isEqualTo(CmConst.Date.START_TIME);
            assertThat(defaults.getEndTime()).isEqualTo(CmConst.Date.END_TIME);
            assertThatThrownBy(() -> adapter.add(input.toBuilder()
                            .oid("inverse")
                            .startTime(401L)
                            .endTime(400L)
                            .build()
                            .toDTO()))
                    .isInstanceOf(IllegalArgumentException.class);
            adapter.edit(AmPermSubject.DTO.builder().oid("grant").endTime(0L).build());
            reload(session, adapter, 300L, CmConst.Date.END_TIME);
            assertThat(active(session, CmConst.Date.END_TIME)).isTrue();
            session.getTransaction().rollback();
        }
    }

    private void reload(Session session, AmPermSubjectJPAdapterRepository adapter, long start, long end) {
        session.flush();
        session.clear();
        AmPermSubject.DTO saved = adapter.get("grant");
        assertThat(saved.getStartTime()).isEqualTo(start);
        assertThat(saved.getEndTime()).isEqualTo(end);
    }

    private boolean active(Session session, long now) throws Exception {
        String query =
                Files.readString(Path.of("../../../solutions/admin/src/main/resources/dbquery/db.query.common.xml"));
        int start = query.indexOf("active_perm_subject AS (");
        int end = query.indexOf("),", start);
        String sql = "WITH now_time(now_ms) AS (VALUES (CAST(? AS BIGINT))), "
                + "now_am_perm(oid, item_status) AS (VALUES ('read', 'ENABLED')), "
                + query.substring(start, end + 1)
                + " SELECT perm_oid FROM active_perm_subject WHERE subject_oid='user' AND effect_type='ALLOW'";
        return session.doReturningWork(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, now);
                try (ResultSet rows = statement.executeQuery()) {
                    return rows.next() && "read".equals(rows.getString(1));
                }
            }
        });
    }
}
