package com.nowone.hr.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.persistence.jpa.entity.HrGroupEntity;
import com.nowone.hr.persistence.jpa.entity.HrUserEntity;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Root;
import java.io.IOException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.hibernate.Session;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

/** 운영 스키마를 건드리지 않고 실제 유일 키가 있는 H2에서 일반 수정과 전용 이동을 비교한다. */
class HrGroupOrderIntegrationTest extends HrGroupUserIntegrationSupport {
    private DefaultHrGroupService moving;

    /** B와 자손 C를 한 단계 깊은 D로 옮길 수 있도록 두 트리와 연속 순번의 형제를 만든다. */
    @BeforeEach
    void prepareTree() throws IOException {
        moving = serviceWithPathQuery(publisher);
        tx(() -> {
            place("A", null, "/A", 0, 0L);
            place("B", "A", "/A/B", 1, 3L);
            place("C", "B", "/A/B/C", 2, 0L);
            place("R", null, "/R", 0, 1L);
            place("D", "R", "/R/D", 1, 0L);
            place("E", "D", "/R/D/E", 2, 0L);
            place("F", "D", "/R/D/F", 2, 1L);
            return null;
        });
    }

    /** 서비스 검증을 건너뛰고 F를 E와 같은 순번으로 저장해 DB 자체의 거부를 확인한다. */
    @Test
    void rejectsDuplicatePosition() {
        installKeys();
        assertDuplicate(() -> em.find(HrGroupEntity.class, "F").setSortOrder(0L));
        assertEquals(1L, position("F").order());
    }

    /** 비활성 E도 순번 3을 점유하면 B의 이름과 자손 경로까지 변경되지 않아야 한다. */
    @Test
    void rejectsDisabledSibling() {
        installKeys();
        tx(() -> {
            HrGroupEntity sibling = em.find(HrGroupEntity.class, "E");
            sibling.setSortOrder(3L);
            sibling.setItemStatus("DISABLED");
            return null;
        });

        CmException error = assertThrows(CmException.class, () -> tx(() -> move("B")));

        assertEquals(CmErrorCode.ALREADY_REGISTERED_VALUE.getErrorId(), error.getErrorId());
        assertEquals("sortOrder", error.getMsgNameId());
        assertOriginal();
        assertEquals(3L, position("E").order());
        assertTrue(pathUpdates.isEmpty());
        assertTrue(groupPublished.isEmpty());
        assertTrue(groupCommitted.isEmpty());
    }

    /** D의 0번은 사용 중이지만 B의 기존 3번은 비어 있어야 일반 이동이 성공한다. */
    @Test
    void keepsFreeOrder() {
        installKeys();
        tx(() -> move("B"));
        assertMoved(3L, "전략");
        assertEvent(HrGroup.Event.EDIT);
    }

    /** 부모가 A로 같으면 B 자신의 순번을 점유 충돌로 보지 않고 이름만 바꾼다. */
    @Test
    void keepsOwnOrder() {
        installKeys();
        tx(() -> moving.edit(request("B", "A")));
        assertEquals(new Position("A", "/A/B", 1, 3L, "전략"), position("B"));
        assertEquals(new Position("B", "/A/B/C", 2, 0L, "C"), position("C"));
        assertTrue(pathUpdates.isEmpty());
        assertEvent(HrGroup.Event.EDIT);
    }

    /** 전용 명령으로 B를 맨 앞에 넣으면 연속된 E와 F가 순서를 유지하며 한 칸씩 밀린다. */
    @Test
    void insertsFirst() {
        installKeys();
        tx(() -> moving.changeParentOrder("B", "D", null));
        assertMoved(0L, "B");
        assertEquals(1L, position("E").order());
        assertEquals(2L, position("F").order());
        assertEvent(HrGroup.Event.PATH_CHANGE);
    }

    /** E 다음에 B를 넣을 때 E는 그대로 두고 F부터 밀어야 한다. */
    @Test
    void insertsAfterSibling() {
        installKeys();
        tx(() -> moving.changeParentOrder("B", "D", "E"));
        assertMoved(1L, "B");
        assertEquals(0L, position("E").order());
        assertEquals(2L, position("F").order());
        assertEvent(HrGroup.Event.PATH_CHANGE);
    }

