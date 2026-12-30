package com.nowone.hr.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.persistence.HrGroupUserRepository;
import com.nowone.hr.persistence.jpa.entity.HrGroupEntity;
import com.nowone.hr.service.validator.HrGroupValidator;
import java.io.IOException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

class HrGroupPartialEditIntegrationTest extends HrGroupUserIntegrationSupport {
    private final EventPublisher groupEvents = mock(EventPublisher.class);
    private DefaultHrGroupService groupService;

    @BeforeEach
    void prepareTree() {
        HrGroupValidator validator = new HrGroupValidator(groups, mock(HrGroupUserRepository.class));
        groupService = new DefaultHrGroupService(() -> "unused", groups, groupEvents, validator);

        // 기존 A와 B에 자손 C를 연결해 B만 루트 경로로 바뀌는 회귀를 검출한다.
        tx(() -> {
            HrGroupEntity root = em.find(HrGroupEntity.class, "A");
            root.setFullPath("/A");
            root.setNodeDepth(0);
            HrGroupEntity child = em.find(HrGroupEntity.class, "B");
            child.setParentOid("A");
            child.setFullPath("/A/B");
            child.setNodeDepth(1);
            child.setSortOrder(7L);

            HrGroupEntity leaf = new HrGroupEntity();
            leaf.setOid("C");
            leaf.setGroupId("C");
            leaf.setGroupName("C");
            leaf.setGroupType("DEPT");
            leaf.setParentOid("B");
            leaf.setFullPath("/A/B/C");
            leaf.setNodeDepth(2);
            leaf.setSortOrder(3L);
            em.persist(leaf);
            persistRoot("D", "DEPT");
            persistRoot("V", "VG");
            return null;
        });
    }

    /** 부모를 생략하고 이름만 바꾸면 커밋 후 재조회한 부서와 EDIT 전후 값 모두 기존 위치를 유지한다. */
    @Test
    void commitsNameOnly() {
        HrGroup.DTO saved = tx(this::rename);

        // 수정 트랜잭션의 관리 객체를 재사용하지 않고 실제 저장값을 확인한다.
        HrGroup.DTO stored = tx(() -> groups.get("B"));
        assertChild(stored, "전략");
        assertChild(saved, stored.getGroupName());
        assertLeaf();
        ArgumentCaptor<HrGroup.Event> event = ArgumentCaptor.forClass(HrGroup.Event.class);
        verify(groupEvents).publish(event.capture());
        assertEquals(HrGroup.Event.EDIT, event.getValue().getEventType());
        assertChild(event.getValue().getBeforeDTO(), "B");
        assertChild(event.getValue().getDto(), stored.getGroupName());
    }

    /** 변경을 DB에 반영한 뒤 강제로 중단하면 이름이 복원되고 자식과 자손의 경로도 유지된다. */
    @Test
    void rollsBackAfterFlush() {
        IllegalStateException failure = assertThrows(
                IllegalStateException.class,
                () -> tx(() -> {
                    rename();
                    em.flush();
                    em.clear();
                    assertChild(groups.get("B"), "전략");
                    throw new IllegalStateException("수정 중단");
                }));

        assertEquals("수정 중단", failure.getMessage());
        assertChild(tx(() -> groups.get("B")), "B");
        assertLeaf();
    }

    /** B를 실제 대표 부서로 지정하고 B의 비활성화·삭제와 상위 A의 비활성화를 거부한 뒤 별도 트랜잭션에서 재조회한다. */
    @ParameterizedTest(name = "rejectsRepresentativeStatusChange({index})")
    @CsvSource({"B,DISABLED", "B,DELETED", "A,DISABLED"})
    void rejectsRepresentativeStatusChange(String oid, String status) {
        HrGroupUser.DTO representative = tx(() -> service.add(membership("rep", "B", "Y", 0, 0)));
        HrGroup.DTO input = HrGroup.DTO.builder().oid(oid).itemStatus(status).build();

        CmException error = assertThrows(CmException.class, () -> tx(() -> groupService.edit(input)));

        assertEquals("itemStatus", error.getMsgNameId());
        verifyNoInteractions(groupEvents);
        tx(() -> {
            assertEquals("ENABLED", groups.get("A").getItemStatus());
            assertEquals("ENABLED", groups.get("B").getItemStatus());
            assertEquals("ENABLED", groups.get("C").getItemStatus());
            HrGroupUser.DTO stored = service.get(representative.getOid());
            assertEquals(representative.getOid(), stored.getOid());
            assertEquals("u1", stored.getUserOid());
            assertEquals("B", stored.getGroupOid());
            assertEquals("Y", stored.getOrgYn());
            assertEquals("ENABLED", stored.getItemStatus());
            return null;
        });
    }

