package com.nowone.cms.persistence.jpa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cms.persistence.jpa.entity.CmsWebhookEntity;
import com.nowone.cms.persistence.jpa.entity.CmsWebhookEventEntity;
import java.sql.Connection;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 두 웹훅 엔티티만 등록한 H2 DDL에서 비고유 인덱스와 컬럼 순서를 검증한다. */
class CmsWebhookConstraintTest {

    /** DBML의 세 인덱스가 상속 컬럼을 포함하여 실제 생성되고 UNIQUE가 아님을 확인한다. */
    @Test
    void indexesAreCreated() throws Exception {
        try (CmsJpaTestSupport support = CmsJpaTestSupport.create(CmsWebhookEntity.class, CmsWebhookEventEntity.class);
                Connection connection = support.openConnection()) {
            assertIndex(connection, "NOW_CMS_WEBHOOK", "idx_now_cms_webhook_status", List.of("ITEM_STATUS"));
            assertIndex(
                    connection,
                    "NOW_CMS_WEBHOOK_EVENT",
                    "idx_now_cms_webhook_event_delivery",
                    List.of("WEBHOOK_OID", "STATUS", "SCHEDULED_TIME"));
            assertIndex(
                    connection,
                    "NOW_CMS_WEBHOOK_EVENT",
                    "idx_now_cms_webhook_event_pending",
                    List.of("STATUS", "SCHEDULED_TIME"));
        }
    }

    /** JDBC 메타데이터로 이름·비고유 여부·인덱스 내 컬럼 순서를 대조한다. */
    private void assertIndex(Connection connection, String table, String index, List<String> expected)
            throws Exception {
        List<String> columns = new ArrayList<>();
        try (ResultSet rows = connection.getMetaData().getIndexInfo(null, null, table, false, false)) {
            while (rows.next()) {
                if (index.equalsIgnoreCase(rows.getString("INDEX_NAME"))) {
                    assertTrue(rows.getBoolean("NON_UNIQUE"), index);
                    columns.add(rows.getString("COLUMN_NAME"));
                }
            }
        }
        assertEquals(expected, columns, index);
    }
}