    /** 같은 부모에서 F를 맨 앞으로 올릴 때 하위 경로와 변경 이벤트는 건드리지 않는다. */
    @Test
    void reordersSiblings() {
        installKeys();
        tx(() -> moving.changeParentOrder("F", "D", null));
        assertEquals(new Position("D", "/R/D/F", 2, 0L, "F"), position("F"));
        assertEquals(new Position("D", "/R/D/E", 2, 1L, "E"), position("E"));
        assertTrue(pathUpdates.isEmpty());
        assertTrue(groupPublished.isEmpty());
        assertTrue(groupCommitted.isEmpty());
    }

    /** 루트 맨 앞에 B를 넣으면 부모는 NULL이고 기존 루트만 밀리며 C도 한 단계 올라간다. */
    @Test
    void movesToRoot() {
        installKeys();
        tx(() -> moving.changeParentOrder("B", null, null));
        assertEquals(new Position(null, "/B", 0, 0L, "B"), position("B"));
        assertEquals(new Position("B", "/B/C", 1, 0L, "C"), position("C"));
        assertEquals(1L, position("A").order());
        assertEquals(2L, position("R").order());
        assertEquals(0L, position("D").order());
        assertEquals(List.of("B"), pathUpdates);
        assertEvent(HrGroup.Event.PATH_CHANGE);
    }

    /** B가 D를 잠근 동안 다른 출발지의 X도 D에 진입시키고 패자의 트리와 커밋 결과를 대조한다. */
    @Test
    void concurrentMoves() throws Exception {
        installKeys();
        tx(() -> {
            place("X", "R", "/R/X", 1, 3L);
            place("Y", "X", "/R/X/Y", 2, 0L);
            return null;
        });
        CountDownLatch firstMoved = new CountDownLatch(1);
        CountDownLatch secondEntered = new CountDownLatch(1);
        // 두 번째 요청이 실제 목적지 잠금 호출에 도달할 때까지 첫 번째 트랜잭션을 열어 둔다.
        beforeGroupLock = () -> {
            if (firstMoved.getCount() == 0) {
                secondEntered.countDown();
            }
        };
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<HrGroup.DTO> winner = pool.submit(() -> tx(() -> {
                HrGroup.DTO saved = move("B");
                em.flush();
                firstMoved.countDown();
                await(secondEntered);
                return saved;
            }));
            Future<CmException> loser = pool.submit(() -> {
                await(firstMoved);
                return assertThrows(CmException.class, () -> tx(() -> move("X")));
            });
            assertEquals("B", winner.get(15, TimeUnit.SECONDS).getOid());
            CmException error = loser.get(15, TimeUnit.SECONDS);
            assertEquals("sortOrder", error.getMsgNameId());
            assertEquals(CmErrorCode.ALREADY_REGISTERED_VALUE.getErrorId(), error.getErrorId());
        }