    /** 화면이 기존 활성 상태를 함께 보내도 이름 변경만 커밋되고 상태와 자손이 유지되며 EDIT 한 건만 발행된다. */
    @Test
    void commitsRenameWithSameStatus() {
        HrGroup.DTO input = HrGroup.DTO
                .builder()
                .oid("B")
                .groupName("전략")
                .itemStatus("ENABLED")
                .build();

        tx(() -> groupService.edit(input));

        HrGroup.DTO stored = tx(() -> groups.get("B"));
        assertChild(stored, "전략");
        assertEquals("ENABLED", stored.getItemStatus());
        assertLeaf();
        ArgumentCaptor<HrGroup.Event> event = ArgumentCaptor.forClass(HrGroup.Event.class);
        verify(groupEvents).publish(event.capture());
        assertEquals(HrGroup.Event.EDIT, event.getValue().getEventType());
        assertEquals("B", event.getValue().getBeforeDTO().getGroupName());
        assertEquals("전략", event.getValue().getDto().getGroupName());
    }

    /** 대표가 없는 부서도 이름과 상태를 함께 바꾸면 일반 수정을 거부하고 이름조차 저장하지 않는다. */
    @Test
    void rejectsCombinedRenameAndDisable() {
        HrGroup.DTO input = HrGroup.DTO
                .builder()
                .oid("B")
                .groupName("전략")
                .itemStatus("DISABLED")
                .build();

        // 호출자가 예외를 처리하고 트랜잭션을 끝내도 거부 전에 일부 필드가 변경되지 않아야 한다.
        CmException error = tx(() -> assertThrows(CmException.class, () -> groupService.edit(input)));

        assertEquals("itemStatus", error.getMsgNameId());
        HrGroup.DTO stored = tx(() -> groups.get("B"));
        assertChild(stored, "B");
        assertEquals("ENABLED", stored.getItemStatus());
        assertLeaf();
        verifyNoInteractions(groupEvents);
    }

    /** 부모를 바꾸지 않아도 기존 부서 B를 가상그룹으로 바꾸는 요청은 이름까지 저장하지 않고 거부한다. */
    @Test
    void rejectsGroupTypeChange() {
        HrGroup.DTO input =
                HrGroup.DTO.builder().oid("B").groupType("VG").groupName("프로젝트").build();

        CmException error = tx(() -> assertThrows(CmException.class, () -> groupService.edit(input)));

        assertEquals(CmErrorCode.TYPE_MISMATCH.getErrorId(), error.getErrorId());
        HrGroup.DTO stored = tx(() -> groups.get("B"));
        assertEquals("DEPT", stored.getGroupType());
        assertChild(stored, "B");
        assertLeaf();
        verifyNoInteractions(groupEvents);
    }

    /** 자기·자손·가상그룹·없는 부모는 각각 해당 업무 오류로 거부되고 기존 트리와 이름이 보존된다. */
    @ParameterizedTest
    @CsvSource({"B,INVALID_STATUS", "C,INVALID_STATUS", "V,TYPE_MISMATCH", "missing,DATA_NOT_FOUND"})
    void rejectsInvalidParentInDatabase(String parentOid, CmErrorCode expected) {
        HrGroup.DTO input = HrGroup.DTO
                .builder()
                .oid("B")
                .parentOid(parentOid)
                .groupName("전략")
                .build();

        CmException error = tx(() -> assertThrows(CmException.class, () -> groupService.edit(input)));

        assertEquals(expected.getErrorId(), error.getErrorId());
        assertChild(tx(() -> groups.get("B")), "B");
        assertLeaf();
        verifyNoInteractions(groupEvents);
    }

