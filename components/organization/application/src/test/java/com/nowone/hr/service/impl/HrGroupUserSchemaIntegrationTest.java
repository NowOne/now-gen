package com.nowone.hr.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.util.List;
import org.hibernate.Session;
import org.junit.jupiter.api.Test;

class HrGroupUserSchemaIntegrationTest extends HrGroupUserIntegrationSupport {
    /** 세 테이블의 기본 키가 OID이고 기간 인덱스가 DBML 순서의 비유일 여섯 열인지 확인한다. */
    @Test
    void readAppliedConstraints() {
        tx(() -> {
            em.unwrap(Session.class).doWork(connection -> {
                DatabaseMetaData meta = connection.getMetaData();
                System.out.println(
                        meta.getDatabaseProductVersion() + " isolation=" + connection.getTransactionIsolation());
                for (String table : List.of("NOW_HR_GROUP", "NOW_HR_GROUP_USER", "NOW_HR_USER")) {
                    try (ResultSet columns = meta.getColumns(null, "PUBLIC", table, null)) {
                        while (columns.next()) {
                            System.out.println(table + " column " + columns.getString("COLUMN_NAME") + " nullable="
                                    + columns.getString("IS_NULLABLE") + " default=" + columns.getString("COLUMN_DEF"));
                        }
                    }
                    List<String> periodColumns = new java.util.ArrayList<>();
                    try (ResultSet indexes = meta.getIndexInfo(null, "PUBLIC", table, false, false)) {
                        while (indexes.next()) {
                            if ("IDX_NOW_HR_GROUP_USER_PERIOD".equals(indexes.getString("INDEX_NAME"))) {
                                assertEquals(true, indexes.getBoolean("NON_UNIQUE"));
                                periodColumns.add(indexes.getString("COLUMN_NAME"));
                            }
                            System.out.println(table + " index " + indexes.getString("INDEX_NAME") + " unique="
                                    + !indexes.getBoolean("NON_UNIQUE") + " " + indexes.getShort("ORDINAL_POSITION")
                                    + " " + indexes.getString("COLUMN_NAME"));
                        }
                    }
                    if ("NOW_HR_GROUP_USER".equals(table)) {
                        assertEquals(
                                List.of("USER_OID", "GROUP_OID", "ORG_YN", "ITEM_STATUS", "START_TIME", "END_TIME"),
                                periodColumns);
                    }
                    try (ResultSet keys = meta.getPrimaryKeys(null, "PUBLIC", table)) {
                        if (!keys.next()) {
                            throw new AssertionError(table + " 기본 키 누락");
                        }
                        assertEquals("OID", keys.getString("COLUMN_NAME"));
                    }
                }
            });
            return null;
        });
    }

    /** 과거 복합 유일 키를 설치하면 경계만 맞닿은 두 기간도 두 번째 저장에서 거절된다. */
    @Test
    void legacyUniqueKeyBlocksRejoining() {
        installLegacyIndex();
        tx(() -> service.add(membership("r1", "A", "N", 100, 200)));
        assertUniqueViolation(() -> tx(() -> service.add(membership("r2", "A", "N", 200, 300))));
        assertEquals(1, active("N"));
    }

    /** 일반 소속과 비활성 대표는 여러 건 허용하되 직접 INSERT로 같은 사용자에게 두 활성 대표를 둘 수 없다. */
    @Test
    void onlyOneActiveRepresentative() {
        installRepresentativeConstraint();
        direct("old", "A", "Y", "ENABLED");
        direct("past", "B", "Y", "DISABLED");
        tx(() -> service.add(membership("p1", "B", "N", 100, 200)));
        tx(() -> service.add(membership("p2", "B", "N", 200, 300)));
        assertUniqueViolation(() -> direct("new", "B", "Y", "ENABLED"));
        assertEquals(1, active("Y"));
        assertEquals(2, active("N"));
    }

