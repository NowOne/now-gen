package com.nowone.hr.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.dto.validator.CmValidator;
import com.nowone.cm.dto.validator.ValidTarget;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.hr.cmm.constant.GroupType;
import com.nowone.hr.cmm.constant.HrConst;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.persistence.HrGroupRepository;
import com.nowone.hr.persistence.HrGroupUserRepository;
import com.nowone.hr.service.HrGroupService;
import com.nowone.hr.service.validator.HrGroupValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultHrGroupServiceTest {

    @Mock
    private IdGenerator idGenerator;

    @Mock
    private HrGroupRepository repository;

    @Mock
    private EventPublisher eventPublisher;

    @Mock
    private HrGroupUserRepository groupUserRepository;

    private DefaultHrGroupService service;

    private CmValidator<ValidTarget<HrGroup.DTO>> hrGroupValidator;

    @BeforeEach
    void setUp() {
        hrGroupValidator = new HrGroupValidator(repository, groupUserRepository);
        service = new DefaultHrGroupService(idGenerator, repository, eventPublisher, hrGroupValidator);
    }

    @Test
    void add_shouldRejectUnknownGroupTypeBeforeSaving() {
        HrGroup.DTO input = HrGroup.DTO
                .builder()
                .groupType("UNKNOWN")
                .groupId("unknown-group")
                .groupName("Unknown Group")
                .build();

        assertThrows(CmException.class, () -> service.add(input));

        verify(repository, never()).add(any(HrGroup.DTO.class));
        verify(eventPublisher, never()).publish(any(HrGroup.Event.class));
    }

    /** 새 그룹은 기존 유형을 상속할 수 없으므로 유형을 생략하거나 비우면 저장과 등록 이벤트를 거부한다. */
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " "})
    void rejectsMissingGroupTypeOnAdd(String groupType) {
        HrGroup.DTO input = HrGroup.DTO
                .builder()
                .oid("group")
                .groupId("group")
                .groupName("부서")
                .groupType(groupType)
                .build();

        CmException error = assertThrows(CmException.class, () -> service.add(input));

        assertEquals("groupType", error.getMsgNameId());
        verify(repository, never()).add(any(HrGroup.DTO.class));
        verify(eventPublisher, never()).publish(any(HrGroup.Event.class));
    }

    /** 부모가 생략되거나 빈 값이면 루트로 등록해 부모 잠금 없이 자신의 경로와 깊이를 저장하고 등록 이벤트를 발행한다. */
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "")
    void addRootGroup(String parentOid) {
        HrGroup.DTO input = HrGroup.DTO
                .builder()
                .parentOid(parentOid)
                .groupType("VG")
                .groupId("root")
                .groupName("Root")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        ArgumentCaptor<HrGroup.DTO> addCaptor = ArgumentCaptor.forClass(HrGroup.DTO.class);
        ArgumentCaptor<HrGroup.Event> eventCaptor = ArgumentCaptor.forClass(HrGroup.Event.class);

        when(idGenerator.id()).thenReturn("generated");
        when(repository.getFirst(any(SearchParam.class))).thenReturn(null);
        when(repository.add(addCaptor.capture())).thenAnswer(invocation -> invocation.getArgument(0));

        HrGroup.DTO result = ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("req", "session", "A"))
                .call(() -> service.add(input));

        HrGroup.DTO addedDTO = addCaptor.getValue();
        assertSame(addedDTO, result);
        assertEquals("generated", addedDTO.getOid());
        verify(repository, never()).lockByOid(any());
        assertNull(addedDTO.getParentOid());
        assertEquals("/generated", addedDTO.getFullPath());
        assertEquals(0, addedDTO.getNodeDepth());
        verify(repository, never()).updateChildrenPath(any(), anyInt());
        assertEquals(0L, addedDTO.getSortOrder());
        verify(eventPublisher).publish(eventCaptor.capture());
        assertEquals(HrGroup.Event.ADD, eventCaptor.getValue().getEventType());
        assertSame(result, eventCaptor.getValue().getDto());
        assertSame(input, eventCaptor.getValue().getBeforeDTO());
        assertEquals("A", HrConst.CacheKey.eventCompany(eventCaptor.getValue().getParams()));
    }

    /** 부서와 가상그룹을 양방향으로 섞어 등록하면 유형 오류로 거부하고 저장이나 이벤트 발행을 하지 않는다. */
    @ParameterizedTest
    @CsvSource({"VG,DEPT", "DEPT,VG"})
    void rejectsMixedGroupTypesOnAdd(String parentType, String childType) {
        HrGroup.DTO parent = HrGroup.DTO
                .builder()
                .oid("parent")
                .groupType(parentType)
                .fullPath("/parent")
                .nodeDepth(0)
                .build();
        HrGroup.DTO child = HrGroup.DTO
                .builder()
                .oid("child")
                .parentOid("parent")
                .groupType(childType)
                .build();
        when(repository.lockByOid("parent")).thenReturn(parent);
        lenient().when(repository.get("parent")).thenReturn(parent);

        CmException error = assertThrows(CmException.class, () -> service.add(child));

        assertEquals(CmErrorCode.TYPE_MISMATCH.getErrorId(), error.getErrorId());
        verify(repository, never()).add(any(HrGroup.DTO.class));
        verifyNoInteractions(eventPublisher);
    }

    /** 부모가 사라진 경우 잠금 시점의 조회 오류를 유형 오류로 바꾸지 않고 등록을 중단한다. */
    @Test
    void rejectsMissingParentOnAdd() {
        HrGroup.DTO child =
                HrGroup.DTO.builder().parentOid("missing").groupType("DEPT").build();
        when(repository.lockByOid("missing")).thenThrow(new CmException(CmErrorCode.DATA_NOT_FOUND));

        CmException error = assertThrows(CmException.class, () -> service.add(child));

        assertEquals(CmErrorCode.DATA_NOT_FOUND.getErrorId(), error.getErrorId());
        verify(repository, never()).add(any(HrGroup.DTO.class));
        verifyNoInteractions(eventPublisher);
    }

    /** 부서와 가상그룹 모두 같은 유형의 부모 아래에는 경로·깊이와 다음 형제 순번을 계산해 등록한다. */
    @ParameterizedTest
    @ValueSource(strings = {"DEPT", "VG"})
    void addChildWithSameGroupType(String groupType) {
        HrGroup.DTO parent = HrGroup.DTO
                .builder()
                .oid("parent")
                .groupType(groupType)
                .fullPath("/root/parent")
                .nodeDepth(1)
                .build();
        HrGroup.DTO child = HrGroup.DTO
                .builder()
                .oid("child")
                .parentOid("parent")
                .groupType(groupType)
                .build();
        when(repository.lockByOid("parent")).thenReturn(parent);
        when(repository.get("parent")).thenReturn(parent);
        when(repository.getFirst(any(SearchParam.class)))
                .thenReturn(HrGroup.DTO.builder().sortOrder(3L).build());
        when(repository.add(any(HrGroup.DTO.class))).thenAnswer(invocation -> invocation.getArgument(0));

        HrGroup.DTO saved = ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("req", "session", "A"))
                .call(() -> service.add(child));

        verify(repository).add(saved);
        assertEquals("parent", saved.getParentOid());
        assertEquals("/root/parent/child", saved.getFullPath());
        assertEquals(2, saved.getNodeDepth());
        assertEquals(4L, saved.getSortOrder());
        assertEquals(groupType, saved.getGroupType());
        verify(repository, never()).updateChildrenPath(any(), anyInt());
        ArgumentCaptor<HrGroup.Event> event = ArgumentCaptor.forClass(HrGroup.Event.class);
        verify(eventPublisher).publish(event.capture());
        assertEquals(HrGroup.Event.ADD, event.getValue().getEventType());
        assertSame(saved, event.getValue().getDto());
        assertEquals("A", HrConst.CacheKey.eventCompany(event.getValue().getParams()));
    }

    /** 유형을 생략한 B의 일반 수정도 자기 자신, 자손 C, 가상그룹 V를 부모로 지정하면 저장 전에 거부한다. */
    @ParameterizedTest
    @CsvSource({"B,INVALID_STATUS", "C,INVALID_STATUS", "V,TYPE_MISMATCH"})
    void rejectsInvalidEditParent(String parentOid, CmErrorCode expected) {
        when(repository.get("B")).thenReturn(department("B", "A", "/A/B", 1));
        if ("C".equals(parentOid)) {
            when(repository.lockByOid("C")).thenReturn(department("C", "B", "/A/B/C", 2));
        } else if ("V".equals(parentOid)) {
            when(repository.lockByOid("V"))
                    .thenReturn(department("V", null, "/V", 0).toBuilder()
                            .groupType("VG")
                            .build());
        }
        // 검증이 빠졌을 때도 저장 대역의 null이 아닌 실제 거부 여부로 실패를 판별한다.
        lenient().when(repository.edit(any(HrGroup.DTO.class))).thenAnswer(call -> call.getArgument(0));
        HrGroup.DTO input = HrGroup.DTO.builder().oid("B").parentOid(parentOid).build();

        CmException error = assertThrows(CmException.class, () -> service.edit(input));

        assertEquals(expected.getErrorId(), error.getErrorId());
        verify(repository, never()).edit(any(HrGroup.DTO.class));
        verify(repository, never()).updateChildrenPath(any(), anyInt());
        verifyNoInteractions(eventPublisher);
    }

    /** 부모가 생략되거나 같으면 다른 경로와 깊이, 화면의 기본 순서를 보내도 저장할 구조는 기존 값이어야 한다. */
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "A")
    void preservesStoredTreeFields(String parentOid) {
        HrGroup.DTO before =
                department("B", "A", "/A/B", 1).toBuilder().sortOrder(7L).build();
        when(repository.get("B")).thenReturn(before);
        when(repository.edit(any(HrGroup.DTO.class)))
                .thenReturn(before.toBuilder().groupName("전략").build());
        HrGroup.DTO input = HrGroup.DTO
                .builder()
                .oid("B")
                .parentOid(parentOid)
                .groupName("전략")
                .fullPath("/D/B")
                .nodeDepth(8)
                .sortOrder(0L)
                .build();

        service.edit(input);

        ArgumentCaptor<HrGroup.DTO> patch = ArgumentCaptor.forClass(HrGroup.DTO.class);
        verify(repository).edit(patch.capture());
        assertEquals("/A/B", patch.getValue().getFullPath());
        assertEquals(1, patch.getValue().getNodeDepth());
        assertEquals(7L, patch.getValue().getSortOrder());
        assertEquals("전략", patch.getValue().getGroupName());
        verify(repository, never()).updateChildrenPath(any(), anyInt());
        ArgumentCaptor<HrGroup.Event> event = ArgumentCaptor.forClass(HrGroup.Event.class);
        verify(eventPublisher).publish(event.capture());
        assertEquals(HrGroup.Event.EDIT, event.getValue().getEventType());
    }

    /** B의 저장 순번 3을 D에서 이미 쓰면 요청 순번 0으로 우회할 수 없고 이름도 함께 보존한다. */
    @Test
    void rejectsOccupiedOrderOnMove() {
        HrGroup.DTO before =
                department("B", "A", "/A/B", 1).toBuilder().sortOrder(3L).build();
        when(repository.get("B")).thenReturn(before);
        when(repository.lockByOid("D")).thenReturn(department("D", null, "/D", 0));
        when(repository.isSortOrderOccupied("D", 3L)).thenReturn(true);
        HrGroup.DTO input = HrGroup.DTO
                .builder()
                .oid("B")
                .parentOid("D")
                .sortOrder(0L)
                .groupName("전략")
                .build();

        CmException error = assertThrows(CmException.class, () -> service.edit(input));

        InOrder order = inOrder(repository);
        order.verify(repository).lockByOid("D");
        order.verify(repository).isSortOrderOccupied("D", 3L);
        assertEquals("sortOrder", error.getMsgNameId());
        assertEquals(CmErrorCode.ALREADY_REGISTERED_VALUE.getErrorId(), error.getErrorId());
        verify(repository, never()).edit(any(HrGroup.DTO.class));
        verify(repository, never()).updateChildrenPath(any(), anyInt());
        verifyNoInteractions(eventPublisher);
    }

    /** 같은 깊이의 D로 옮겨도 경로는 달라지므로 정렬을 보존하고 저장과 EDIT 사이에 깊이 차이 0으로 한 번 갱신한다. */
    @Test
    void editMovesAtSameDepth() {
        HrGroup.DTO before =
                department("B", "A", "/A/B", 1).toBuilder().sortOrder(7L).build();
        when(repository.get("B")).thenReturn(before);
        when(repository.lockByOid("D")).thenReturn(department("D", null, "/D", 0));
        when(repository.edit(any(HrGroup.DTO.class))).thenAnswer(call -> call.getArgument(0));
        HrGroup.DTO input = HrGroup.DTO
                .builder()
                .oid("B")
                .parentOid("D")
                .fullPath("/old/B")
                .nodeDepth(8)
                .sortOrder(0L)
                .build();

        HrGroup.DTO saved = service.edit(input);

        assertEquals("D", saved.getParentOid());
        assertEquals("/D/B", saved.getFullPath());
        assertEquals(1, saved.getNodeDepth());
        assertEquals(7L, saved.getSortOrder());
        verifyMove(before, saved, 0, HrGroup.Event.EDIT);
    }

    /** 일반 수정에서 부모가 바뀌면 저장한 부서 기준으로 하위 경로를 갱신한 후 발행한다. */
    @Test
    void editMovesDepartment() {
        HrGroup.DTO before = department("child", "old", "/old/child", 1);
        when(repository.get("child")).thenReturn(before);
        when(repository.lockByOid("parent")).thenReturn(department("parent", "root", "/root/parent", 1));
        when(repository.edit(any(HrGroup.DTO.class))).thenAnswer(invocation -> invocation.getArgument(0));

        HrGroup.DTO saved = ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("req", "session", "A"))
                .call(() -> service.edit(before.toBuilder().parentOid("parent").build()));

        assertEquals("parent", saved.getParentOid());
        assertEquals("/root/parent/child", saved.getFullPath());
        assertEquals(2, saved.getNodeDepth());
        HrGroup.Event event = verifyMove(before, saved, 1, HrGroup.Event.EDIT);
        assertEquals("A", HrConst.CacheKey.eventCompany(event.getParams()));
    }

    /** 같은 부모 아래에서 이름만 수정하면 기존 경로와 깊이를 유지한다. */
    @Test
    void editKeepsParent() {
        HrGroup.DTO before = department("child", "parent", "/parent/child", 1);
        when(repository.get("child")).thenReturn(before);
        when(repository.edit(any(HrGroup.DTO.class))).thenAnswer(invocation -> invocation.getArgument(0));

        HrGroup.DTO saved = service.edit(before.toBuilder().groupName("기획").build());

        verify(repository).edit(saved);
        assertEquals("기획", saved.getGroupName());
        assertEquals("/parent/child", saved.getFullPath());
        assertEquals(1, saved.getNodeDepth());
        verify(repository, never()).updateChildrenPath(any(), anyInt());
        verify(eventPublisher).publish(any(HrGroup.Event.class));
    }

    /** 일반 수정에서 비활성화·삭제·재활성화를 시도하면 전용 명령의 검사를 건너뛰지 못하도록 쓰기 전에 거부한다. */
    @ParameterizedTest
    @CsvSource({"ENABLED,DISABLED", "ENABLED,DELETED", "DISABLED,ENABLED"})
    void editRejectsStatusChange(String stored, String requested) {
        HrGroup.DTO before =
                department("B", "A", "/A/B", 1).toBuilder().itemStatus(stored).build();
        when(repository.get("B")).thenReturn(before);
        // 검사가 빠진 경우에만 저장 결과를 반환해 대역의 null 오류와 실제 상태 변경 허용을 구분한다.
        lenient()
                .when(repository.edit(any(HrGroup.DTO.class)))
                .thenReturn(before.toBuilder().itemStatus(requested).build());
        HrGroup.DTO input = HrGroup.DTO.builder().oid("B").itemStatus(requested).build();

        CmException error = assertThrows(CmException.class, () -> service.edit(input));

        assertEquals("itemStatus", error.getMsgNameId());
        assertEquals(CmErrorCode.INVALID_STATUS.getErrorId(), error.getErrorId());
        verify(repository, never()).edit(any(HrGroup.DTO.class));
        verify(repository, never()).changeSelfAndChildrenUseYn(any(), any());
        verify(repository, never()).updateChildrenPath(any(), anyInt());
        verifyNoInteractions(eventPublisher);
    }

    /** 부모와 구조 필드를 생략한 이름 수정은 자식 부서의 위치를 유지하고 EDIT만 한 번 발행한다. */
    @Test
    void editWithoutParentPreservesTree() {
        HrGroup.DTO before = department("B", "A", "/A/B", 1).toBuilder()
                .groupName("기획")
                .sortOrder(7L)
                .build();
        when(repository.get("B")).thenReturn(before);
        // 실제 HR 어댑터처럼 부분 수정에서 null로 남은 필드는 원래 값을 보존한다.
        when(repository.edit(any(HrGroup.DTO.class))).thenAnswer(invocation -> {
            HrGroup.DTO patch = invocation.getArgument(0);
            return before.toBuilder()
                    .groupName(patch.getGroupName())
                    .parentOid(patch.getParentOid() == null ? before.getParentOid() : patch.getParentOid())
                    .fullPath(patch.getFullPath() == null ? before.getFullPath() : patch.getFullPath())
                    .nodeDepth(patch.getNodeDepth() == null ? before.getNodeDepth() : patch.getNodeDepth())
                    .sortOrder(patch.getSortOrder() == null ? before.getSortOrder() : patch.getSortOrder())
                    .build();
        });

        HrGroup.DTO saved =
                service.edit(HrGroup.DTO.builder().oid("B").groupName("전략").build());

        assertEquals("전략", saved.getGroupName());
        assertEquals("A", saved.getParentOid());
        assertEquals("/A/B", saved.getFullPath());
        assertEquals(1, saved.getNodeDepth());
        assertEquals(7L, saved.getSortOrder());
        verify(repository, never()).updateChildrenPath(any(), anyInt());
        ArgumentCaptor<HrGroup.Event> event = ArgumentCaptor.forClass(HrGroup.Event.class);
        verify(eventPublisher).publish(event.capture());
        assertEquals(HrGroup.Event.EDIT, event.getValue().getEventType());
        assertSame(before, event.getValue().getBeforeDTO());
        assertSame(saved, event.getValue().getDto());
    }

    private HrGroup.DTO department(String oid, String parent, String path, int depth) {
        return HrGroup.DTO
                .builder()
                .oid(oid)
                .parentOid(parent)
                .groupType("DEPT")
                .fullPath(path)
                .nodeDepth(depth)
                .sortOrder(0L)
                .build();
    }

    /** 다른 노드나 다른 깊이로 추가 호출해도 검출하도록 순서와 전체 호출 수를 함께 확인한다. */
    private HrGroup.Event verifyMove(HrGroup.DTO before, HrGroup.DTO saved, int offset, String type) {
        ArgumentCaptor<HrGroup.Event> event = ArgumentCaptor.forClass(HrGroup.Event.class);
        InOrder order = inOrder(repository, eventPublisher);
        order.verify(repository).edit(saved);
        order.verify(repository).updateChildrenPath(before.getOid(), offset);
        order.verify(eventPublisher).publish(event.capture());
        verify(repository).updateChildrenPath(any(), anyInt());
        verify(eventPublisher).publish(any(HrGroup.Event.class));
        assertEquals(before.getOid(), saved.getOid());
        assertEquals(type, event.getValue().getEventType());
        assertSame(saved, event.getValue().getDto());
        assertSame(before, event.getValue().getBeforeDTO());
        return event.getValue();
    }

    @Test
    void edit_shouldRejectUnknownGroupTypeBeforeLoadingOrSaving() {
        HrGroup.DTO input = HrGroup.DTO
                .builder()
                .oid("group-1")
                .groupType("UNKNOWN")
                .groupId("unknown-group")
                .groupName("Unknown Group")
                .build();

        assertThrows(CmException.class, () -> service.edit(input));

        verify(repository, never()).get("group-1");
        verify(repository, never()).edit(any(HrGroup.DTO.class));
        verify(eventPublisher, never()).publish(any(HrGroup.Event.class));
    }

    @Test
    void changeUseYn_shouldDisableSelfAndChildrenAndPublishUseYnChange() {
        HrGroup.DTO existing = HrGroup.DTO
                .builder()
                .oid("group-1")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        ArgumentCaptor<HrGroup.Event> eventCaptor = ArgumentCaptor.forClass(HrGroup.Event.class);

        when(repository.get("group-1")).thenReturn(existing);
        when(repository.edit(any(HrGroup.DTO.class))).thenAnswer(invocation -> invocation.getArgument(0));

        HrGroup.DTO result = service.changeUseYn("group-1", CmConst.NO);

        verify(repository).changeSelfAndChildrenUseYn("group-1", CmConst.NO);
        assertEquals(CmConst.ItemStatus.DISABLED, result.getItemStatus());
        verify(eventPublisher).publish(eventCaptor.capture());
        assertEquals(HrGroup.Event.USE_YN_CHANGE, eventCaptor.getValue().getEventType());
        assertSame(result, eventCaptor.getValue().getDto());
        assertSame(existing, eventCaptor.getValue().getBeforeDTO());
    }

    @Test
    void changeUseYn_shouldEnableSelfWithUseYnChangeEventWhenParentsAreActive() {
        HrGroup.DTO existing = HrGroup.DTO
                .builder()
                .oid("group-1")
                .groupType(GroupType.DEPT.name())
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();
        ArgumentCaptor<HrGroup.DTO> editCaptor = ArgumentCaptor.forClass(HrGroup.DTO.class);
        ArgumentCaptor<HrGroup.Event> eventCaptor = ArgumentCaptor.forClass(HrGroup.Event.class);

        when(repository.get("group-1")).thenReturn(existing);
        when(repository.countParentUseYn("group-1", CmConst.NO)).thenReturn(0L);
        when(repository.edit(any(HrGroup.DTO.class))).thenAnswer(invocation -> invocation.getArgument(0));

        HrGroup.DTO result = service.changeUseYn("group-1", CmConst.YES);

        // 부서 활성화에는 비활성화 정책을 적용하지 않는다.
        verifyNoInteractions(groupUserRepository);
        verify(repository, never()).changeSelfAndChildrenUseYn(any(), any());
        verify(repository).edit(editCaptor.capture());
        assertSame(editCaptor.getValue(), result);
        assertEquals(CmConst.ItemStatus.ENABLED, editCaptor.getValue().getItemStatus());
        verify(eventPublisher).publish(eventCaptor.capture());
        assertEquals(HrGroup.Event.USE_YN_CHANGE, eventCaptor.getValue().getEventType());
        assertSame(result, eventCaptor.getValue().getDto());
        assertSame(existing, eventCaptor.getValue().getBeforeDTO());
    }

    @Test
    void changeUseYn_shouldNotEnableWhenParentIsDisabled() {
        HrGroup.DTO existing = HrGroup.DTO
                .builder()
                .oid("group-1")
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();

        when(repository.get("group-1")).thenReturn(existing);
        when(repository.countParentUseYn("group-1", CmConst.NO)).thenReturn(1L);

        HrGroup.DTO result = service.changeUseYn("group-1", CmConst.YES);

        assertSame(existing, result);
        verify(repository, never()).edit(any(HrGroup.DTO.class));
        verify(eventPublisher, never()).publish(any(HrGroup.Event.class));
    }

    @Test
    void changeUseYn_shouldSkipValidationAndWritesWhenNoChangeIsRequested() {
        HrGroup.DTO enabled = HrGroup.DTO
                .builder()
                .oid("enabled-dept")
                .groupType(GroupType.DEPT.name())
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        HrGroup.DTO disabled = enabled.toBuilder()
                .oid("disabled-dept")
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();
        when(repository.get("enabled-dept")).thenReturn(enabled);
        when(repository.get("disabled-dept")).thenReturn(disabled);

        // null 입력과 이미 비활성인 부서는 대표 부서 조회나 저장을 유발하지 않는다.
        assertSame(enabled, service.changeUseYn("enabled-dept", null));
        assertSame(disabled, service.changeUseYn("disabled-dept", CmConst.NO));

        verifyNoInteractions(groupUserRepository, eventPublisher);
        verify(repository, never()).list(any(SearchParam.class));
        verify(repository, never()).changeSelfAndChildrenUseYn(any(), any());
        verify(repository, never()).edit(any());
    }

    /** 같은 깊이로 부모만 바뀌어도 이동한 부서의 하위 경로를 깊이 차이 0으로 한 번 갱신한다. */
    @Test
    void changeParentOrder_shouldPublishPathChangeWhenParentChanges() {
        HrGroup.DTO existing = HrGroup.DTO
                .builder()
                .oid("group-1")
                .parentOid("old-parent")
                .groupType("DEPT")
                .fullPath("/old-parent/group-1")
                .nodeDepth(1)
                .sortOrder(0L)
                .build();
        HrGroup.DTO newParent = HrGroup.DTO
                .builder()
                .oid("new-parent")
                .groupType("DEPT")
                .fullPath("/new-parent")
                .nodeDepth(0)
                .build();
        ArgumentCaptor<HrGroup.DTO> editCaptor = ArgumentCaptor.forClass(HrGroup.DTO.class);
        ArgumentCaptor<HrGroup.Event> eventCaptor = ArgumentCaptor.forClass(HrGroup.Event.class);

        when(repository.get("group-1")).thenReturn(existing, existing);
        when(repository.get("new-parent")).thenReturn(newParent);
        when(repository.edit(any(HrGroup.DTO.class))).thenAnswer(invocation -> invocation.getArgument(0));

        HrGroup.DTO result = service.changeParentOrder("group-1", "new-parent", null);

        verify(repository).edit(editCaptor.capture());
        assertSame(editCaptor.getValue(), result);
        assertEquals("new-parent", result.getParentOid());
        assertEquals("DEPT", result.getGroupType());
        assertEquals("/new-parent/group-1", result.getFullPath());
        assertEquals(1, result.getNodeDepth());
        verifyMove(existing, result, 0, HrGroup.Event.PATH_CHANGE);
        verify(repository).plusSiblingSortOrder("new-parent", -1L, 1);
        verify(eventPublisher, times(1)).publish(eventCaptor.capture());
        assertEquals(HrGroup.Event.PATH_CHANGE, eventCaptor.getValue().getEventType());
        assertSame(result, eventCaptor.getValue().getDto());
        assertSame(existing, eventCaptor.getValue().getBeforeDTO());
    }

    /** 두 단계 아래로 이동하면 새 경로를 저장한 뒤 하위 깊이를 2만큼 늘리고 경로 변경을 발행한다. */
    @Test
    void moveToDeeperParent() {
        HrGroup.DTO before = department("child", "old", "/old/child", 1);
        when(repository.get("child")).thenReturn(before);
        when(repository.get("target")).thenReturn(department("target", "team", "/root/team/target", 2));
        when(repository.edit(any(HrGroup.DTO.class))).thenAnswer(invocation -> invocation.getArgument(0));

        HrGroup.DTO saved = ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("req", "session", "A"))
                .call(() -> service.changeParentOrder("child", "target", null));

        assertEquals("target", saved.getParentOid());
        assertEquals("/root/team/target/child", saved.getFullPath());
        assertEquals(3, saved.getNodeDepth());
        HrGroup.Event event = verifyMove(before, saved, 2, HrGroup.Event.PATH_CHANGE);
        assertEquals("A", HrConst.CacheKey.eventCompany(event.getParams()));
    }

    /** 루트로 올리면 저장 요청의 경로는 자기 OID만 남고 하위 깊이는 이전 깊이만큼 감소한다. */
    @Test
    void moveToRoot() {
        HrGroup.DTO before = department("child", "team", "/root/team/child", 2);
        when(repository.get("child")).thenReturn(before);
        when(repository.edit(any(HrGroup.DTO.class))).thenAnswer(invocation -> invocation.getArgument(0));

        HrGroup.DTO saved = service.changeParentOrder("child", null, null);

        // 트리 서비스가 보낸 빈 문자열은 HR 어댑터가 저장 시 null로 변환한다.
        assertEquals("", saved.getParentOid());
        assertEquals("/child", saved.getFullPath());
        assertEquals(0, saved.getNodeDepth());
        verifyMove(before, saved, -2, HrGroup.Event.PATH_CHANGE);
    }

    /** 같은 부모에서 형제 뒤로 옮기면 정렬만 바뀌고 하위 경로 갱신과 이동 이벤트는 없다. */
    @Test
    void reorderWithinParent() {
        HrGroup.DTO before = department("child", "parent", "/parent/child", 1);
        when(repository.get("child")).thenReturn(before);
        when(repository.get("parent")).thenReturn(department("parent", null, "/parent", 0));
        when(repository.get("sibling")).thenReturn(department("sibling", "parent", "/parent/sibling", 1));
        when(repository.edit(any(HrGroup.DTO.class))).thenAnswer(invocation -> invocation.getArgument(0));

        HrGroup.DTO saved = service.changeParentOrder("child", "parent", "sibling");

        verify(repository).plusSiblingSortOrder("parent", 0L, 1);
        verify(repository).edit(saved);
        assertEquals(1L, saved.getSortOrder());
        assertEquals("parent", saved.getParentOid());
        assertEquals("/parent/child", saved.getFullPath());
        assertEquals(1, saved.getNodeDepth());
        verify(repository, never()).updateChildrenPath(any(), anyInt());
        verifyNoInteractions(eventPublisher);
    }

    /** 부서를 가상그룹 아래로 옮기면 유형 오류를 반환하고 소속 트리 변경 이벤트를 발행하지 않는다. */
    @Test
    void rejectsParentOfDifferentType() {
        HrGroup.DTO child = HrGroup.DTO
                .builder()
                .oid("child")
                .parentOid("old")
                .groupType("DEPT")
                .fullPath("/old/child")
                .nodeDepth(1)
                .sortOrder(0L)
                .build();
        HrGroup.DTO parent = HrGroup.DTO
                .builder()
                .oid("new")
                .groupType("VG")
                .fullPath("/new")
                .nodeDepth(0)
                .build();
        when(repository.get("child")).thenReturn(child);
        when(repository.get("new")).thenReturn(parent);

        CmException error = assertThrows(CmException.class, () -> service.changeParentOrder("child", "new", null));

        assertEquals(CmErrorCode.TYPE_MISMATCH.getErrorId(), error.getErrorId());
        assertEquals("groupType", error.getMsgArgs()[0]);
        verify(repository, never()).edit(any(HrGroup.DTO.class));
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void changeParentOrder_shouldRejectSelfParentBeforeSaving() {
        HrGroup.DTO existing = HrGroup.DTO
                .builder()
                .oid("group-1")
                .parentOid("old-parent")
                .groupType("DEPT")
                .fullPath("/old-parent/group-1")
                .nodeDepth(1)
                .sortOrder(0L)
                .build();

        when(repository.get("group-1")).thenReturn(existing);

        assertThrows(CmException.class, () -> service.changeParentOrder("group-1", "group-1", null));

        verify(repository, never()).plusSiblingSortOrder(any(), anyLong(), anyInt());
        verify(repository, never()).edit(any(HrGroup.DTO.class));
        verify(eventPublisher, never()).publish(any(HrGroup.Event.class));
    }

    @Test
    void changeParentOrder_shouldRejectDescendantParentBeforeSaving() {
        HrGroup.DTO existing = HrGroup.DTO
                .builder()
                .oid("group-1")
                .parentOid("root")
                .groupType("DEPT")
                .fullPath("/root/group-1")
                .nodeDepth(1)
                .sortOrder(0L)
                .build();
        HrGroup.DTO descendant = HrGroup.DTO
                .builder()
                .oid("child-1")
                .parentOid("group-1")
                .groupType("DEPT")
                .fullPath("/root/group-1/child-1")
                .nodeDepth(2)
                .sortOrder(0L)
                .build();

        when(repository.get("group-1")).thenReturn(existing);
        when(repository.get("child-1")).thenReturn(descendant);

        assertThrows(CmException.class, () -> service.changeParentOrder("group-1", "child-1", null));

        verify(repository, never()).plusSiblingSortOrder(any(), anyLong(), anyInt());
        verify(repository, never()).edit(any(HrGroup.DTO.class));
        verify(eventPublisher, never()).publish(any(HrGroup.Event.class));
    }

    @Test
    void changeParentOrder_shouldRejectSelfPreOidBeforeSaving() {
        HrGroup.DTO existing = HrGroup.DTO
                .builder()
                .oid("group-1")
                .parentOid("parent-1")
                .groupType("DEPT")
                .fullPath("/parent-1/group-1")
                .nodeDepth(1)
                .sortOrder(0L)
                .build();
        when(repository.get("group-1")).thenReturn(existing);

        assertThrows(CmException.class, () -> service.changeParentOrder("group-1", "parent-1", "group-1"));

        verify(repository, never()).plusSiblingSortOrder(any(), anyLong(), anyInt());
        verify(repository, never()).edit(any(HrGroup.DTO.class));
        verify(eventPublisher, never()).publish(any(HrGroup.Event.class));
    }

    @Test
    void changeParentOrder_shouldRejectPreOidFromDifferentParentBeforeSaving() {
        HrGroup.DTO existing = HrGroup.DTO
                .builder()
                .oid("group-1")
                .parentOid("old-parent")
                .groupType("DEPT")
                .fullPath("/old-parent/group-1")
                .nodeDepth(1)
                .sortOrder(0L)
                .build();
        HrGroup.DTO newParent = HrGroup.DTO
                .builder()
                .oid("new-parent")
                .groupType("DEPT")
                .fullPath("/new-parent")
                .nodeDepth(0)
                .build();
        HrGroup.DTO otherSibling = HrGroup.DTO
                .builder()
                .oid("other-sibling")
                .parentOid("other-parent")
                .groupType("DEPT")
                .fullPath("/other-parent/other-sibling")
                .nodeDepth(1)
                .sortOrder(0L)
                .build();

        when(repository.get("group-1")).thenReturn(existing);
        when(repository.get("new-parent")).thenReturn(newParent);
        when(repository.get("other-sibling")).thenReturn(otherSibling);

        assertThrows(CmException.class, () -> service.changeParentOrder("group-1", "new-parent", "other-sibling"));

        verify(repository, never()).plusSiblingSortOrder(any(), anyLong(), anyInt());
        verify(repository, never()).edit(any(HrGroup.DTO.class));
        verify(eventPublisher, never()).publish(any(HrGroup.Event.class));
    }

    @Test
    void repairDeptFullPath_shouldRequestRecalculationForDeptOnly() {

        Integer depthOffset = 0;

        HrGroup.DTO dept = HrGroup.DTO.builder().oid("dept-1").groupType("DEPT").build();
        HrGroupService publicService = service;

        when(repository.get("dept-1")).thenReturn(dept);

        publicService.repairDeptFullPath("dept-1", depthOffset);

        verify(repository).updateChildrenPath("dept-1", depthOffset);
    }
}
