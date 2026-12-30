package com.nowone.cms.persistence.jpa;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cms.persistence.jpa.entity.CmsBoardEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentBoardEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentEntity;
import jakarta.persistence.EntityManager;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** 엔티티로 생성한 단일 스키마 H2에서 매핑 UNIQUE와 두 조회 인덱스를 검증한다. */
class CmsContentBoardConstraintTest {
    @Test
    void UNIQUE와_두_인덱스가_실제_생성된다() throws Exception {
        try (CmsJpaTestSupport support = CmsJpaTestSupport.create(
                        CmsContentBoardEntity.class, CmsContentEntity.class, CmsBoardEntity.class);
                Connection connection = support.openConnection();
                Statement statement = connection.createStatement()) {
            // 명명된 UNIQUE 존재와 JDBC 메타데이터의 유일 인덱스 컬럼을 함께 검증한다.
            try (ResultSet rows = statement.executeQuery(
                    "select count(*) from information_schema.table_constraints "
                            + "where lower(constraint_name) = 'uq_now_cms_cnt_board_cnt_board' and constraint_type = 'UNIQUE'")) {
                assertTrue(rows.next());
                assertEquals(1, rows.getInt(1));
            }
            Set<String> indexes = new HashSet<>();
            Set<String> uniqueColumns = new HashSet<>();
            try (ResultSet rows =
                    connection.getMetaData().getIndexInfo(null, null, "NOW_CMS_CNT_BOARD", false, false)) {
                while (rows.next()) {
                    String name = rows.getString("INDEX_NAME");
                    if (name != null) {
                        indexes.add(name.toLowerCase(Locale.ROOT));
                        if (!rows.getBoolean("NON_UNIQUE")
                                && name.toLowerCase(Locale.ROOT).startsWith("uq_now_cms_cnt_board_cnt_board")) {
                            uniqueColumns.add(rows.getString("COLUMN_NAME").toLowerCase(Locale.ROOT));
                        }
                    }
                }
            }
            assertTrue(indexes.containsAll(
                    Set.of("idx_now_cms_cnt_board_board_sort", "idx_now_cms_cnt_board_cnt_primary")));
            assertEquals(Set.of("cnt_oid", "board_oid"), uniqueColumns);
        }
    }

    @Test
    void 해제된_행도_UNIQUE_조합을_점유한다() {
        try (CmsJpaTestSupport support =
                CmsJpaTestSupport.create(CmsContentBoardEntity.class, CmsContentEntity.class, CmsBoardEntity.class)) {
            support.inTransaction(entityManager -> {
                parents(entityManager);
                entityManager.persist(mapping("one", "DISABLED"));
                return null;
            });
            // DISABLED도 조합을 점유하므로 재연결은 새 PK 생성이 아니라 기존 행 복구여야 한다.
            RuntimeException exception = assertThrows(
                    RuntimeException.class,
                    () -> support.inTransaction(entityManager -> {
                        entityManager.persist(mapping("two", "ENABLED"));
                        entityManager.flush();
                        return null;
                    }));
            assertTrue(messages(exception).contains("uq_now_cms_cnt_board_cnt_board"));
        }
    }

    /**
     * 다른 PK지만 동일 업무 조합을 갖는 최소 유효 행을 구성한다.
     *
     * <p>매핑 테이블은 now_cms_cnt·now_cms_board 를 참조하므로 부모 행을 먼저 넣는다.</p>
     */
    private CmsContentBoardEntity mapping(String oid, String status) {
        CmsContentBoardEntity entity = new CmsContentBoardEntity();
        entity.setOid(oid);
        entity.setCntOid("content");
        entity.setBoardOid("board");
        entity.setPrimaryYn("N");
        entity.setItemStatus(status);
        return entity;
    }

    /** 참조 대상인 콘텐츠·게시판 행을 먼저 넣는다. */
    private void parents(EntityManager entityManager) {
        CmsContentEntity content = new CmsContentEntity();
        content.setOid("content");
        content.setCntType("POST");
        content.setCntStatus("DRAFT");
        content.setCntTitle("제목");
        content.setOwnerUserOid("owner");
        entityManager.persist(content);

        CmsBoardEntity board = new CmsBoardEntity();
        board.setOid("board");
        board.setBoardName("게시판");
        entityManager.persist(board);
    }

    /** 실패 원인이 다른 NOT NULL 오류가 아니라 명명된 UNIQUE인지 확인한다. */
    private String messages(Throwable exception) {
        StringBuilder text = new StringBuilder();
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            text.append(cause.getMessage());
        }
        return text.toString().toLowerCase(Locale.ROOT);
    }
}
