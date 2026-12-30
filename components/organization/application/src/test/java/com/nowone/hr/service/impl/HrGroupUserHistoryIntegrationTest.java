package com.nowone.hr.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.nowone.cm.constant.CmConst;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.share.cmm.dto.ShareHistory;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class HrGroupUserHistoryIntegrationTest extends HrGroupUserIntegrationSupport {

    /** 대표 해제와 복수 예약이 한 번에 커밋될 때 시작 경계와 이미 종료된 행을 이력에서 제외한다. */
    @Test
    void commitsEachEligibleChangeOnce() {
        tx(() -> service.add(membership("dept", "A", "Y", 100, 600)));
        tx(() -> service.add(membership("past", "B", "N", 100, 200)));
        tx(() -> service.add(membership("boundary", "B", "N", 200, 300)));
        tx(() -> service.add(membership("later", "B", "N", 300, 400)));
        tx(() -> service.add(membership("last", "B", "N", 400, 500)));
        tx(() -> {
            List<HrGroupUser.DTO> changed = service.cleanupForOut("u1", 200L, "actor");
            verifyNoInteractions(history);
            return changed;
        });

        ArgumentCaptor<ShareHistory.DTO> captor = ArgumentCaptor.forClass(ShareHistory.DTO.class);
        verify(history, times(3)).addEvent(captor.capture());
        List<ShareHistory.DTO> rows = captor.getAllValues();
        assertThat(rows).extracting(ShareHistory.DTO::getOid).doesNotHaveDuplicates();
        assertThat(rows).allSatisfy(row -> {
            assertThat(row.getActorUserOid()).isEqualTo("actor");
            assertThat(row.getTargetOid()).isEqualTo("u1");
        });
        assertThat(rows)
                .filteredOn(row -> HrGroupUser.Event.REPRESENTATIVE_DEPT_CHANGE.equals(row.getActionType()))
                .singleElement()
                .satisfies(row -> {
                    assertThat(row.getTargetKey1()).isEqualTo("A");
                    assertThat(row.getTargetKey2()).isNull();
                });
        assertThat(rows)
                .filteredOn(row -> HrGroupUser.Event.FUTURE_RESERVED_RELATION_INVALIDATED.equals(row.getActionType()))
                .extracting(ShareHistory.DTO::getTargetKey1)
                .containsExactlyInAnyOrder("later", "last");
        assertThat(tx(() -> service.get("boundary")).getItemStatus()).isEqualTo("DISABLED");
        assertThat(tx(() -> service.get("past")).getItemStatus()).isEqualTo("ENABLED");
    }

    /** 퇴사 처리가 발행 후 실패하면 대표와 미래 예약이 그대로 남고 두 이력 모두 저장되지 않는다. */
    @Test
    void rollsBackAllMembershipHistory() {
        tx(() -> service.add(membership("dept", "A", "Y", 100, 600)));
        tx(() -> service.add(membership("later", "B", "N", 300, 400)));
        assertThatThrownBy(() -> tx(() -> {
                    service.cleanupForOut("u1", 200L, "actor");
                    throw new IllegalStateException("퇴사 취소");
                }))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("퇴사 취소");
        assertThat(published).hasSize(2);
        assertThat(committed).isEmpty();
        assertThat(tx(() -> service.get("dept")).getItemStatus()).isEqualTo("ENABLED");
        assertThat(tx(() -> service.get("later")).getItemStatus()).isEqualTo("ENABLED");
        verifyNoInteractions(history);
    }

    /** 첫 예약 이력의 장애가 계속돼도 실제 OUT과 두 건의 무효화가 커밋되고 다음 이력까지 처리한다. */
    @Test
    void preservesExitAndProcessesNextReservation() {
        long future = CmConst.Date.END_TIME - 1000;
        tx(() -> service.add(membership("one", "A", "N", future, 0)));
        tx(() -> service.add(membership("two", "B", "N", future, 0)));
        doThrow(new IllegalStateException("첫 시도"), new IllegalStateException("두 번째"), new IllegalStateException("세 번째"))
                .doNothing()
                .when(history)
                .addEvent(any());

        tx(() -> usersService.edit(HrUser.DTO
                .builder()
                .oid("u1")
                .userStatus("OUT")
                .updateUser("hr")
                .build()));

        assertThat(tx(() -> users.get("u1", false)).getUserStatus()).isEqualTo("OUT");
        assertThat(tx(() -> service.get("one")).getItemStatus()).isEqualTo("DISABLED");
        assertThat(tx(() -> service.get("two")).getItemStatus()).isEqualTo("DISABLED");
        ArgumentCaptor<ShareHistory.DTO> captor = ArgumentCaptor.forClass(ShareHistory.DTO.class);
        verify(history, times(4)).addEvent(captor.capture());
        List<ShareHistory.DTO> attempts = captor.getAllValues();
        assertThat(attempts.subList(0, 3))
                .extracting(ShareHistory.DTO::getOid)
                .containsOnly(attempts.getFirst().getOid());
        assertThat(attempts.getLast().getOid()).isNotEqualTo(attempts.getFirst().getOid());
        assertThat(attempts).extracting(ShareHistory.DTO::getTargetKey1).containsOnly("one", "two");
    }
}