    /** 부모 생략과 같은 부모 지정 모두 오래된 위치와 정렬 입력을 무시하고 커밋 후 B의 이름만 바뀌어야 한다. */
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "A")
    void ignoresStaleTreeFields(String parentOid) {
        HrGroup.DTO input = HrGroup.DTO
                .builder()
                .oid("B")
                .parentOid(parentOid)
                .groupName("전략")
                .fullPath("/D/B")
                .nodeDepth(8)
                .sortOrder(0L)
                .build();

        tx(() -> groupService.edit(input));

        assertChild(tx(() -> groups.get("B")), "전략");
        assertLeaf();
        ArgumentCaptor<HrGroup.Event> event = ArgumentCaptor.forClass(HrGroup.Event.class);
        verify(groupEvents).publish(event.capture());
        assertEquals(HrGroup.Event.EDIT, event.getValue().getEventType());
        assertChild(event.getValue().getDto(), "전략");
    }

    /** B를 같은 깊이의 D 아래로 옮겨 커밋하면 실제 하위 갱신 쿼리가 C의 경로까지 변경하고 깊이와 순서를 유지한다. */
    @Test
    void commitsMoveAtSameDepth() throws IOException {
        DefaultHrGroupService moving = serviceWithPathQuery(groupEvents);

        tx(() -> moving.edit(moveToD()));

        tx(() -> {
            assertMovedTree();
            return null;
        });
        ArgumentCaptor<HrGroup.Event> event = ArgumentCaptor.forClass(HrGroup.Event.class);
        verify(groupEvents).publish(event.capture());
        assertEquals(HrGroup.Event.EDIT, event.getValue().getEventType());
        assertEquals("/A/B", event.getValue().getBeforeDTO().getFullPath());
        assertEquals("/D/B", event.getValue().getDto().getFullPath());
    }

    /** 실제 SQL로 B와 C가 모두 이동한 뒤 예외가 나면 한 트랜잭션에서 두 경로가 함께 복원된다. */
    @Test
    void rollsBackMoveAtSameDepth() throws IOException {
        DefaultHrGroupService moving = serviceWithPathQuery(groupEvents);

        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> tx(() -> {
                    moving.edit(moveToD());
                    em.flush();
                    em.clear();
                    assertMovedTree();
                    throw new IllegalStateException("이동 중단");
                }));

        assertEquals("이동 중단", error.getMessage());
        assertChild(tx(() -> groups.get("B")), "B");
        assertLeaf();
    }

    private HrGroup.DTO moveToD() {
        return HrGroup.DTO
                .builder()
                .oid("B")
                .parentOid("D")
                .groupType("DEPT")
                .fullPath("/old/B")
                .nodeDepth(8)
                .sortOrder(0L)
                .build();
    }

    private void assertMovedTree() {
        HrGroup.DTO child = groups.get("B");
        assertEquals("D", child.getParentOid());
        assertEquals("/D/B", child.getFullPath());
        assertEquals(1, child.getNodeDepth());
        assertEquals(7L, child.getSortOrder());
        HrGroup.DTO leaf = groups.get("C");
        assertEquals("B", leaf.getParentOid());
        assertEquals("/D/B/C", leaf.getFullPath());
        assertEquals(2, leaf.getNodeDepth());
        assertEquals(3L, leaf.getSortOrder());
    }

    private void persistRoot(String oid, String type) {
        HrGroupEntity root = new HrGroupEntity();
        root.setOid(oid);
        root.setGroupId(oid);
        root.setGroupName(oid);
        root.setGroupType(type);
        root.setFullPath("/" + oid);
        root.setNodeDepth(0);
        em.persist(root);
    }

    private HrGroup.DTO rename() {
        return groupService.edit(HrGroup.DTO.builder().oid("B").groupName("전략").build());
    }

    private void assertChild(HrGroup.DTO child, String name) {
        assertEquals("B", child.getOid());
        assertEquals(name, child.getGroupName());
        assertEquals("A", child.getParentOid());
        assertEquals("/A/B", child.getFullPath());
        assertEquals(1, child.getNodeDepth());
        assertEquals(7L, child.getSortOrder());
    }

    private void assertLeaf() {
        HrGroup.DTO leaf = tx(() -> groups.get("C"));
        assertEquals("B", leaf.getParentOid());
        assertEquals("/A/B/C", leaf.getFullPath());
        assertEquals(2, leaf.getNodeDepth());
        assertEquals(3L, leaf.getSortOrder());
    }
}
