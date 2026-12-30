package com.nowone.cms.persistence.jpa;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cms.persistence.jpa.entity.CmsBoardEntity;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** 최소 엔티티만 등록한 단일 스키마 H2에서 실제 UNIQUE와 인덱스를 검증한다. */
class CmsBoardConstraintTest {
    @Test
    void UNIQUE와_네_인덱스가_실제_생성된다() throws Exception {
        try (CmsJpaTestSupport support = CmsJpaTestSupport.create(CmsBoardEntity.class);
                Connection connection = support.openConnection();
                Statement statement = connection.createStatement()) {
            // 명명된 UNIQUE는 테이블 제약이고, 조회 인덱스는 JDBC 메타데이터로 확인한다.
            try (ResultSet rows = statement.executeQuery("select count(*) from information_schema.table_constraints "
                    + "where lower(constraint_name) = 'uq_now_cms_board_type_slug' and constraint_type = 'UNIQUE'")) {
                assertTrue(rows.next());
                assertEquals(1, rows.getInt(1));
            }
            Set<String> indexes = new HashSet<>();
            try (ResultSet rows = connection.getMetaData().getIndexInfo(null, null, "NOW_CMS_BOARD", false, false)) {
                while (rows.next()) {
                    String name = rows.getString("INDEX_NAME");
                    if (name != null) {
                        indexes.add(name.toLowerCase(Locale.ROOT));
                    }
                }
            }
            assertTrue(indexes.containsAll(Set.of(
                    "idx_now_cms_board_parent",
                    "idx_now_cms_board_status",
                    "idx_now_cms_board_default",
                    "idx_now_cms_board_owner")));
        }
    }

    @Test
    void 동일_타입_슬러그_중복은_DB가_거부한다() {
        try (CmsJpaTestSupport support = CmsJpaTestSupport.create(CmsBoardEntity.class)) {
            support.inTransaction(entityManager -> {
                entityManager.persist(board("one"));
                return null;
            });
            // 서로 다른 PK여도 업무 UNIQUE 조합이 같으면 커밋할 수 없다.
            assertThrows(
                    RuntimeException.class,
                    () -> support.inTransaction(entityManager -> {
                        entityManager.persist(board("two"));
                        entityManager.flush();
                        return null;
                    }));
        }
    }

    /** 상속 트리 필드와 필수 컬럼을 채운 최소 유효 게시판을 만든다. */
    private CmsBoardEntity board(String oid) {
        CmsBoardEntity entity = new CmsBoardEntity();
        entity.setOid(oid);
        entity.setBoardType("GENERAL");
        entity.setBoardName("게시판");
        entity.setBoardSlug("same");
        entity.setItemStatus("ENABLED");
        return entity;
    }
}