    /** 같은 두 행을 이행 전후와 복구 후에 대조하고 각 단계에서 실제 유일 키 위반을 확인한다. */
    @Test
    void migrateAndRestoreWithoutLosingMemberships() {
        prepareLegacySchema();
        direct("r1", "A", "Y", "ENABLED");
        direct("r2", "B", "N", "ENABLED");
        assertMembershipsUnchanged();
        assertIndexes(true);

        assertTrue(migrate());
        assertIndexes(false);
        assertUniqueViolation(() -> direct("duplicate", "B", "Y", "ENABLED"));
        assertMembershipsUnchanged();

        assertTrue(restore());
        assertIndexes(true);
        assertUniqueViolation(() -> direct("duplicate", "A", "N", "ENABLED"));
        assertMembershipsUnchanged();
    }

    /** 기존 키는 서로 다른 부서의 중복 대표를 허용한다. 대표 누락과 중복 모두 DDL 실행 전에 중단한다. */
    @Test
    void stopBeforeMigrationWhenRepresentativesAreInvalid() {
        prepareLegacySchema();
        assertEquals(1, missingRepresentatives());
        assertFalse(migrate());
        direct("r1", "A", "Y", "ENABLED");
        direct("r2", "B", "Y", "ENABLED");
        assertEquals(0, missingRepresentatives());
        assertEquals(1, duplicateRepresentatives());
        assertFalse(migrate());
        assertIndexes(true);
        assertEquals(2, active("Y"));
    }

    /** 기존 복합 키가 없는 환경에서 같은 두 기간의 충돌은 한 쌍이며 비활성 관계는 제외한다. */
    @Test
    void detectOverlappingPairsOnce() {
        direct("p1", "A", "N", "ENABLED");
        direct("p2", "A", "N", "ENABLED");
        direct("past", "A", "N", "DISABLED");
        assertEquals(1, overlappingPairs());
    }

    /** 인접한 두 기간은 유효하지만 과거 키로는 보존할 수 없으므로 복구 전 점검에서 멈춘다. */
    @Test
    void stopBeforeRestoringAfterRejoining() {
        prepareLegacySchema();
        direct("r1", "A", "Y", "ENABLED");
        tx(() -> service.add(membership("p1", "B", "N", 100, 200)));
        assertTrue(migrate());
        tx(() -> service.add(membership("p2", "B", "N", 200, 300)));
        assertEquals(0, overlappingPairs());
        assertEquals(1, legacyCollisions());
        assertFalse(restore());
        assertIndexes(false);
        assertEquals(2, active("N"));
        assertEquals(1, active("Y"));
        assertUniqueViolation(() -> direct("duplicate", "B", "Y", "ENABLED"));
    }

    /** 격리 H2의 두 번째 사용자는 대표가 선택인 협력자로 두고 과거 키만 설치한다. */
    private void prepareLegacySchema() {
        execute("update now_hr_user set user_division='CONTRACTOR' where oid='u2'");
        execute("drop index idx_now_hr_group_user_period");
        installLegacyIndex();
    }

    private void installLegacyIndex() {
        execute("create unique index uk_now_hr_group_user_comp_user_group on now_hr_group_user(user_oid, group_oid)");
    }

    /** 쓰기가 없는 테스트 DB에서 새 보호 장치를 설치한 다음 기존 키를 해제한다. */
    private boolean migrate() {
        if (missingRepresentatives() > 0 || duplicateRepresentatives() > 0 || overlappingPairs() > 0) {
            return false;
        }
        execute("create index idx_now_hr_group_user_period on now_hr_group_user"
                + "(user_oid, group_oid, org_yn, item_status, start_time, end_time)");
        installRepresentativeConstraint();
        execute("drop index uk_now_hr_group_user_comp_user_group");
        return true;
    }