        long occupied = tx(() -> groups.count(SearchParam.builder()
                .addColumn("parentOid", "D")
                .addColumn("sortOrder", 3L)
                .build()));
        assertEquals(1L, occupied);
        assertMoved(3L, "전략");
        assertEquals(new Position("R", "/R/X", 1, 3L, "X"), position("X"));
        assertEquals(new Position("X", "/R/X/Y", 2, 0L, "Y"), position("Y"));
        assertEvent(HrGroup.Event.EDIT);
    }

    private void await(CountDownLatch signal) {
        try {
            assertTrue(signal.await(10, TimeUnit.SECONDS));
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new AssertionError(interrupted);
        }
    }

    /** 일반 이동과 전용 맨 앞 삽입의 실제 쓰기를 확인한 뒤 예외를 내면 형제·자손·커밋 후 처리가 모두 복원된다. */
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void rollsBackTree(boolean dedicated) {
        installKeys();
        IllegalStateException stop = new IllegalStateException("하위 경로 갱신 후 강제 실패");
        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> tx(() -> {
                    if (dedicated) {
                        moving.changeParentOrder("B", "D", null);
                    } else {
                        move("B");
                    }
                    em.flush();
                    em.clear();
                    assertMoved(dedicated ? 0L : 3L, dedicated ? "B" : "전략");
                    assertEquals(dedicated ? 1L : 0L, position("E").order());
                    assertEquals(dedicated ? 2L : 1L, position("F").order());
                    throw stop;
                }));

        assertSame(stop, error);
        assertOriginal();
        assertEquals(new Position("D", "/R/D/E", 2, 0L, "E"), position("E"));
        assertEquals(new Position("D", "/R/D/F", 2, 1L, "F"), position("F"));
        assertEquals(1, groupPublished.size());
        assertEquals(
                dedicated ? HrGroup.Event.PATH_CHANGE : HrGroup.Event.EDIT,
                groupPublished.getFirst().getEventType());
        assertTrue(groupCommitted.isEmpty());
    }

    /** 초기 스키마에서는 네 업무 키가 없어 합성 중복이 저장되고, 키별 집계가 각 한 묶음을 찾아야 한다. */
    @Test
    void detectsExistingDuplicates() {
        assertEquals(Set.of(List.of("OID")), uniqueKeys("NOW_HR_GROUP"));
        assertEquals(Set.of(List.of("OID")), uniqueKeys("NOW_HR_USER"));
        tx(() -> {
            HrGroupEntity sibling = em.find(HrGroupEntity.class, "F");
            sibling.setSortOrder(0L);
            sibling.setGroupId("E");
            em.find(HrUserEntity.class, "u2").setUserId("u1");
            em.find(HrUserEntity.class, "u1").setUserEmailHash("synthetic");
            em.find(HrUserEntity.class, "u2").setUserEmailHash("synthetic");
            return null;
        });

        assertEquals(1, duplicates(HrGroupEntity.class, "parentOid", "sortOrder"));
        assertEquals(1, duplicates(HrGroupEntity.class, "groupType", "groupId"));
        assertEquals(1, duplicates(HrUserEntity.class, "userId"));
        assertEquals(1, duplicates(HrUserEntity.class, "userEmailHash"));
    }

    /** 중복이 없는 별도 DB에 네 유일 키를 적용하고 열 순서와 각 키의 실제 중복 거절을 확인한다. */
    @Test
    void enforcesBusinessKeys() {
        installKeys();
        assertEquals(
                Set.of(List.of("OID"), List.of("PARENT_OID", "SORT_ORDER"), List.of("GROUP_TYPE", "GROUP_ID")),
                uniqueKeys("NOW_HR_GROUP"));
        assertEquals(Set.of(List.of("OID"), List.of("USER_ID"), List.of("USER_EMAIL_HASH")), uniqueKeys("NOW_HR_USER"));
        assertDuplicate(() -> em.find(HrGroupEntity.class, "F").setGroupId("E"));
        assertDuplicate(() -> em.find(HrUserEntity.class, "u2").setUserId("u1"));
        tx(() -> {
            em.find(HrUserEntity.class, "u1").setUserEmailHash("synthetic");
            return null;
        });
        assertDuplicate(() -> em.find(HrUserEntity.class, "u2").setUserEmailHash("synthetic"));
    }

    /** H2에서 루트의 같은 순번, 한 부모 아래 NULL 순번과 사용자 NULL 해시가 각각 두 번 저장되는지 확인한다. */
    @Test
    void distinguishesNullKeys() {
        installKeys();
        tx(() -> {
            em.find(HrGroupEntity.class, "R").setSortOrder(0L);
            em.find(HrGroupEntity.class, "E").setSortOrder(null);
            em.find(HrGroupEntity.class, "F").setSortOrder(null);
            return null;
        });
        assertEquals(2, duplicates(HrGroupEntity.class, "parentOid", "sortOrder"));
        assertEquals(1, duplicates(HrUserEntity.class, "userEmailHash"));
        assertEquals(new Position(null, "/R", 0, 0L, "R"), position("R"));
        assertEquals(new Position("D", "/R/D/E", 2, null, "E"), position("E"));
        assertEquals(new Position("D", "/R/D/F", 2, null, "F"), position("F"));
    }

    /** H2가 자동 부여한 인덱스 이름과 무관하게 실제 유일 인덱스의 순서 있는 열 조합을 읽는다. */
    private Set<List<String>> uniqueKeys(String table) {
        return tx(() -> em.unwrap(Session.class).doReturningWork(connection -> {
            Map<String, List<String>> keys = new HashMap<>();
            try (ResultSet rows = connection.getMetaData().getIndexInfo(null, "PUBLIC", table, true, false)) {
                while (rows.next()) {
                    keys.computeIfAbsent(rows.getString("INDEX_NAME"), key -> new ArrayList<>())
                            .add(rows.getString("COLUMN_NAME"));
                }
            }
            return Set.copyOf(keys.values());
        }));
    }

    /** 합성 자료에서 NULL도 묶어 세어 유일 키로 차단되지 않는 중복과 일반 중복을 각 검사에서 구분한다. */
    private int duplicates(Class<?> entity, String... fields) {
        return tx(() -> {
            CriteriaBuilder builder = em.getCriteriaBuilder();
            CriteriaQuery<Long> query = builder.createQuery(Long.class);
            Root<?> row = query.from(entity);
            Expression<Long> count = builder.count(row);
            List<Expression<?>> columns = new ArrayList<>();
            for (String field : fields) {
                columns.add(row.get(field));
            }
            query.select(count).groupBy(columns).having(builder.gt(count, 1L));
            return em.createQuery(query).getResultList().size();
        });
    }

    private HrGroup.DTO move(String oid) {
        return moving.edit(request(oid, "D"));
    }

    private HrGroup.DTO request(String oid, String parent) {
        return HrGroup.DTO
                .builder()
                .oid(oid)
                .parentOid(parent)
                .sortOrder(0L)
                .groupName("전략")
                .build();
    }

    private void assertOriginal() {
        assertEquals(new Position("A", "/A/B", 1, 3L, "B"), position("B"));
        assertEquals(new Position("B", "/A/B/C", 2, 0L, "C"), position("C"));
    }

    private void assertMoved(long order, String name) {
        assertEquals(new Position("D", "/R/D/B", 2, order, name), position("B"));
        assertEquals(new Position("B", "/R/D/B/C", 3, 0L, "C"), position("C"));
        assertEquals(List.of("B"), pathUpdates);
    }

    private void assertEvent(String type) {
        assertEquals(1, groupPublished.size());
        assertEquals(groupPublished, groupCommitted);
        assertEquals(type, groupCommitted.getFirst().getEventType());
        assertEquals("B", groupCommitted.getFirst().getDto().getOid());
    }

    private void installKeys() {
        tx(() -> {
            em.unwrap(Session.class)
                    .doWork(connection -> ScriptUtils.executeSqlScript(
                            connection, new ClassPathResource("hr/group-order/unique-keys-h2.sql")));
            return null;
        });
    }

    /** 23505로 거부된 경우만 중복으로 인정해 다른 트랜잭션 오류와 구분한다. */
    private void assertDuplicate(Runnable change) {
        Throwable failure = assertThrows(
                RuntimeException.class,
                () -> tx(() -> {
                    change.run();
                    em.flush();
                    return null;
                }));
        while (failure.getCause() != null && !(failure instanceof SQLException)) {
            failure = failure.getCause();
        }
        assertTrue(failure instanceof SQLException, failure.toString());
        assertEquals("23505", ((SQLException) failure).getSQLState());
    }

    private void place(String oid, String parent, String path, int depth, Long order) {
        HrGroupEntity row = em.find(HrGroupEntity.class, oid);
        boolean fresh = row == null;
        if (fresh) {
            row = new HrGroupEntity();
            row.setOid(oid);
            row.setGroupId(oid);
            row.setGroupName(oid);
            row.setGroupType("DEPT");
        }
        row.setParentOid(parent);
        row.setFullPath(path);
        row.setNodeDepth(depth);
        row.setSortOrder(order);
        if (fresh) {
            em.persist(row);
        }
    }

    private record Position(String parent, String path, int depth, Long order, String name) {}

    private Position position(String oid) {
        return tx(() -> {
            HrGroup.DTO row = groups.get(oid);
            return new Position(
                    row.getParentOid(), row.getFullPath(), row.getNodeDepth(), row.getSortOrder(), row.getGroupName());
        });
    }
}
