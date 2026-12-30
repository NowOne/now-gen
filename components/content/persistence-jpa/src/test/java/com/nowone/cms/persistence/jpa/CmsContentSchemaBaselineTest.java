package com.nowone.cms.persistence.jpa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cms.persistence.jpa.entity.CmsContentEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentReviewEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentRevisionEntity;
import com.nowone.cms.persistence.jpa.entity.CmsRouteEntity;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * CMS 콘텐츠·리비전·리뷰 이력 엔티티가 실제 DB 스키마로 올라가는지 확인하는 기준(characterization)
 * 테스트.
 *
 * <p>이 테스트는 현재 매핑이 만드는 스키마를 고정해 이후 단계의 변경 전후를 비교할 기준 증거로 쓴다.</p>
 *
 * <p>확인된 DBML 대응 갭 1건(현재 상태를 고정하며, 정정 단계와 이유를 적었다):</p>
 * <ol>
 *   <li>{@code item_status} — DBML 은 {@code not null} 이지만 공통 기반 {@code AbstractEntity} 매핑에
 *       {@code nullable = false} 가 없어 생성 스키마는 NULL 을 허용한다. {@code 9d1961808} 로
 *       {@code @NotNull} 런타임 검증이 추가되었으나 DDL 의 nullable 는 바뀌지 않았다. 정정에
 *       {@code now-cm} 공통 모듈 수정이 필요해 <b>범위 밖</b>이다.</li>
 * </ol>
 *
 * <p>{@code now_cms_cnt_rev.version_no} 의 {@code not null} 과 {@code (cnt_oid, version_no)} UNIQUE,
 * 두 테이블의 인덱스가 반영되어 있다.</p>
 */
class CmsContentSchemaBaselineTest {

    private static final String CONTENT_TABLE = "now_cms_cnt";

    private static final String REVISION_TABLE = "now_cms_cnt_rev";

    private static final String REVIEW_TABLE = "now_cms_content_review";

    private static final String ROUTE_TABLE = "now_cms_route";

    private CmsJpaTestSupport testSupport;

    @BeforeEach
    void setUp() {
        testSupport = CmsJpaTestSupport.create(
                CmsContentEntity.class, CmsContentRevisionEntity.class, CmsContentReviewEntity.class);
    }

    @AfterEach
    void tearDown() {
        testSupport.close();
    }

