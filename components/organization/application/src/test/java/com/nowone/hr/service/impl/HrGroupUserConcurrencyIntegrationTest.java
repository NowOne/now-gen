package com.nowone.hr.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.exception.CmException;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.service.HrGroupService;
import com.nowone.hr.service.HrUserMetaService;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class HrGroupUserConcurrencyIntegrationTest extends HrGroupUserIntegrationSupport {
    /** 대표가 없을 때 다른 두 부서를 동시에 등록해도 둘 다 성공하고 나중에 지정한 부서만 대표로 남는다. */
    @Test
    void concurrentRepresentatives() throws Exception {
        assertEquals(
                List.of("ok", "ok"), race(membership("r1", "A", "Y", 100, 200), membership("r2", "B", "Y", 100, 200)));
        assertEquals(1, active("Y"));
        assertEquals(1, active("N"));
        assertEquals(1, committed.size());
        assertEquals(currentGroup(), committed.getFirst().getDto().getGroupOid());
        verify(history).addEvent(any());
    }

    private String currentGroup() {
        return tx(() -> em.createQuery(
                        "select r.groupOid from HrGroupUserEntity r where r.userOid='u1' and r.orgYn='Y' and r.itemStatus='ENABLED'",
                        String.class)
                .getSingleResult());
    }

    /** 대표 해제 직후 저장을 중단하면 새 소속과 이력 없이 기존 대표가 복원된다. */
    @Test
    void rollbackAfterRelease() {
        tx(() -> service.add(membership("old", "A", "Y", 100, 200)));
        beforeInsert = () -> {
            assertEquals(0, active("Y"));
            throw new IllegalStateException("저장 중단");
        };
        IllegalStateException failure = assertThrows(
                IllegalStateException.class, () -> tx(() -> service.add(membership("new", "B", "Y", 100, 200))));
        assertEquals("저장 중단", failure.getMessage());
        assertTrue(published.isEmpty());
        assertRestored();
    }

    /** 서비스가 이벤트를 요청한 뒤 DB가 새 행을 거절해도 커밋 후 이력은 남지 않는다. */
    @Test
    void rollbackAtCommit() {
        tx(() -> service.add(membership("old", "A", "Y", 100, 200)));
        tx(() -> em.createNativeQuery(
                        "alter table now_hr_group_user add constraint ck_test_old_only check (group_oid <> 'B')")
                .executeUpdate());
        RuntimeException failure = assertThrows(
                RuntimeException.class, () -> tx(() -> service.add(membership("new", "B", "Y", 100, 200))));
        Throwable cause = failure;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        assertTrue(cause.getMessage().contains("CK_TEST_OLD_ONLY"));
        assertEquals(1, published.size());
        assertRestored();
    }

    private void assertRestored() {
        assertEquals("A", currentGroup());
        assertEquals(
                "old",
                tx(() -> em.createQuery("select r.oid from HrGroupUserEntity r", String.class)
                        .getSingleResult()));
        assertTrue(committed.isEmpty());
        verifyNoInteractions(history);
    }

    /** 같은 행의 부서만 바꾸면 활성 대표 한 건과 변경 이력 한 건을 유지한다. */
    @Test
    void changeDepartmentOnExistingRow() {
        tx(() -> service.add(membership("old", "A", "Y", 100, 200)));
        tx(() -> service.edit(HrGroupUser.DTO.builder().oid("old").groupOid("B").build()));
        assertEquals("B", currentGroup());
        assertEquals(0, active("N"));
        verify(history).addEvent(any());
    }

    /** 같은 부서의 다른 행이 대표가 되면 이전 대표는 일반 소속으로 남고 교체 이력은 없다. */
    @Test
    void promoteSameDepartment() {
        tx(() -> service.add(membership("old", "A", "Y", 100, 200)));
        tx(() -> service.add(membership("next", "A", "N", 100, 200)));
        tx(() -> service.edit(HrGroupUser.DTO.builder().oid("next").orgYn("Y").build()));
        assertEquals(
                "next",
                tx(() -> em.createQuery("select r.oid from HrGroupUserEntity r where r.orgYn='Y'", String.class)
                        .getSingleResult()));
        assertEquals(1, active("N"));
        verifyNoInteractions(history);
    }

    /** 한 시각이라도 겹치는 일반 소속은 먼저 커밋한 요청만 성공하고 다른 요청은 기간 오류로 거부한다. */
    @Test
    void concurrentOverlappingPeriods() throws Exception {
        assertEquals(
                List.of("ok", "periodOverlap"),
                race(membership("r1", "A", "N", 100, 200), membership("r2", "A", "N", 199, 300)));
        assertEquals(1, active("N"));
    }

    /** 대표를 일반 소속으로 남길 때 기존 기간과 충돌하면 교체 전체를 거절한다. */
    @Test
    void rejectConflictingDemotion() {
        tx(() -> service.add(membership("old", "A", "Y", 100, 200)));
        tx(() -> service.add(membership("other", "A", "N", 200, 300)));
        CmException failure =
                assertThrows(CmException.class, () -> tx(() -> service.add(membership("new", "B", "Y", 100, 200))));
        assertEquals("periodOverlap", failure.getMsgNameId());
        assertEquals("A", currentGroup());
        assertEquals(1, active("N"));
        verifyNoInteractions(history);
    }

    /** 과거 구간을 종료 처리할 때 새 종료가 다음 소속을 침범하면 거절한다. */
    @Test
    void rejectConflictingTermination() {
        tx(() -> service.add(membership("first", "A", "N", 100, 200)));
        tx(() -> service.add(membership("second", "A", "N", 200, 300)));
        CmException failure = assertThrows(
                CmException.class, () -> tx(() -> service.terminateAdditionalGroupRelation("first", 201L, "actor")));
        assertEquals("periodOverlap", failure.getMsgNameId());
        assertEquals(200L, tx(() -> service.get("first")).getEndTime());
    }

    /** 이전에 0으로 저장된 무기한 종료도 신규 일반 소속과 중복으로 판정한다. */
    @Test
    void rejectLegacyOpenEndOverlap() {
        tx(() -> service.add(membership("old", "A", "N", 100, 200)));
        tx(() -> em.createNativeQuery("update now_hr_group_user set end_time=0 where oid='old'")
                .executeUpdate());
        CmException failure =
                assertThrows(CmException.class, () -> tx(() -> service.add(membership("next", "A", "N", 200, 300))));
        assertEquals("periodOverlap", failure.getMsgNameId());
    }

    /** 연속하는 기간은 등록 순서가 뒤바뀌어도 둘 다 보존되며 자신의 기간을 다시 저장할 수 있다. */
    @Test
    void rejoinWithAdjacentPeriods() throws Exception {
        assertEquals(
                List.of("ok", "ok"),
                race(membership("later", "A", "N", 200, 300), membership("first", "A", "N", 100, 200)));
        tx(() -> service.edit(
                HrGroupUser.DTO.builder().oid("first").endTime(200L).build()));
        assertEquals(2, active("N"));
        assertEquals(200L, tx(() -> service.get("later")).getStartTime());
    }

    /** 비활성 행은 재가입을 막지 않지만 중복되는 기간으로 다시 활성화할 수 없다. */
    @Test
    void reactivationRechecksOverlap() {
        tx(() -> service.add(membership("old", "A", "N", 100, 200).toBuilder()
                .itemStatus("DISABLED")
                .build()));
        tx(() -> service.add(membership("new", "A", "N", 100, 200)));
        CmException conflict = assertThrows(
                CmException.class,
                () -> tx(() -> service.edit(HrGroupUser.DTO
                        .builder()
                        .oid("old")
                        .itemStatus("ENABLED")
                        .build())));
        assertEquals("periodOverlap", conflict.getMsgNameId());
        assertEquals("DISABLED", tx(() -> service.get("old")).getItemStatus());
    }

    /** 잠금 대기 전에 읽어 둔 시작 시각이 있어도 다른 트랜잭션의 최신 시작보다 이른 종료는 거절한다. */
    @Test
    void partialEditAfterAnotherCommit() throws Exception {
        tx(() -> service.add(membership("r", "A", "N", 100, 300)));
        CyclicBarrier read = new CyclicBarrier(2);
        CyclicBarrier updated = new CyclicBarrier(2);
        try (ExecutorService pool = Executors.newSingleThreadExecutor()) {
            Future<String> result = pool.submit(() -> {
                try {
                    tx(() -> {
                        assertEquals(100L, service.get("r").getStartTime());
                        await(read);
                        await(updated);
                        return service.edit(
                                HrGroupUser.DTO.builder().oid("r").endTime(150L).build());
                    });
                    return "ok";
                } catch (CmException error) {
                    return error.getMsgNameId();
                }
            });
            await(read);
            tx(() -> service.edit(
                    HrGroupUser.DTO.builder().oid("r").startTime(200L).build()));
            await(updated);
            assertEquals("period", result.get(20, TimeUnit.SECONDS));
        }
        HrGroupUser.DTO current = tx(() -> service.get("r"));
        assertEquals(200L, current.getStartTime());
        assertEquals(300L, current.getEndTime());
    }

    /** 첫 사용자의 쓰기를 커밋하지 않은 동안에도 같은 부서의 다른 사용자는 먼저 커밋할 수 있다. */
    @Test
    void independentUsersCanCommitSeparately() throws Exception {
        CyclicBarrier inserted = new CyclicBarrier(2);
        CyclicBarrier release = new CyclicBarrier(2);
        try (ExecutorService pool = Executors.newSingleThreadExecutor()) {
            Future<HrGroupUser.DTO> first = pool.submit(() -> tx(() -> {
                HrGroupUser.DTO saved = service.add(membership("first", "A", "N", 100, 200));
                em.flush();
                await(inserted);
                await(release);
                return saved;
            }));
            await(inserted);
            try {
                HrGroupUser.DTO second = tx(() -> service.add(membership("second", "A", "N", 100, 200).toBuilder()
                        .userOid("u2")
                        .build()));
                assertEquals("u2", second.getUserOid());
            } finally {
                await(release);
            }
            assertEquals("u1", first.get(20, TimeUnit.SECONDS).getUserOid());
        }
    }

    /** 두 요청의 사용자 순서가 반대여도 일괄 작업을 완료하고, 뒤에서 충돌한 묶음은 앞 행까지 되돌린다. */
    @Test
    void oppositeBatchOrderAndAtomicFailure() throws Exception {
        HrGroupUser.DTO first = membership("a", "A", "N", 100, 200);
        HrGroupUser.DTO second =
                membership("b", "A", "N", 100, 200).toBuilder().userOid("u2").build();
        HrGroupUser.DTO third =
                second.toBuilder().oid("c").startTime(200L).endTime(300L).build();
        HrGroupUser.DTO fourth =
                first.toBuilder().oid("d").startTime(200L).endTime(300L).build();
        assertEquals(
                List.of("ok", "ok"),
                race(() -> service.addAll(List.of(first, second)), () -> service.addAll(List.of(third, fourth))));
        CmException conflict = assertThrows(
                CmException.class,
                () -> tx(() -> {
                    service.addAll(List.of(
                            membership("e", "B", "N", 100, 200),
                            first.toBuilder().oid("f").build()));
                    return null;
                }));
        assertEquals("periodOverlap", conflict.getMsgNameId());
        assertEquals(
                4L,
                tx(() -> em.createQuery("select count(r) from HrGroupUserEntity r", Long.class)
                        .getSingleResult()));
    }

    /** 일반 소속의 사용자를 바꿀 때 목적지 사용자의 동일 그룹·기간을 검사한다. */
    @Test
    void transferChecksNewOwner() {
        tx(() -> service.add(membership("a", "A", "N", 100, 200)));
        tx(() -> service.add(
                membership("b", "A", "N", 100, 200).toBuilder().userOid("u2").build()));
        CmException failure = assertThrows(
                CmException.class,
                () -> tx(() -> service.edit(
                        HrGroupUser.DTO.builder().oid("a").userOid("u2").build())));
        assertEquals("periodOverlap", failure.getMsgNameId());
        assertEquals("u1", tx(() -> service.get("a")).getUserOid());
    }

    /** 상태를 생략하면 저장 시 활성 상태가 되므로 기존 일반 소속과의 기간 충돌을 검사한다. */
    @Test
    void statusOmittedDoesNotBypassOverlap() {
        tx(() -> service.add(membership("first", "A", "N", 100, 200)));
        CmException failure = assertThrows(
                CmException.class,
                () -> tx(() -> service.add(membership("next", "A", "N", 199, 300).toBuilder()
                        .itemStatus(null)
                        .build())));
        assertEquals("periodOverlap", failure.getMsgNameId());
        assertEquals(1, active("N"));
    }

    /** 지원하지 않는 상태로 검증을 피한 뒤 기존 활성 상태로 저장할 수 없도록 한다. */
    @Test
    void statusInvalidDoesNotBypassOverlap() {
        tx(() -> service.add(membership("first", "A", "N", 100, 200)));
        tx(() -> service.add(membership("next", "A", "N", 200, 300)));
        CmException failure = assertThrows(
                CmException.class,
                () -> tx(() -> service.edit(HrGroupUser.DTO
                        .builder()
                        .oid("next")
                        .startTime(199L)
                        .itemStatus("INVALID")
                        .build())));
        assertEquals("itemStatus", failure.getMsgNameId());
        assertEquals(200L, tx(() -> service.get("next")).getStartTime());
    }

    /** 시작과 퇴사 시각이 같으면 유효했던 시간이 없으므로 빈 구간으로 자르지 않고 소속을 무효화한다. */
    @Test
    void exitAtStart() {
        tx(() -> service.add(membership("first", "A", "N", 100, 200)));
        tx(() -> service.cleanupForOut("u1", 100L, "actor"));
        HrGroupUser.DTO row = tx(() -> service.get("first"));
        assertEquals("DISABLED", row.getItemStatus());
        assertEquals(200L, row.getEndTime());
    }

    /** 시스템 계정 등록과 기본 소속 생성이 한 트랜잭션일 때 새 사용자 행을 잠글 수 있어야 한다. */
    @Test
    void systemAccountCreatesOnlyOrdinaryMembership() {
        tx(() -> usersService.add(HrUser.DTO
                .builder()
                .oid("system")
                .userId("system")
                .userName("system")
                .division("SYSTEM")
                .userStatus("ACTIVE")
                .itemStatus("ENABLED")
                .deptOid("A")
                .build()));
        assertEquals(
                "N",
                tx(() -> em.createQuery(
                                "select r.orgYn from HrGroupUserEntity r where r.userOid='system'", String.class)
                        .getSingleResult()));
        verifyNoInteractions(history);
    }

    /** 입사 확정은 대표를 한 건 만들고 퇴사 정리는 과거 일반 소속을 보존하며 진행 구간만 단축한다. */
    @Test
    void admissionAndCleanup() {
        tx(() -> em.createNativeQuery("update now_hr_user set user_status='INIT' where oid='u1'")
                .executeUpdate());
        HrGroupService groups = mock(HrGroupService.class);
        when(groups.get("A"))
                .thenReturn(HrGroup.DTO
                        .builder()
                        .oid("A")
                        .itemStatus("ENABLED")
                        .groupType("DEPT")
                        .build());
        DefaultHrUserStatusService status = new DefaultHrUserStatusService(
                users, service, mock(HrUserMetaService.class), groups, usersService, publisher);
        tx(() -> status.confirmAdmission("u1", "A", "actor"));
        assertEquals("A", currentGroup());
        tx(() -> service.add(membership("past", "B", "N", 100, 200)));
        tx(() -> service.add(membership("now", "B", "N", 200, 300)));
        tx(() -> service.add(membership("future", "B", "N", 300, 400)));
        assertEquals(2, tx(() -> service.cleanupForOut("u1", 250L, "actor")).size());
        assertEquals(200L, tx(() -> service.get("past")).getEndTime());
        assertEquals(250L, tx(() -> service.get("now")).getEndTime());
        assertEquals("DISABLED", tx(() -> service.get("future")).getItemStatus());
    }

    /** null 종료는 무기한으로 보며 기준값에 맞닿는 기간은 중복에서 제외한다. */
    @Test
    void legacyNullEndBoundary() {
        tx(() -> service.add(membership("old", "A", "N", 100, 200)));
        tx(() -> em.createNativeQuery("update now_hr_group_user set end_time=null where oid='old'")
                .executeUpdate());
        long end = CmConst.Date.END_TIME;
        CmException failure = assertThrows(
                CmException.class, () -> tx(() -> service.add(membership("over", "A", "N", end - 1, end))));
        assertEquals("periodOverlap", failure.getMsgNameId());
        tx(() -> service.add(membership("edge", "A", "N", end, end + 1)));
        assertEquals(2, active("N"));
    }

    /** 두 활성 대표가 이미 있으면 임의로 해제하지 않고 요청 전체를 중단한다. */
    @Test
    void rejectCorruptRepresentatives() {
        tx(() -> service.add(membership("a", "A", "N", 100, 200)));
        tx(() -> service.add(membership("b", "B", "N", 100, 200)));
        tx(() -> em.createNativeQuery("update now_hr_group_user set org_yn='Y'").executeUpdate());
        CmException failure =
                assertThrows(CmException.class, () -> tx(() -> service.add(membership("c", "A", "Y", 100, 200))));
        assertEquals("orgYn", failure.getMsgNameId());
        assertEquals(2, active("Y"));
        verifyNoInteractions(history);
    }

    /** 재가입은 앞 구간부터 등록할 때와 뒤 구간부터 등록할 때 모두 원래 경계를 유지한다. */
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(booleans = {true, false})
    void adjacentInBothOrders(boolean reverse) {
        HrGroupUser.DTO early = membership("early", "A", "N", 100, 200);
        HrGroupUser.DTO late = membership("late", "A", "N", 200, 300);
        tx(() -> service.add(reverse ? late : early));
        tx(() -> service.add(reverse ? early : late));
        assertEquals(200L, tx(() -> service.get("early")).getEndTime());
        assertEquals(200L, tx(() -> service.get("late")).getStartTime());
    }

    private List<String> race(HrGroupUser.DTO first, HrGroupUser.DTO second) throws Exception {
        return race(() -> service.add(first), () -> service.add(second));
    }

    private List<String> race(Runnable first, Runnable second) throws Exception {
        CyclicBarrier start = new CyclicBarrier(2);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<String> left = pool.submit(() -> register(start, first));
            Future<String> right = pool.submit(() -> register(start, second));
            return List.of(left.get(25, TimeUnit.SECONDS), right.get(25, TimeUnit.SECONDS)).stream()
                    .sorted()
                    .toList();
        }
    }

    private String register(CyclicBarrier start, Runnable request) {
        try {
            tx(() -> {
                await(start);
                request.run();
                return null;
            });
            return "ok";
        } catch (CmException e) {
            return e.getMsgNameId();
        }
    }

    private static void await(CyclicBarrier barrier) {
        try {
            barrier.await(10, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new AssertionError("두 요청이 동기화 지점에 도달하지 못함", e);
        }
    }
}
