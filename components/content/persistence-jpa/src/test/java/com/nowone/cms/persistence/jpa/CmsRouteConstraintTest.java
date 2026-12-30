package com.nowone.cms.persistence.jpa;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.dto.CmsRoute;
import com.nowone.cms.persistence.jpa.entity.CmsRouteEntity;
import com.nowone.cms.persistence.jpa.repository.CmsRouteJPARepository;
import jakarta.persistence.EntityManager;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;

/** H2 실제 스키마의 경로 UNIQUE와 저장 경로의 예외 변환을 검증한다. */
class CmsRouteConstraintTest {
    @Test
    void 경로_중복은_DB에서_차단되고_도메인_오류로_변환된다() {
        try (CmsJpaTestSupport support = CmsJpaTestSupport.create(CmsRouteEntity.class)) {
            support.inTransaction(
                    entityManager -> adapter(support, entityManager).add(command("first")));
            CmException exception = assertThrows(
                    CmException.class,
                    () -> support.inTransaction(
                            entityManager -> adapter(support, entityManager).add(command("second"))));
            assertEquals(CmErrorCode.ALREADY_REGISTERED_VALUE.getErrorId(), exception.getErrorId());
        }
    }

    @Test
    void 수정_경로_충돌도_즉시_변환된다() {
        try (CmsJpaTestSupport support = CmsJpaTestSupport.create(CmsRouteEntity.class)) {
            support.inTransaction(entityManager -> {
                adapter(support, entityManager).add(command("first"));
                return adapter(support, entityManager)
                        .add(command("second").toBuilder().cntPath("/b").build());
            });
            CmException exception = assertThrows(
                    CmException.class,
                    () -> support.inTransaction(
                            entityManager -> adapter(support, entityManager).edit(command("second"))));
            assertEquals(CmErrorCode.ALREADY_REGISTERED_VALUE.getErrorId(), exception.getErrorId());
        }
    }

    @Test
    void 명명된_UNIQUE와_기본_라우트_인덱스가_실제_생성된다() throws Exception {
        // 이름을 조회해 엔티티 선언뿐 아니라 H2 DDL 반영을 확인한다.
        try (CmsJpaTestSupport support = CmsJpaTestSupport.create(CmsRouteEntity.class);
                Connection connection = support.openConnection();
                Statement statement = connection.createStatement()) {
            try (ResultSet rows = statement.executeQuery("select count(*) from information_schema.table_constraints "
                    + "where lower(constraint_name) = 'uq_now_cms_route_locale_path' "
                    + "and constraint_type = 'UNIQUE'")) {
                assertTrue(rows.next());
                assertEquals(1, rows.getInt(1));
            }
            try (ResultSet rows = statement.executeQuery("select count(*) from information_schema.indexes "
                    + "where lower(index_name) = 'idx_now_cms_route_cnt_locale_primary'")) {
                assertTrue(rows.next());
                assertEquals(1, rows.getInt(1));
            }
        }
    }

    @Test
    void 목록과_페이지와_건수는_활성과_비활성만_포함한다() {
        try (CmsJpaTestSupport support = CmsJpaTestSupport.create(CmsRouteEntity.class)) {
            support.inTransaction(entityManager -> {
                CmsRouteJPAdapterRepository repository = adapter(support, entityManager);
                for (String status : java.util.List.of("ENABLED", "DISABLED", "TRASHED", "DELETED")) {
                    repository.add(command(status).toBuilder()
                            .cntPath("/" + status)
                            .itemStatus(status)
                            .build());
                }
                assertEquals(2, repository.list(null).size());
                assertEquals(2, repository.count(null));
                assertEquals(2, repository.countAll());
                com.nowone.cm.data.search.SearchParam searchParam = new com.nowone.cm.data.search.SearchParam();
                assertEquals(2, repository.count(searchParam));
                com.nowone.cm.data.search.PageResult<CmsRoute.DTO> page = repository.listWithPage(searchParam);
                assertEquals(2, page.getList().size());
                assertEquals(2, page.getTotalCount());
                // 페이지 크기보다 전체 건수가 커야 별도 count 명세도 실제 실행된다.
                com.nowone.cm.data.search.PageResult<CmsRoute.DTO> paged =
                        repository.listWithPage(com.nowone.cm.data.search.SearchParam.builder()
                                .needPage(true)
                                .size(1)
                                .build());
                assertEquals(1, paged.getList().size());
                assertEquals(2, paged.getTotalCount());
                return null;
            });
        }
    }

    /** 실제 Spring Data 저장소와 어댑터를 연결한다. */
    private CmsRouteJPAdapterRepository adapter(CmsJpaTestSupport support, EntityManager entityManager) {
        return new CmsRouteJPAdapterRepository(
                support.createRepository(entityManager, CmsRouteJPARepository.class),
                entityManager,
                new ModelMapper(),
                () -> "unused");
    }

    /** 정규화된 경로를 직접 저장하여 DB 제약을 우회 없이 검증한다. */
    private CmsRoute.DTO command(String oid) {
        return CmsRoute.DTO
                .builder()
                .oid(oid)
                .compOid("company")
                .cntOid("content")
                .cntLocale("ko")
                .cntPath("/a")
                .primaryYn("N")
                .itemStatus("ENABLED")
                .build();
    }
}