    /**
     * DBML과 엔티티의 불일치를 막기 위해 Hibernate DDL이 실제 생성한 H2 컬럼을 확인한다.
     * 애너테이션 선언만 확인하면 실제 생성된 컬럼의 타입·길이·제약을 보장할 수 없다.
     */
    @Test
    void 라우트_테이블_컬럼과_타입과_널_가능성이_현재_매핑을_그대로_따른다() throws SQLException {
        try (CmsJpaTestSupport routeTestSupport = CmsJpaTestSupport.create(CmsRouteEntity.class);
                Connection connection = routeTestSupport.openConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            String actualTableName = findTableName(metaData, ROUTE_TABLE);
            Map<String, String> columns = new LinkedHashMap<>();
            try (ResultSet rows = metaData.getColumns(null, null, actualTableName, null)) {
                while (rows.next()) {
                    int type = rows.getInt("DATA_TYPE");
                    String definition =
                            (type == Types.VARCHAR ? "VARCHAR(" + rows.getInt("COLUMN_SIZE") + ")" : "BIGINT")
                                    + ":"
                                    + rows.getString("IS_NULLABLE");
                    assertTrue(type == Types.VARCHAR || type == Types.BIGINT, "예상하지 못한 타입: " + type);
                    columns.put(rows.getString("COLUMN_NAME").toLowerCase(), definition);
                }
            }

            Map<String, String> expectedColumns = new LinkedHashMap<>();
            expectedColumns.put("oid", "VARCHAR(50):NO");
            expectedColumns.put("cnt_locale", "VARCHAR(10):NO");
            expectedColumns.put("cnt_path", "VARCHAR(300):NO");
            expectedColumns.put("cnt_oid", "VARCHAR(50):NO");
            expectedColumns.put("primary_yn", "VARCHAR(1):NO");
            // 알려진 갭 1: item_status 는 DBML not null <> 공통 AbstractEntity nullable. #94 범위 밖.
            // CMS 전체 공통 갭이므로 DBML NOT NULL 일치 검증에서 제외한다.
            expectedColumns.put("item_status", "VARCHAR(20):YES");
            expectedColumns.put("delete_user", "VARCHAR(50):YES");
            expectedColumns.put("delete_time", "BIGINT:YES");
            expectedColumns.put("insert_user", "VARCHAR(50):YES");
            expectedColumns.put("update_user", "VARCHAR(50):YES");
            expectedColumns.put("insert_time", "BIGINT:YES");
            expectedColumns.put("update_time", "BIGINT:YES");
            // 알려진 갭 2: DBML cnt_locale default 'ko', primary_yn default 'Y', item_status default 'ENABLED' 는
            // 엔티티에 DDL 기본값이 매핑되지 않아 Hibernate DDL 에 DEFAULT 가 없다. 기본값은 검증에서 제외한다.
            // 이 갭은 route 만의 결함이 아니라 CMS 13개 엔티티 공통이며, DDL 기본값 반영은 별도 DDL 작업이다.
            // 애플리케이션 계층이 값을 명시한다. 라우트 저장은 로케일을 정규화해 필수로 만들고 primary_yn 기본을 'N' 으로 쓴다.
            // 운영 스키마에는 DBML 기본값을 별도 DDL 로 반영한다. 감사 시간의 DBML default 0 도 같은 검증 제외 대상이다.
            assertEquals(expectedColumns, columns, "now_cms_route DBML 컬럼 정의");

            Map<Short, String> primaryKey = new LinkedHashMap<>();
            try (ResultSet rows = metaData.getPrimaryKeys(null, null, actualTableName)) {
                while (rows.next()) {
                    primaryKey.put(
                            rows.getShort("KEY_SEQ"),
                            rows.getString("COLUMN_NAME").toLowerCase());
                }
            }
            assertEquals(Map.of((short) 1, "oid"), primaryKey, "now_cms_route 기본키");
        }
    }

