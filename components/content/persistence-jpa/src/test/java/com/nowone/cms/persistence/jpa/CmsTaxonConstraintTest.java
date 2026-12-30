package com.nowone.cms.persistence.jpa;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cms.persistence.jpa.entity.CmsTaxonEntity;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** 최소 엔티티만 등록한 단일 스키마 H2에서 실제 컬럼 타입과 인덱스를 검증한다. */
class CmsTaxonConstraintTest {

    @Test
    void 네_인덱스가_실제_생성된다() throws Exception {
        try (CmsJpaTestSupport support = CmsJpaTestSupport.create(CmsTaxonEntity.class);
                Connection connection = support.openConnection();
                Statement statement = connection.createStatement()) {
            Set<String> indexes = new HashSet<>();
            try (ResultSet rows = connection.getMetaData().getIndexInfo(null, null, "NOW_CMS_TAXON", false, false)) {
                while (rows.next()) {
                    String name = rows.getString("INDEX_NAME");
                    if (name != null) {
                        indexes.add(name.toLowerCase(Locale.ROOT));
                    }
                }
            }
            assertTrue(indexes.containsAll(Set.of(
                    "idx_now_cms_taxon_type_slug",
                    "idx_now_cms_taxon_parent",
                    "idx_now_cms_taxon_parent_sort",
                    "idx_now_cms_taxon_status")));
        }
    }

    /**
     * 저장 경로·깊이 컬럼이 DBML 정의와 같은 타입·길이로 생성되는지 확인한다.
     *
     * <p>DBML 은 {@code node_depth INT}, {@code full_path VARCHAR(500)} 이며 공통 트리 엔티티의
     * 상속 매핑이 이 정의와 일치해야 한다.</p>
     */
    @Test
    void 경로와_깊이_컬럼이_DBML_정의와_일치한다() throws Exception {
        try (CmsJpaTestSupport support = CmsJpaTestSupport.create(CmsTaxonEntity.class);
                Connection connection = support.openConnection();
                Statement statement = connection.createStatement()) {
            try (ResultSet rows = statement.executeQuery("select column_name, data_type, character_maximum_length "
                    + "from information_schema.columns where lower(table_name) = 'now_cms_taxon'")) {
                boolean foundDepth = false;
                boolean foundPath = false;
                while (rows.next()) {
                    String column = rows.getString("column_name").toLowerCase(Locale.ROOT);
                    String dataType = rows.getString("data_type").toLowerCase(Locale.ROOT);
                    if ("node_depth".equals(column)) {
                        foundDepth = true;
                        assertEquals("integer", dataType);
                    }
                    if ("full_path".equals(column)) {
                        foundPath = true;
                        assertEquals("character varying", dataType);
                        assertEquals(500L, rows.getLong("character_maximum_length"));
                    }
                }
                assertTrue(foundDepth, "node_depth 컬럼이 생성되어야 한다");
                assertTrue(foundPath, "full_path 컬럼이 생성되어야 한다");
            }
        }
    }

    /** 상속 트리 필드와 필수 컬럼을 채운 최소 유효 분류를 만든다. */
    private CmsTaxonEntity taxon(String oid) {
        CmsTaxonEntity entity = new CmsTaxonEntity();
        entity.setOid(oid);
        entity.setTaxonType("CATEGORY");
        entity.setTaxonName("분류");
        entity.setItemStatus("ENABLED");
        return entity;
    }
}
