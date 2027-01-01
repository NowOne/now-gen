package com.nowone.cms.persistence.jpa;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.dto.CmsContentPubEvent;
import com.nowone.cms.persistence.jpa.entity.CmsContentPubEventEntity;
import com.nowone.cms.persistence.jpa.repository.CmsContentPubEventJPARepository;
import jakarta.persistence.EntityManager;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;

/** 실제 H2 스키마에서 UNIQUE·조회 인덱스와 중복 오류 수렴을 검증한다. */
class CmsPubEventConstraintTest {
    @Test
    void 중복_등록은_동일한_업무_오류가_된다() {
        try (CmsJpaTestSupport support = CmsJpaTestSupport.create(CmsContentPubEventEntity.class)) {
            support.inTransaction(
                    entityManager -> adapter(support, entityManager).add(command("one")));
            CmException exception = assertThrows(
                    CmException.class,
                    () -> support.inTransaction(
                            entityManager -> adapter(support, entityManager).add(command("two"))));
            assertEquals("DUPLICATE_SCHEDULE", exception.getErrorId());
        }
    }

    @Test
    void DBML의_세_인덱스_정의가_생성된다() throws Exception {
        try (CmsJpaTestSupport support = CmsJpaTestSupport.create(CmsContentPubEventEntity.class);
                Connection connection = support.openConnection();
                Statement statement = connection.createStatement()) {
            try (ResultSet rows = statement.executeQuery(
                    "select count(*) from information_schema.table_constraints "
                            + "where lower(constraint_name) = 'uq_now_cms_cnt_pub_evt_cnt_oid_sched_key' and constraint_type = 'UNIQUE'")) {
                assertTrue(rows.next());
                assertEquals(1, rows.getInt(1));
            }
            try (ResultSet rows = statement.executeQuery(
                    "select count(*) from information_schema.indexes where lower(index_name) in "
                            + "('idx_now_cms_cnt_pub_evt_status_scheduled_time', 'idx_now_cms_cnt_pub_evt_cnt_status_scheduled_time')")) {
                assertTrue(rows.next());
                assertEquals(2, rows.getInt(1));
            }
        }
    }

    /** DTO의 null 초기화가 실제 영속 행에 반영되는지 재조회한다. */
    @Test
    void 재큐잉은_DB의_실패정보도_null로_초기화한다() {
        try (CmsJpaTestSupport support = CmsJpaTestSupport.create(CmsContentPubEventEntity.class)) {
            support.inTransaction(entityManager -> adapter(support, entityManager)
                    .add(command("one").toBuilder()
                            .pubStatus("FAILED")
                            .errorCode("PUBLISH_FAILED")
                            .errorMessage("failure")
                            .failedTime(1L)
                            .build()));
            support.inTransaction(entityManager -> adapter(support, entityManager)
                    .edit(command("one").toBuilder()
                            .retryCount(1)
                            .errorCode(null)
                            .errorMessage(null)
                            .failedTime(null)
                            .build()));
            support.inTransaction(entityManager -> {
                CmsContentPubEvent.DTO saved = adapter(support, entityManager).getForUpdate("one");
                assertEquals("SCHEDULED", saved.getPubStatus());
                assertEquals(1, saved.getRetryCount());
                assertNull(saved.getErrorCode());
                assertNull(saved.getErrorMessage());
                assertNull(saved.getFailedTime());
                return null;
            });
        }
    }

    @Test
    void 도래한_대기_후보만_상한까지_조회한다() {
        try (CmsJpaTestSupport support = CmsJpaTestSupport.create(CmsContentPubEventEntity.class)) {
            support.inTransaction(entityManager -> {
                CmsContentPubEventJPAdapterRepository repository = adapter(support, entityManager);
                repository.add(command("immediate"));
                repository.add(command("due").toBuilder()
                        .scheduledTime(10L)
                        .schedKey("c:10")
                        .build());
                repository.add(command("future").toBuilder()
                        .scheduledTime(30L)
                        .schedKey("c:30")
                        .build());
                // 회사는 스키마로 구분되므로 같은 스키마의 행은 모두 후보가 된다.
                repository.add(command("running").toBuilder()
                        .pubStatus("RUNNING")
                        .schedKey("running")
                        .build());
                assertEquals(2, repository.findDue(20L, 10).size());
                // 즉시 발행(NULL) 후보와 도래한 후보만 포함된다. 정렬 위치는 DB 기본 정렬에 의존한다.
                assertEquals(
                        java.util.Set.of("immediate", "due"),
                        repository.findDue(20L, 10).stream()
                                .map(CmsContentPubEvent.DTO::getOid)
                                .collect(java.util.stream.Collectors.toSet()));
                assertEquals(1, repository.findDue(20L, 1).size());
                assertTrue(repository.findDue(20L, 0).isEmpty());
                return null;
            });
        }
    }

    /** 예약 직전·정각·직후를 같은 DB에서 비교한다. 게시글과 승인된 문서는 정각부터 조회된다. */
    @Test
    void includesScheduledAndApprovedAtDeadline() {
        try (CmsJpaTestSupport support = CmsJpaTestSupport.create(CmsContentPubEventEntity.class)) {
            support.inTransaction(entityManager -> {
                CmsContentPubEventJPAdapterRepository repository = adapter(support, entityManager);
                for (String status : java.util.List.of("SCHEDULED", "APPROVED", "WAITING")) {
                    repository.add(command(status).toBuilder()
                            .cntOid(status)
                            .pubStatus(status)
                            .scheduledTime(10L)
                            .schedKey(status + ":10")
                            .build());
                }
                assertTrue(repository.findDue(9L, 10).isEmpty());
                for (long now : new long[] {10L, 11L}) {
                    assertEquals(
                            java.util.Set.of("SCHEDULED", "APPROVED"),
                            repository.findDue(now, 10).stream()
                                    .map(CmsContentPubEvent.DTO::getOid)
                                    .collect(java.util.stream.Collectors.toSet()));
                }
                return null;
            });
        }
    }

    /** 실제 Spring Data 저장소를 어댑터에 연결한다. */
    private CmsContentPubEventJPAdapterRepository adapter(CmsJpaTestSupport support, EntityManager entityManager) {
        return new CmsContentPubEventJPAdapterRepository(
                support.createRepository(entityManager, CmsContentPubEventJPARepository.class),
                entityManager,
                new ModelMapper(),
                () -> "unused");
    }

    /** PK만 다르게 하여 동일 콘텐츠·키 충돌을 유발한다. */
    private CmsContentPubEvent.DTO command(String oid) {
        return CmsContentPubEvent.DTO
                .builder()
                .oid(oid)
                .compOid("company")
                .cntOid("c")
                .revOid("r")
                .pubStatus("SCHEDULED")
                .schedKey("c:immediate")
                .retryCount(0)
                .itemStatus("ENABLED")
                .build();
    }
}
