package com.nowone.cms.persistence.jpa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cms.cmm.dto.CmsPreviewToken;
import com.nowone.cms.persistence.jpa.entity.CmsPreviewTokenEntity;
import com.nowone.cms.persistence.jpa.repository.CmsPreviewTokenJPARepository;
import jakarta.persistence.EntityManager;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;

/**
 * H2 실제 스키마의 미리보기 토큰 UNIQUE·인덱스 반영을 검증한다.
 *
 * <p>DBML 인덱스 4종이 엔티티 선언뿐 아니라 실제 DDL 에 생성되어야 해시 중복이 DB 에서
 * 차단된다.</p>
 */
class CmsPreviewTokenConstraintTest {

    /** 명명된 UNIQUE 와 인덱스 3종이 실제 생성된다. */
    @Test
    void 명명된_UNIQUE와_인덱스가_실제_생성된다() throws Exception {
        try (CmsJpaTestSupport support = CmsJpaTestSupport.create(CmsPreviewTokenEntity.class);
                Connection connection = support.openConnection();
                Statement statement = connection.createStatement()) {
            try (ResultSet rows = statement.executeQuery("select count(*) from information_schema.table_constraints "
                    + "where lower(constraint_name) = 'uq_now_cms_preview_token_hash' "
                    + "and constraint_type = 'UNIQUE'")) {
                assertTrue(rows.next());
                assertEquals(1, rows.getInt(1));
            }
            for (String index : new String[] {
                "idx_now_cms_preview_token_scope_active",
                "idx_now_cms_preview_token_expire_time",
                "idx_now_cms_preview_token_status_update_time"
            }) {
                try (ResultSet rows = statement.executeQuery("select count(*) from information_schema.indexes "
                        + "where lower(index_name) = '" + index + "'")) {
                    assertTrue(rows.next());
                    assertEquals(1, rows.getInt(1), index);
                }
            }
        }
    }

    /** 같은 해시는 DB UNIQUE 로 차단된다. 서비스 계층의 재시도가 근거로 삼는 신호다. */
    @Test
    void 같은_해시는_DB에서_차단된다() {
        try (CmsJpaTestSupport support = CmsJpaTestSupport.create(CmsPreviewTokenEntity.class)) {
            support.inTransaction(
                    entityManager -> adapter(support, entityManager).add(command("first")));

            RuntimeException exception = assertThrows(
                    RuntimeException.class,
                    () -> support.inTransaction(
                            entityManager -> adapter(support, entityManager).add(command("second"))));

            // Spring 트랜잭션 환경에서는 DataIntegrityViolationException 으로 변환되고,
            // Spring 밖 조립 환경에서는 Hibernate·JDBC 제약 예외가 그대로 올라온다.
            assertTrue(hasConstraintViolation(exception));
        }
    }

    /** 예외 사슬 어딘가에 제약 위반이 있는지 확인한다. */
    private boolean hasConstraintViolation(Throwable exception) {
        Throwable current = exception;

        while (current != null) {
            String name = current.getClass().getName();
            if (name.endsWith("ConstraintViolationException")
                    || name.endsWith("DataIntegrityViolationException")
                    || name.endsWith("SQLIntegrityConstraintViolationException")) {
                return true;
            }
            current = current.getCause();
        }

        return false;
    }

    /** 저장소 어댑터를 조립한다. */
    private CmsPreviewTokenJPAdapterRepository adapter(CmsJpaTestSupport support, EntityManager entityManager) {
        return new CmsPreviewTokenJPAdapterRepository(
                support.createRepository(entityManager, CmsPreviewTokenJPARepository.class),
                entityManager,
                new ModelMapper(),
                () -> "token-oid");
    }

    /** 같은 해시를 갖는 저장 명령을 만든다. */
    private CmsPreviewToken.DTO command(String oid) {
        return CmsPreviewToken.DTO
                .builder()
                .oid(oid)
                .compOid("company")
                .cntOid("cnt-1")
                .cntLocale("ko-kr")
                .cntPath("/news/private")
                .tokenHash("same-hash")
                .expireTime(System.currentTimeMillis() + 1000L)
                .itemStatus("ENABLED")
                .build();
    }
}