    /**
     * 경로 중복 방어가 선언에만 머물지 않도록 Hibernate DDL로 생성된 H2 UNIQUE 인덱스를 확인한다.
     * H2는 UNIQUE 제약 이름에 접미사를 붙여 실제 인덱스 이름을 생성한다.
     */
    @Test
    void 라우트_경로_유일_제약과_기본_라우트_조회_인덱스가_DBML을_따른다() throws SQLException {
        try (CmsJpaTestSupport routeTestSupport = CmsJpaTestSupport.create(CmsRouteEntity.class);
                Connection connection = routeTestSupport.openConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            String actualTableName = findTableName(metaData, ROUTE_TABLE);
            Map<String, Map<Short, String>> indexes = new LinkedHashMap<>();
            Map<String, Boolean> nonUnique = new LinkedHashMap<>();
            try (ResultSet rows = metaData.getIndexInfo(null, null, actualTableName, false, false)) {
                while (rows.next()) {
                    String indexName = rows.getString("INDEX_NAME");
                    if (indexName != null) {
                        indexName = indexName.toLowerCase();
                        indexes.computeIfAbsent(indexName, key -> new LinkedHashMap<>())
                                .put(
                                        rows.getShort("ORDINAL_POSITION"),
                                        rows.getString("COLUMN_NAME").toLowerCase());
                        nonUnique.put(indexName, rows.getBoolean("NON_UNIQUE"));
                    }
                }
            }

            String uniqueIndexName = indexes.keySet().stream()
                    .filter(name -> name.startsWith("uq_now_cms_route_locale_path"))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("경로 UNIQUE 인덱스가 없음: " + indexes));
            assertFalse(nonUnique.get(uniqueIndexName), "유일 인덱스이어야 함: " + uniqueIndexName);
            assertEquals(Map.of((short) 1, "cnt_locale", (short) 2, "cnt_path"), indexes.get(uniqueIndexName));
            String lookupIndexName = "idx_now_cms_route_cnt_locale_primary";
            assertTrue(indexes.containsKey(lookupIndexName), "조회 인덱스가 없음: " + indexes);
            assertTrue(nonUnique.get(lookupIndexName), "비유일 조회 인덱스이어야 함");
            assertEquals(
                    Map.of((short) 1, "cnt_oid", (short) 2, "cnt_locale", (short) 3, "primary_yn"),
                    indexes.get(lookupIndexName));
            // 단계 검증 보고서에서 H2가 실제 생성한 UNIQUE 지원 인덱스 이름을 확인할 수 있도록 남긴다.
            System.out.println("라우트 H2 인덱스 검증 완료: " + indexes);
        }
    }

    @Test
    void 콘텐츠_테이블_컬럼과_널_가능성이_현재_매핑을_그대로_따른다() throws SQLException {
        Map<String, Boolean> columns = readColumns(CONTENT_TABLE);

        assertEquals(15, columns.size(), "now_cms_cnt 컬럼 수: " + columns);

        assertNotNullColumn(columns, "oid");
        assertNotNullColumn(columns, "cnt_type");
        assertNotNullColumn(columns, "cnt_status");
        assertNotNullColumn(columns, "cnt_title");
        assertNotNullColumn(columns, "owner_user_oid");

        assertNullableColumn(columns, "draft_rev_oid");
        assertNullableColumn(columns, "live_rev_oid");
        assertNullableColumn(columns, "cnt_summary");

        // 공통 감사 컬럼. DBML 은 insert_time/update_time 에 not null 을 지정하지 않는다.
        assertNullableColumn(columns, "insert_time");
        assertNullableColumn(columns, "update_time");
        assertNullableColumn(columns, "insert_user");
        assertNullableColumn(columns, "update_user");
        assertNullableColumn(columns, "delete_user");
        assertNullableColumn(columns, "delete_time");

        // 알려진 갭 2: item_status 는 DBML not null <> 공통 AbstractEntity nullable. #94 범위 밖.
        assertNullableColumn(columns, "item_status");
    }

    @Test
    void 리비전_테이블_컬럼과_널_가능성이_현재_매핑을_그대로_따른다() throws SQLException {
        Map<String, Boolean> columns = readColumns(REVISION_TABLE);

        assertEquals(21, columns.size(), "now_cms_cnt_rev 컬럼 수: " + columns);

        assertNotNullColumn(columns, "oid");
        assertNotNullColumn(columns, "cnt_oid");
        assertNotNullColumn(columns, "cnt_title");
        assertNotNullColumn(columns, "body_format");
        assertNotNullColumn(columns, "cnt_body");

        assertNullableColumn(columns, "cnt_summary");
        assertNullableColumn(columns, "meta_json");
        assertNullableColumn(columns, "seo_title");
        assertNullableColumn(columns, "seo_description");
        assertNullableColumn(columns, "canonical_url");
        assertNullableColumn(columns, "robots");
        assertNullableColumn(columns, "og_image_media_oid");
        assertNullableColumn(columns, "change_note");

        // 공통 감사 컬럼. DBML 은 insert_time/update_time 에 not null 을 지정하지 않는다.
        assertNullableColumn(columns, "insert_time");
        assertNullableColumn(columns, "update_time");

        // 알려진 갭 1: item_status 는 DBML not null <> 공통 AbstractEntity nullable. #94 범위 밖.
        assertNullableColumn(columns, "item_status");

        // Stage 2 반영: version_no 는 DBML not null 로 매핑했다.
        assertNotNullColumn(columns, "version_no");
    }

    @Test
    void 서비스중_리비전과_작업중_리비전_포인터_컬럼이_구분되어_존재한다() throws SQLException {
        Map<String, Boolean> contentColumns = readColumns(CONTENT_TABLE);

        assertTrue(contentColumns.containsKey("draft_rev_oid"));
        assertTrue(contentColumns.containsKey("live_rev_oid"));
        assertFalse(contentColumns.containsKey("rev_oid"));
        assertFalse(contentColumns.containsKey("head_oid"));
    }

    @Test
    void 리뷰_이력_테이블_컬럼과_널_가능성이_현재_매핑을_그대로_따른다() throws SQLException {
        Map<String, Boolean> columns = readColumns(REVIEW_TABLE);

        // oid·cnt_oid·review_type + AbstractEntity 상속 7종 + 업무 4종 = 14
        assertEquals(14, columns.size(), "now_cms_content_review 컬럼 수: " + columns);

        assertNotNullColumn(columns, "oid");
        assertNotNullColumn(columns, "cnt_oid");
        assertNotNullColumn(columns, "review_type");

        assertNullableColumn(columns, "reviewer_oid");
        assertNullableColumn(columns, "feedback");
        assertNullableColumn(columns, "from_status");
        assertNullableColumn(columns, "to_status");

        // 공통 감사 컬럼. 리뷰 이력은 불변이므로 update 값은 갱신하지 않지만 컬럼은 존재한다.
        assertNullableColumn(columns, "insert_user");
        assertNullableColumn(columns, "update_user");
        assertNullableColumn(columns, "insert_time");
        assertNullableColumn(columns, "update_time");
        assertNullableColumn(columns, "delete_user");
        assertNullableColumn(columns, "delete_time");

        // 알려진 갭 1: item_status 는 DBML not null <> 공통 AbstractEntity nullable. 범위 밖.
        assertNullableColumn(columns, "item_status");
    }

    /**
     * 컬럼 이름과 널 가능성을 읽는다.
     *
     * <p>H2 는 식별자를 대문자로 저장하므로 테이블 이름을 실제로 대조해 찾는다.</p>
     *
     * @param tableName 읽을 테이블 이름
     * @return 컬럼 이름 → 널 가능 여부
     * @throws SQLException 메타데이터를 읽을 수 없는 경우
     */
    private Map<String, Boolean> readColumns(String tableName) throws SQLException {
        Map<String, Boolean> columns = new LinkedHashMap<>();

        try (Connection connection = testSupport.openConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            String actualTableName = findTableName(metaData, tableName);

            try (ResultSet rows = metaData.getColumns(null, null, actualTableName, null)) {
                while (rows.next()) {
                    columns.put(
                            rows.getString("COLUMN_NAME").toLowerCase(),
                            "YES".equalsIgnoreCase(rows.getString("IS_NULLABLE")));
                }
            }
        }

        return columns;
    }

    /**
     * 대소문자를 무시하고 실제 테이블 이름을 찾는다.
     *
     * @param metaData JDBC 메타데이터
     * @param tableName 찾을 테이블 이름
     * @return 실제 테이블 이름
     * @throws SQLException 메타데이터를 읽을 수 없는 경우
     */
    private String findTableName(DatabaseMetaData metaData, String tableName) throws SQLException {
        try (ResultSet rows = metaData.getTables(null, null, "%", new String[] {"TABLE"})) {
            while (rows.next()) {
                String candidate = rows.getString("TABLE_NAME");
                if (candidate.equalsIgnoreCase(tableName)) {
                    return candidate;
                }
            }
        }

        throw new SQLException("테이블을 찾을 수 없다: " + tableName);
    }

    /**
     * NOT NULL 컬럼인지 확인한다.
     *
     * @param columns 읽어 둔 컬럼 정보
     * @param columnName 확인할 컬럼 이름
     */
    private void assertNotNullColumn(Map<String, Boolean> columns, String columnName) {
        assertTrue(columns.containsKey(columnName), "컬럼이 없음: " + columnName);
        assertFalse(columns.get(columnName), "NOT NULL 이어야 함: " + columnName);
    }

    /**
     * NULL 허용 컬럼인지 확인한다.
     *
     * @param columns 읽어 둔 컬럼 정보
     * @param columnName 확인할 컬럼 이름
     */
    private void assertNullableColumn(Map<String, Boolean> columns, String columnName) {
        assertTrue(columns.containsKey(columnName), "컬럼이 없음: " + columnName);
        assertTrue(columns.get(columnName), "NULL 허용이어야 함: " + columnName);
    }
}