    /** 기존 키는 비활성 행도 포함하므로 상태 조건 없이 집계하고 복원 가능할 때만 새 제약을 제거한다. */
    private boolean restore() {
        if (legacyCollisions() > 0) {
            return false;
        }
        installLegacyIndex();
        execute("drop index uk_now_hr_group_user_active_rep");
        execute("alter table now_hr_group_user drop column active_rep_user_oid");
        execute("drop index idx_now_hr_group_user_period");
        return true;
    }

    private void assertMembershipsUnchanged() {
        List<String> ids = tx(() -> em.createQuery("select r.oid from HrGroupUserEntity r order by r.oid", String.class)
                .getResultList());
        assertEquals(List.of("r1", "r2"), ids);
        assertEquals(1, active("Y"));
        assertEquals(1, active("N"));
        assertEquals(0, overlappingPairs());
        assertEquals(0, legacyCollisions());
    }

    private void assertIndexes(boolean legacy) {
        String indexes = "select count(*) from information_schema.indexes where table_schema='PUBLIC' "
                + "and table_name='NOW_HR_GROUP_USER' and index_name=";
        assertEquals(legacy ? 1 : 0, count(indexes + "'UK_NOW_HR_GROUP_USER_COMP_USER_GROUP'"));
        assertEquals(legacy ? 0 : 1, count(indexes + "'UK_NOW_HR_GROUP_USER_ACTIVE_REP'"));
        assertEquals(legacy ? 0 : 1, count(indexes + "'IDX_NOW_HR_GROUP_USER_PERIOD'"));
    }

    private long missingRepresentatives() {
        return count("""
                select count(*) from now_hr_user u
                where u.user_division='EMPLOYEE' and u.user_status='ACTIVE'
                  and not exists (select 1 from now_hr_group_user r
                    where r.user_oid=u.oid and r.org_yn='Y' and r.item_status='ENABLED')
                """);
    }

    private long duplicateRepresentatives() {
        return count("""
                select count(*) from (select user_oid from now_hr_group_user
                  where org_yn='Y' and item_status='ENABLED'
                  group by user_oid having count(*) > 1) conflicts
                """);
    }

    private long overlappingPairs() {
        return count("""
                select count(*) from now_hr_group_user a join now_hr_group_user b
                  on a.user_oid=b.user_oid and a.group_oid=b.group_oid and a.oid < b.oid
                where a.org_yn='N' and b.org_yn='N' and a.item_status='ENABLED' and b.item_status='ENABLED'
                  and a.start_time < coalesce(nullif(b.end_time,0),4102441199000)
                  and b.start_time < coalesce(nullif(a.end_time,0),4102441199000)
                """);
    }

    private long legacyCollisions() {
        return count("""
                select count(*) from (select user_oid, group_oid from now_hr_group_user
                  group by user_oid, group_oid having count(*) > 1) conflicts
                """);
    }

    private long count(String sql) {
        return tx(() -> ((Number) em.createNativeQuery(sql).getSingleResult()).longValue());
    }

    private void execute(String sql) {
        tx(() -> em.createNativeQuery(sql).executeUpdate());
    }

    private void direct(String oid, String group, String org, String status) {
        tx(() -> em.createNativeQuery(
                        "insert into now_hr_group_user(oid,user_oid,group_oid,org_yn,item_status,start_time,end_time) values(?1,'u1',?2,?3,?4,0,4102441199000)")
                .setParameter(1, oid)
                .setParameter(2, group)
                .setParameter(3, org)
                .setParameter(4, status)
                .executeUpdate());
    }

    private void assertUniqueViolation(Runnable action) {
        RuntimeException failure = assertThrows(RuntimeException.class, action::run);
        Throwable cause = failure;
        while (!(cause instanceof java.sql.SQLException) && cause.getCause() != null) {
            cause = cause.getCause();
        }
        assertEquals(
                "23505",
                org.junit.jupiter.api.Assertions.assertInstanceOf(java.sql.SQLException.class, cause)
                        .getSQLState());
    }
}
