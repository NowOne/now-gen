package com.nowone.hr.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.dto.KeyValueDTO;
import com.nowone.cm.dto.validator.CmValidator;
import com.nowone.cm.dto.validator.ValidTarget;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.persistence.HrGroupRepository;
import com.nowone.hr.persistence.HrGroupUserRepository;
import com.nowone.hr.persistence.HrUserRepository;
import com.nowone.hr.service.validator.HrGroupUserValidator;
import com.nowone.share.inter.ShareCodeInterService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultHrGroupUserServiceTest {

    @Mock
    private IdGenerator idGenerator;

    @Mock
    private HrGroupUserRepository repository;

    @Mock
    private HrUserRepository hrUserRepository;

    @Mock
    private HrGroupRepository hrGroupRepository;

    @Mock
    private EventPublisher eventPublisher;

    private DefaultHrGroupUserService service;

    private CmValidator<ValidTarget<HrGroupUser.DTO>> hrGroupUserValidator;

    @BeforeEach
    void setUp() {
        hrGroupUserValidator = new HrGroupUserValidator(hrGroupRepository, hrUserRepository);
        service = new DefaultHrGroupUserService(idGenerator, repository, eventPublisher, hrGroupUserValidator);
    }

    /** 대표 여부에 Y와 N 이외의 문자를 지정하면 대표 자격과 기간 검사를 모두 건너뛸 수 있어 등록을 거부한다. */
    @Test
    void rejectsUnknownRepresentativeFlagOnAdd() {
        HrGroupUser.DTO request = HrGroupUser.DTO
                .builder()
                .userOid("user")
                .groupOid("group")
                .orgYn("X")
                .build();

        CmException error = assertThrows(CmException.class, () -> service.add(request));

        assertEquals("orgYn", error.getMsgNameId());
        verify(repository, never()).add(any(HrGroupUser.DTO.class));
    }

    /** 일반 소속의 대표 여부만 잘못된 문자로 바꿔도 기존 기간과 소속은 변경하지 않는다. */
    @Test
    void rejectsUnknownRepresentativeFlagOnEdit() {
        HrGroupUser.DTO stored = HrGroupUser.DTO
                .builder()
                .oid("membership")
                .userOid("user")
                .groupOid("group")
                .orgYn("N")
                .startTime(100L)
                .endTime(200L)
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        when(repository.getForMembershipChange("membership", null)).thenReturn(stored);
        HrGroupUser.DTO patch =
                HrGroupUser.DTO.builder().oid("membership").orgYn("X").build();

        CmException error = assertThrows(CmException.class, () -> service.edit(patch));

        assertEquals("orgYn", error.getMsgNameId());
        verify(repository, never()).edit(any(HrGroupUser.DTO.class));
    }

    /** 일반 소속 등록에 시작 시각이 없으면 시작 시각 오류로 저장을 거부한다. */
    @Test
    void add_shouldRejectAdditionalGroupRelationWithoutStartTime() {
        HrGroupUser.DTO additionalGroupRelation = HrGroupUser.DTO
                .builder()
                .userOid("user-1")
                .groupOid("vg-1")
                .orgYn("N")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();

        CmException error = assertThrows(CmException.class, () -> service.add(additionalGroupRelation));
        assertEquals("startTime", error.getMsgNameId());
        verify(repository, never()).add(any(HrGroupUser.DTO.class));
    }

    /** 빈 구간과 역전된 구간은 모두 기간 오류로 등록을 거부한다. */
    @ParameterizedTest
    @CsvSource({"200,200", "200,100"})
    void add_shouldRejectNonIncreasingPeriod(long startTime, long endTime) {
        HrGroupUser.DTO additionalGroupRelation = HrGroupUser.DTO
                .builder()
                .userOid("user-1")
                .groupOid("vg-1")
                .orgYn("N")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .startTime(startTime)
                .endTime(endTime)
                .build();

        CmException error = assertThrows(CmException.class, () -> service.add(additionalGroupRelation));
        assertEquals("period", error.getMsgNameId());
        verify(repository, never()).add(any(HrGroupUser.DTO.class));
    }

    /** 종료를 생략하거나 0으로 지정해도 시작이 무기한 종료 기준값과 같거나 그보다 늦으면 등록을 거부한다. */
    @ParameterizedTest
    @CsvSource({"0,", "1,0"})
    void add_shouldRejectPeriodStartingAtOrBeyondOpenEnd(long offset, Long endTime) {
        HrGroupUser.DTO input = HrGroupUser.DTO
                .builder()
                .userOid("user-1")
                .groupOid("vg-1")
                .orgYn("N")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .startTime(CmConst.Date.END_TIME + offset)
                .endTime(endTime)
                .build();

        CmException error = assertThrows(CmException.class, () -> service.add(input));

        assertEquals("period", error.getMsgNameId());
        verify(repository, never()).add(any(HrGroupUser.DTO.class));
    }

    /**
     * 가입 시각과 종료 시각의 지정·생략을 교차해 한 시각의 보정이 다른 시각에 영향을 주지 않는지 확인한다.
     * 가입 시각의 0은 현재 시각으로, 종료 시각의 0은 무기한 종료 기준값으로 바뀐다.
     */
    @ParameterizedTest
    @CsvSource({"50,", "50,200", ",200", ",", "50,0", "0,200"})
    void add_shouldNormalizeJoinTimeIndependentlyOfEndTime(Long joinTime, Long endTime) {
        ArgumentCaptor<HrGroupUser.DTO> addCaptor = ArgumentCaptor.forClass(HrGroupUser.DTO.class);
        HrGroupUser.DTO additionalGroupRelation = HrGroupUser.DTO
                .builder()
                .userOid("user-1")
                .groupOid("vg-1")
                .orgYn("N")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .joinTime(joinTime)
                .startTime(100L)
                .endTime(endTime)
                .build();

        when(idGenerator.id()).thenReturn("group-user-1");

        service.add(additionalGroupRelation);

        verify(repository).add(addCaptor.capture());
        HrGroupUser.DTO saved = addCaptor.getValue();
        if (joinTime == null || joinTime == 0L) {
            assertTrue(saved.getJoinTime() > 0L);
        } else {
            assertEquals(50L, saved.getJoinTime());
        }
        assertEquals(100L, saved.getStartTime());
        assertEquals(endTime == null || endTime == 0L ? CmConst.Date.END_TIME : 200L, saved.getEndTime());
    }

    @Test
    void add_shouldAllowSystemUserAdditionalDeptRelationWithPeriodModel() {
        ArgumentCaptor<HrGroupUser.DTO> addCaptor = ArgumentCaptor.forClass(HrGroupUser.DTO.class);
        HrGroupUser.DTO systemDeptRelation = HrGroupUser.DTO
                .builder()
                .userOid("system-user-1")
                .groupOid("system-dept-1")
                .orgYn("N")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .startTime(100L)
                .endTime(null)
                .build();
        HrGroupUser.DTO savedSystemDeptRelation = systemDeptRelation.toBuilder()
                .oid("group-user-1")
                .endTime(CmConst.Date.END_TIME)
                .build();

        when(idGenerator.id()).thenReturn("group-user-1");
        when(repository.add(addCaptor.capture())).thenReturn(savedSystemDeptRelation);

        HrGroupUser.DTO result = service.add(systemDeptRelation);

        assertEquals("system-user-1", result.getUserOid());
        assertEquals("system-dept-1", addCaptor.getValue().getGroupOid());
        assertEquals("N", addCaptor.getValue().getOrgYn());
        assertEquals(100L, addCaptor.getValue().getStartTime());
        assertEquals(CmConst.Date.END_TIME, addCaptor.getValue().getEndTime());
    }

    /** 대표 부서를 처음 등록할 때 유한한 기간을 입력해도 전체 기간의 시작값과 종료값을 저장한다. */
    @Test
    void add_shouldNormalizeRepresentativeDeptRelationToMaxPeriod() {
        ArgumentCaptor<HrGroupUser.DTO> addCaptor = ArgumentCaptor.forClass(HrGroupUser.DTO.class);
        HrGroupUser.DTO representativeDeptRelation = HrGroupUser.DTO
                .builder()
                .userOid("user-1")
                .groupOid("dept-1")
                .orgYn("Y")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .startTime(100L)
                .endTime(200L)
                .build();
        HrGroupUser.DTO savedRepresentativeDept =
                representativeDeptRelation.toBuilder().oid("group-user-1").build();

        when(idGenerator.id()).thenReturn("group-user-1");
        when(hrUserRepository.get("user-1"))
                .thenReturn(
                        HrUser.DTO.builder().oid("user-1").division("EMPLOYEE").build());
        when(hrGroupRepository.get("dept-1"))
                .thenReturn(HrGroup.DTO
                        .builder()
                        .oid("dept-1")
                        .groupType("DEPT")
                        .itemStatus(CmConst.ItemStatus.ENABLED)
                        .build());
        when(repository.findRepresentativeForUpdate("user-1")).thenReturn(null);
        when(repository.add(addCaptor.capture())).thenReturn(savedRepresentativeDept);

        service.add(representativeDeptRelation);

        assertEquals(CmConst.Date.START_TIME, addCaptor.getValue().getStartTime());
        assertEquals(CmConst.Date.END_TIME, addCaptor.getValue().getEndTime());
    }

    /**
     * 시스템 계정, 비활성 부서, 가상그룹의 대표 지정은 등록과 수정 모두 같은 사유로 거부한다.
     * 검증에 실패하면 기존 대표를 해제하거나 새 소속을 저장하거나 변경 이벤트를 발행하지 않는다.
     */
    @ParameterizedTest
    @CsvSource({"SYSTEM,DEPT,ENABLED,userOid", "EMPLOYEE,DEPT,DISABLED,deptGroupOid", "EMPLOYEE,VG,ENABLED,deptGroupOid"
    })
    void rejectIneligibleRepresentativeOnAddAndEdit(
            String division, String groupType, String status, String expectedError) {
        HrGroupUser.DTO existing = HrGroupUser.DTO
                .builder()
                .oid("group-user-1")
                .userOid("user-1")
                .groupOid("dept-1")
                .orgYn("N")
                .startTime(100L)
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        when(hrUserRepository.get("user-1"))
                .thenReturn(
                        HrUser.DTO.builder().oid("user-1").division(division).build());
        if (!"SYSTEM".equals(division)) {
            when(hrGroupRepository.get("dept-1"))
                    .thenReturn(HrGroup.DTO
                            .builder()
                            .oid("dept-1")
                            .groupType(groupType)
                            .itemStatus(status)
                            .build());
        }

        HrGroupUser.DTO add = existing.toBuilder().oid(null).orgYn("Y").build();
        CmException addError = assertThrows(CmException.class, () -> service.add(add));
        assertEquals(expectedError, addError.getMsgNameId());

        when(repository.getForMembershipChange(eq("group-user-1"), nullable(String.class)))
                .thenReturn(existing);
        // 대표 여부만 보내도 기존 행의 사용자와 부서를 기준으로 자격을 검사해야 한다.
        HrGroupUser.DTO edit =
                HrGroupUser.DTO.builder().oid("group-user-1").orgYn("Y").build();
        CmException editError = assertThrows(CmException.class, () -> service.edit(edit));
        assertEquals(expectedError, editError.getMsgNameId());
        verify(repository, never()).invalidateCurrentRepresentativeDept(any(), any());
        verify(repository, never()).add(any(HrGroupUser.DTO.class));
        verify(repository, never()).edit(any(HrGroupUser.DTO.class));
        verify(eventPublisher, never()).publish(any(HrGroupUser.Event.class));
    }

    /** 기존 행과 수정 입력 모두 시작 시각이 빠진 일반 소속은 저장할 수 없다. */
    @Test
    void edit_shouldRejectAdditionalGroupRelationWithoutStartTime() {
        HrGroupUser.DTO additionalGroupRelation = HrGroupUser.DTO
                .builder()
                .oid("group-user-1")
                .userOid("user-1")
                .groupOid("vg-1")
                .orgYn("N")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();

        when(repository.getForMembershipChange(eq("group-user-1"), nullable(String.class)))
                .thenReturn(additionalGroupRelation);
        CmException error = assertThrows(CmException.class, () -> service.edit(additionalGroupRelation));
        assertEquals("startTime", error.getMsgNameId());
        verify(repository, never()).edit(any(HrGroupUser.DTO.class));
    }

    /** 종료 시각을 생략하면 기존 종료로 중복을 검사하고 저장소에는 변경을 요청하지 않는다. */
    @Test
    void edit_shouldKeepAdditionalGroupRelationNullEndTimeBeforeSaving() {
        ArgumentCaptor<HrGroupUser.DTO> editCaptor = ArgumentCaptor.forClass(HrGroupUser.DTO.class);
        HrGroupUser.DTO editInput = HrGroupUser.DTO
                .builder()
                .oid("group-user-1")
                .userOid("user-1")
                .groupOid("vg-1")
                .orgYn("N")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .startTime(100L)
                .endTime(null)
                .updateUser("actor-1")
                .build();

        when(repository.getForMembershipChange(eq("group-user-1"), nullable(String.class)))
                .thenReturn(editInput.toBuilder().endTime(200L).build());
        when(repository.edit(editCaptor.capture())).thenReturn(editInput);

        service.edit(editInput);

        verify(repository).countOverlappingAdditionalGroup("user-1", "vg-1", 100L, 200L, "group-user-1");
        assertEquals(100L, editCaptor.getValue().getStartTime());
        assertNull(editCaptor.getValue().getEndTime());
    }

    /** 기간만 수정할 때 기존 시작과 같거나 앞선 종료 시각은 저장 전에 거부한다. */
    @ParameterizedTest
    @CsvSource({"100", "99"})
    void edit_shouldValidateEndTimeAgainstStoredStart(long endTime) {
        when(repository.getForMembershipChange(eq("group-user-1"), nullable(String.class)))
                .thenReturn(HrGroupUser.DTO
                        .builder()
                        .oid("group-user-1")
                        .orgYn("N")
                        .startTime(100L)
                        .endTime(200L)
                        .build());
        HrGroupUser.DTO edit =
                HrGroupUser.DTO.builder().oid("group-user-1").endTime(endTime).build();

        CmException error = assertThrows(CmException.class, () -> service.edit(edit));

        assertEquals("period", error.getMsgNameId());
        verify(repository, never()).edit(any(HrGroupUser.DTO.class));
    }

    /** 종료 시각에 기준값 0을 명시하면 기존 유한 기간을 무기한으로 바꿔 검사하고 저장한다. */
    @Test
    void edit_shouldNormalizeExplicitOpenEndForOverlapAndStorage() {
        HrGroupUser.DTO existing = HrGroupUser.DTO
                .builder()
                .oid("group-user-1")
                .userOid("user-1")
                .groupOid("vg-1")
                .orgYn("N")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .startTime(100L)
                .endTime(200L)
                .build();
        when(repository.getForMembershipChange(eq("group-user-1"), nullable(String.class)))
                .thenReturn(existing);

        service.edit(HrGroupUser.DTO.builder().oid("group-user-1").endTime(0L).build());

        ArgumentCaptor<HrGroupUser.DTO> editCaptor = ArgumentCaptor.forClass(HrGroupUser.DTO.class);
        verify(repository).edit(editCaptor.capture());
        assertEquals(CmConst.Date.END_TIME, editCaptor.getValue().getEndTime());
        verify(repository)
                .countOverlappingAdditionalGroup("user-1", "vg-1", 100L, CmConst.Date.END_TIME, "group-user-1");
    }

    /** 기존 소속과 수정 후의 대상 부서를 따로 준비해 부서만 변경하는 부분 수정도 검증한다. */
    private void givenEligibleDepartment(HrGroupUser.DTO current, String groupOid) {
        when(repository.getForMembershipChange(eq(current.getOid()), nullable(String.class)))
                .thenReturn(current);
        when(hrUserRepository.get("user-1"))
                .thenReturn(
                        HrUser.DTO.builder().oid("user-1").division("EMPLOYEE").build());
        when(hrGroupRepository.get(groupOid))
                .thenReturn(HrGroup.DTO
                        .builder()
                        .oid(groupOid)
                        .groupType("DEPT")
                        .itemStatus(CmConst.ItemStatus.ENABLED)
                        .build());
    }

    /** 기존 대표의 적용 기간을 유한하게 수정해도 대표 자격을 유지하는 동안 전체 기간으로 저장한다. */
    @Test
    void edit_shouldNormalizeRepresentativeDeptRelationToMaxPeriod() {
        ArgumentCaptor<HrGroupUser.DTO> editCaptor = ArgumentCaptor.forClass(HrGroupUser.DTO.class);
        HrGroupUser.DTO previousRepresentativeDept = HrGroupUser.DTO
                .builder()
                .oid("group-user-1")
                .userOid("user-1")
                .groupOid("dept-1")
                .orgYn("Y")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        HrGroupUser.DTO editInput = previousRepresentativeDept.toBuilder()
                .startTime(100L)
                .endTime(200L)
                .updateUser("actor-1")
                .build();

        givenEligibleDepartment(previousRepresentativeDept, "dept-1");
        when(repository.findRepresentativeForUpdate("user-1")).thenReturn(previousRepresentativeDept);
        when(repository.edit(editCaptor.capture())).thenReturn(editInput);

        service.edit(editInput);

        assertEquals(CmConst.Date.START_TIME, editCaptor.getValue().getStartTime());
        assertEquals(CmConst.Date.END_TIME, editCaptor.getValue().getEndTime());
    }

    /** 서비스는 사용자와 그룹 유형을 검색 키로 전달하고 조회된 소속의 직무명은 가공하지 않는다. */
    @Test
    void groupList_shouldDelegateToRepositoryWithoutJobNameEnrichment() {
        HrGroupUser.DTO groupUser = HrGroupUser.DTO
                .builder()
                .oid("group-user-1")
                .userOid("user-1")
                .jobOid("job-1")
                .build();
        ArgumentCaptor<SearchParam> searchCaptor = ArgumentCaptor.forClass(SearchParam.class);

        when(repository.list(searchCaptor.capture())).thenReturn(List.of(groupUser));

        List<HrGroupUser.DTO> result = service.groupList("DEPT", "user-1");

        assertSame(groupUser, result.get(0));
        assertNull(result.get(0).getJobName());
        assertEquals("user-1", searchCaptor.getValue().getColumnMap().get("userOid"));
        assertEquals("DEPT", searchCaptor.getValue().getColumnMap().get("groupType"));
    }

    @Test
    void getUserCount_shouldDelegateToRepository() {
        List<KeyValueDTO<Long>> expected = List.of(new KeyValueDTO<>("DEPT", 2L));

        when(repository.getUserCount("DEPT")).thenReturn(expected);

        List<KeyValueDTO<Long>> result = service.getUserCount("DEPT");

        assertSame(expected, result);
        verify(repository).getUserCount("DEPT");
    }

    @Test
    void terminateAdditionalGroupRelation_shouldSetEndTimeAndKeepItemStatus() {
        ArgumentCaptor<HrGroupUser.DTO> editCaptor = ArgumentCaptor.forClass(HrGroupUser.DTO.class);
        HrGroupUser.DTO activeAdditionalGroupRelation = HrGroupUser.DTO
                .builder()
                .oid("group-user-1")
                .userOid("user-1")
                .groupOid("vg-1")
                .orgYn("N")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .startTime(100L)
                .endTime(CmConst.Date.END_TIME)
                .build();
        HrGroupUser.DTO terminatedRelation = activeAdditionalGroupRelation.toBuilder()
                .endTime(200L)
                .updateUser("actor-1")
                .build();

        when(repository.getForMembershipChange(eq("group-user-1"), nullable(String.class)))
                .thenReturn(activeAdditionalGroupRelation);
        when(repository.edit(editCaptor.capture())).thenReturn(terminatedRelation);

        HrGroupUser.DTO result = service.terminateAdditionalGroupRelation("group-user-1", 200L, "actor-1");

        assertSame(terminatedRelation, result);
        assertEquals("group-user-1", editCaptor.getValue().getOid());
        assertEquals("N", editCaptor.getValue().getOrgYn());
        assertEquals(CmConst.ItemStatus.ENABLED, editCaptor.getValue().getItemStatus());
        assertEquals(100L, editCaptor.getValue().getStartTime());
        assertEquals(200L, editCaptor.getValue().getEndTime());
        assertEquals("actor-1", editCaptor.getValue().getUpdateUser());
    }

    @Test
    void remove_shouldInvalidateAdditionalGroupRelationAndKeepRelationData() {
        ArgumentCaptor<HrGroupUser.DTO> editCaptor = ArgumentCaptor.forClass(HrGroupUser.DTO.class);
        HrGroupUser.DTO activeAdditionalGroupRelation = HrGroupUser.DTO
                .builder()
                .oid("group-user-1")
                .userOid("user-1")
                .groupOid("vg-1")
                .orgYn("N")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .startTime(100L)
                .endTime(300L)
                .build();
        HrGroupUser.DTO invalidatedRelation = activeAdditionalGroupRelation.toBuilder()
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .updateUser("actor-1")
                .build();

        when(repository.getForMembershipChange("group-user-1", null)).thenReturn(activeAdditionalGroupRelation);
        when(repository.edit(editCaptor.capture())).thenReturn(invalidatedRelation);

        HrGroupUser.DTO result = service.remove(invalidatedRelation);

        assertSame(invalidatedRelation, result);
        assertEquals("group-user-1", editCaptor.getValue().getOid());
        assertEquals("user-1", editCaptor.getValue().getUserOid());
        assertEquals("vg-1", editCaptor.getValue().getGroupOid());
        assertEquals("N", editCaptor.getValue().getOrgYn());
        assertEquals(CmConst.ItemStatus.DISABLED, editCaptor.getValue().getItemStatus());
        assertEquals(100L, editCaptor.getValue().getStartTime());
        assertEquals(300L, editCaptor.getValue().getEndTime());
        assertEquals("actor-1", editCaptor.getValue().getUpdateUser());
    }

    @Test
    void remove_shouldInvalidateRepresentativeDeptRelationAndPublishRepresentativeDeptChangeEvent() {
        ArgumentCaptor<HrGroupUser.DTO> editCaptor = ArgumentCaptor.forClass(HrGroupUser.DTO.class);
        ArgumentCaptor<HrGroupUser.Event> eventCaptor = ArgumentCaptor.forClass(HrGroupUser.Event.class);
        HrGroupUser.DTO representativeDeptRelation = HrGroupUser.DTO
                .builder()
                .oid("group-user-1")
                .userOid("user-1")
                .groupOid("dept-1")
                .orgYn("Y")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .startTime(CmConst.Date.START_TIME)
                .endTime(CmConst.Date.END_TIME)
                .build();
        HrGroupUser.DTO invalidatedRepresentativeDept = representativeDeptRelation.toBuilder()
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .updateUser("actor-1")
                .build();

        when(repository.getForMembershipChange("group-user-1", null)).thenReturn(representativeDeptRelation);
        when(repository.edit(editCaptor.capture())).thenReturn(invalidatedRepresentativeDept);

        HrGroupUser.DTO result = service.remove(invalidatedRepresentativeDept);

        assertSame(invalidatedRepresentativeDept, result);
        assertEquals("group-user-1", editCaptor.getValue().getOid());
        assertEquals("dept-1", editCaptor.getValue().getGroupOid());
        assertEquals("Y", editCaptor.getValue().getOrgYn());
        assertEquals(CmConst.ItemStatus.DISABLED, editCaptor.getValue().getItemStatus());
        assertEquals(CmConst.Date.START_TIME, editCaptor.getValue().getStartTime());
        assertEquals(CmConst.Date.END_TIME, editCaptor.getValue().getEndTime());
        assertEquals("actor-1", editCaptor.getValue().getUpdateUser());
        verify(eventPublisher).publish(eventCaptor.capture());
        assertEquals("REPRESENTATIVE_DEPT_CHANGE", eventCaptor.getValue().getEventType());
        assertSame(invalidatedRepresentativeDept, eventCaptor.getValue().getDto());
        assertSame(representativeDeptRelation, eventCaptor.getValue().getBeforeDTO());
        assertEquals("actor-1", eventCaptor.getValue().getParams().get("actorUserOid"));
        assertEquals("REMOVE", eventCaptor.getValue().getParams().get("sourceType"));
    }

    @Test
    void terminateAdditionalGroupRelation_shouldRejectRepresentativeDeptRelation() {
        HrGroupUser.DTO representativeDeptRelation = HrGroupUser.DTO
                .builder()
                .oid("group-user-1")
                .userOid("user-1")
                .groupOid("dept-1")
                .orgYn("Y")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();

        when(repository.getForMembershipChange(eq("group-user-1"), nullable(String.class)))
                .thenReturn(representativeDeptRelation);

        assertThrows(
                CmException.class, () -> service.terminateAdditionalGroupRelation("group-user-1", 200L, "actor-1"));
        verify(repository, never()).edit(any(HrGroupUser.DTO.class));
    }

    @Test
    void terminateAdditionalGroupRelation_shouldRejectMissingRelation() {
        when(repository.getForMembershipChange(eq("group-user-1"), nullable(String.class)))
                .thenReturn(null);

        assertThrows(
                CmException.class, () -> service.terminateAdditionalGroupRelation("group-user-1", 200L, "actor-1"));
        verify(repository, never()).edit(any(HrGroupUser.DTO.class));
    }

    /** 퇴사 정리는 사용자 잠금 후 진행 기간을 다시 읽고 활성 상태를 유지한 채 종료만 바꾼다. */
    @Test
    void cleanupAdditionalGroupRelationsForOut_shouldTerminateAlreadyStartedRelationAtOutTime() {
        ArgumentCaptor<HrGroupUser.DTO> editCaptor = ArgumentCaptor.forClass(HrGroupUser.DTO.class);
        HrGroupUser.DTO alreadyStartedRelation = HrGroupUser.DTO
                .builder()
                .oid("group-user-1")
                .userOid("user-1")
                .groupOid("vg-1")
                .orgYn("N")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .startTime(100L)
                .endTime(300L)
                .build();
        HrGroupUser.DTO terminatedRelation = alreadyStartedRelation.toBuilder()
                .endTime(200L)
                .updateUser("actor-1")
                .build();

        when(repository.findActiveAdditionalForUpdate("user-1")).thenReturn(List.of(alreadyStartedRelation));
        when(repository.edit(editCaptor.capture())).thenReturn(terminatedRelation);

        List<HrGroupUser.DTO> result = service.cleanupForOut("user-1", 200L, "actor-1");

        assertEquals(List.of(terminatedRelation), result);
        InOrder order = inOrder(repository);
        order.verify(repository).lockUserForMembershipChange("user-1");
        order.verify(repository).findActiveAdditionalForUpdate("user-1");
        assertEquals("group-user-1", editCaptor.getValue().getOid());
        assertEquals(CmConst.ItemStatus.ENABLED, editCaptor.getValue().getItemStatus());
        assertEquals(200L, editCaptor.getValue().getEndTime());
        assertEquals("actor-1", editCaptor.getValue().getUpdateUser());
    }

    /** 활성 일반 소속이 없으면 퇴사 처리에서 수정할 행도 없다. */
    @Test
    void cleanupAdditionalGroupRelationsForOut_shouldReturnEmptyListWhenNoActiveAdditionalRelations() {
        when(repository.findActiveAdditionalForUpdate("user-1")).thenReturn(List.of());

        List<HrGroupUser.DTO> result = service.cleanupForOut("user-1", 200L, "actor-1");

        assertEquals(List.of(), result);
        verify(repository, never()).edit(any(HrGroupUser.DTO.class));
    }

    /** 퇴사 시각과 동시에 끝난 소속은 이미 종료된 구간이므로 갱신하지 않는다. */
    @Test
    void cleanupAdditionalGroupRelationsForOut_shouldNotChangeAlreadyEndedRelation() {
        HrGroupUser.DTO alreadyEndedRelation = HrGroupUser.DTO
                .builder()
                .oid("group-user-1")
                .userOid("user-1")
                .groupOid("vg-1")
                .orgYn("N")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .startTime(100L)
                .endTime(200L)
                .build();

        when(repository.findActiveAdditionalForUpdate("user-1")).thenReturn(List.of(alreadyEndedRelation));

        List<HrGroupUser.DTO> result = service.cleanupForOut("user-1", 200L, "actor-1");

        assertEquals(List.of(), result);
        verify(repository, never()).edit(any(HrGroupUser.DTO.class));
    }

    /** 퇴사 이후 시작하는 예약은 기간을 보존해 무효화하고 이력을 발행한다. */
    @Test
    void cleanupAdditionalGroupRelationsForOut_shouldInvalidateFutureReservedRelationAndPublishEvent() {
        ArgumentCaptor<HrGroupUser.DTO> editCaptor = ArgumentCaptor.forClass(HrGroupUser.DTO.class);
        ArgumentCaptor<HrGroupUser.Event> eventCaptor = ArgumentCaptor.forClass(HrGroupUser.Event.class);
        HrGroupUser.DTO futureReservedRelation = HrGroupUser.DTO
                .builder()
                .oid("group-user-1")
                .userOid("user-1")
                .groupOid("vg-1")
                .orgYn("N")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .startTime(300L)
                .endTime(400L)
                .build();
        HrGroupUser.DTO invalidatedRelation = futureReservedRelation.toBuilder()
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .updateUser("actor-1")
                .build();

        when(repository.findActiveAdditionalForUpdate("user-1")).thenReturn(List.of(futureReservedRelation));
        when(repository.edit(editCaptor.capture())).thenReturn(invalidatedRelation);

        List<HrGroupUser.DTO> result = service.cleanupForOut("user-1", 200L, "actor-1");

        assertEquals(List.of(invalidatedRelation), result);
        assertEquals("group-user-1", editCaptor.getValue().getOid());
        assertEquals(CmConst.ItemStatus.DISABLED, editCaptor.getValue().getItemStatus());
        assertEquals(300L, editCaptor.getValue().getStartTime());
        assertEquals(400L, editCaptor.getValue().getEndTime());
        verify(eventPublisher).publish(eventCaptor.capture());
        assertEquals(
                "FUTURE_RESERVED_RELATION_INVALIDATED", eventCaptor.getValue().getEventType());
        assertSame(invalidatedRelation, eventCaptor.getValue().getDto());
        assertSame(futureReservedRelation, eventCaptor.getValue().getBeforeDTO());
        assertEquals("actor-1", eventCaptor.getValue().getParams().get("actorUserOid"));
        assertEquals(200L, eventCaptor.getValue().getParams().get("outTime"));
    }

    /** 두 부서가 동시에 대표로 저장되지 않도록 새 대표 등록보다 기존 대표 해제가 먼저 실행돼야 한다. */
    @Test
    void add_shouldInvalidateExistingRepresentativeDeptBeforeAddingNewRepresentativeDept() {
        ArgumentCaptor<HrGroupUser.DTO> addCaptor = ArgumentCaptor.forClass(HrGroupUser.DTO.class);
        HrGroupUser.DTO savedRepresentativeDept = HrGroupUser.DTO
                .builder()
                .oid("group-user-2")
                .userOid("user-1")
                .groupOid("dept-2")
                .orgYn("Y")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();

        when(idGenerator.id()).thenReturn("group-user-2");
        when(hrUserRepository.get("user-1"))
                .thenReturn(
                        HrUser.DTO.builder().oid("user-1").division("EMPLOYEE").build());
        when(hrGroupRepository.get("dept-2"))
                .thenReturn(HrGroup.DTO
                        .builder()
                        .oid("dept-2")
                        .groupType("DEPT")
                        .itemStatus(CmConst.ItemStatus.ENABLED)
                        .build());
        when(repository.findRepresentativeForUpdate("user-1"))
                .thenReturn(savedRepresentativeDept.toBuilder()
                        .oid("group-user-1")
                        .groupOid("dept-1")
                        .build());
        when(repository.add(addCaptor.capture())).thenReturn(savedRepresentativeDept);

        HrGroupUser.DTO result = service.add(HrGroupUser.DTO
                .builder()
                .userOid("user-1")
                .groupOid("dept-2")
                .orgYn("Y")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build());

        assertSame(savedRepresentativeDept, result);
        assertEquals("user-1", addCaptor.getValue().getUserOid());
        assertEquals("dept-2", addCaptor.getValue().getGroupOid());
        assertEquals("Y", addCaptor.getValue().getOrgYn());
        assertEquals(CmConst.ItemStatus.ENABLED, addCaptor.getValue().getItemStatus());

        InOrder inOrder = inOrder(repository);
        inOrder.verify(repository).invalidateCurrentRepresentativeDept("user-1", "group-user-1");
        inOrder.verify(repository).add(addCaptor.getValue());
    }

    /** 부서만 바꿀 때 기존 사용자와 대표 상태로 자격을 확인하고 대표 변경을 한 번 발행한다. */
    @Test
    void edit_shouldChangeDepartmentOnTheSameRowAndPublishOnce() {
        ArgumentCaptor<HrGroupUser.DTO> editCaptor = ArgumentCaptor.forClass(HrGroupUser.DTO.class);
        ArgumentCaptor<HrGroupUser.Event> eventCaptor = ArgumentCaptor.forClass(HrGroupUser.Event.class);
        HrGroupUser.DTO previousRepresentativeDept = HrGroupUser.DTO
                .builder()
                .oid("group-user-1")
                .userOid("user-1")
                .groupOid("dept-1")
                .orgYn("Y")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        HrGroupUser.DTO editInput = HrGroupUser.DTO
                .builder()
                .oid("group-user-1")
                .groupOid("dept-2")
                .updateUser("actor-1")
                .build();
        HrGroupUser.DTO savedRepresentativeDept = previousRepresentativeDept.toBuilder()
                .groupOid("dept-2")
                .updateUser("actor-1")
                .startTime(CmConst.Date.START_TIME)
                .endTime(CmConst.Date.END_TIME)
                .build();

        givenEligibleDepartment(previousRepresentativeDept, "dept-2");
        when(repository.findRepresentativeForUpdate("user-1")).thenReturn(previousRepresentativeDept);
        when(repository.edit(editCaptor.capture())).thenReturn(savedRepresentativeDept);

        HrGroupUser.DTO result = service.edit(editInput);

        assertSame(savedRepresentativeDept, result);
        assertEquals(CmConst.Date.START_TIME, editCaptor.getValue().getStartTime());
        assertEquals(CmConst.Date.END_TIME, editCaptor.getValue().getEndTime());
        assertEquals(CmConst.YES, editCaptor.getValue().getOrgYn());
        assertEquals("dept-2", editCaptor.getValue().getGroupOid());
        verify(repository, never()).invalidateCurrentRepresentativeDept(any(), any());
        verify(eventPublisher).publish(eventCaptor.capture());

        HrGroupUser.Event event = eventCaptor.getValue();
        assertEquals("REPRESENTATIVE_DEPT_CHANGE", event.getEventType());
        assertSame(savedRepresentativeDept, event.getDto());
        assertSame(previousRepresentativeDept, event.getBeforeDTO());
        assertEquals("actor-1", event.getParams().get("actorUserOid"));
        assertEquals("SERVICE", event.getParams().get("sourceType"));
        assertNull(event.getParams().get("changeReason"));
    }

    /** 같은 소속과 같은 부서를 유지한 채 처리자만 바꾸면 대표 해제와 부서 변경 이벤트가 모두 없어야 한다. */
    @Test
    void edit_shouldNotPublishRepresentativeDeptChangeEventWhenGroupOidIsSame() {
        HrGroupUser.DTO previousRepresentativeDept = HrGroupUser.DTO
                .builder()
                .oid("group-user-1")
                .userOid("user-1")
                .groupOid("dept-1")
                .orgYn("Y")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        HrGroupUser.DTO editInput =
                previousRepresentativeDept.toBuilder().updateUser("actor-1").build();

        givenEligibleDepartment(previousRepresentativeDept, "dept-1");
        when(repository.findRepresentativeForUpdate("user-1")).thenReturn(previousRepresentativeDept);
        HrGroupUser.DTO normalizedEditInput = editInput.toBuilder()
                .startTime(CmConst.Date.START_TIME)
                .endTime(CmConst.Date.END_TIME)
                .build();

        when(repository.edit(any(HrGroupUser.DTO.class))).thenReturn(normalizedEditInput);

        HrGroupUser.DTO result = service.edit(editInput);

        assertSame(normalizedEditInput, result);
        verify(repository, never()).invalidateCurrentRepresentativeDept("user-1", "group-user-1");
        verify(eventPublisher, never()).publish(any(HrGroupUser.Event.class));
    }

    /** 같은 부서의 다른 소속을 대표로 지정하면 기존 대표만 해제하고 부서 변경 이벤트는 발행하지 않는다. */
    @Test
    void edit_shouldReleaseOtherRelationWithoutEventInSameDepartment() {
        HrGroupUser.DTO previous = HrGroupUser.DTO
                .builder()
                .oid("group-user-1")
                .userOid("user-1")
                .groupOid("dept-1")
                .orgYn("Y")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        HrGroupUser.DTO current =
                previous.toBuilder().oid("group-user-2").orgYn("N").build();
        givenEligibleDepartment(current, "dept-1");
        when(repository.findRepresentativeForUpdate("user-1")).thenReturn(previous);
        when(repository.edit(any(HrGroupUser.DTO.class)))
                .thenReturn(current.toBuilder().orgYn("Y").build());

        service.edit(HrGroupUser.DTO.builder().oid("group-user-2").orgYn("Y").build());

        InOrder order = inOrder(repository);
        order.verify(repository).invalidateCurrentRepresentativeDept("user-1", "group-user-1");
        order.verify(repository).edit(any(HrGroupUser.DTO.class));
        verify(eventPublisher, never()).publish(any(HrGroupUser.Event.class));
    }

    /** 기존 대표가 없는 사용자의 일반 소속을 처음 대표로 승격하면 이전 대표 해제와 변경 이벤트를 생략한다. */
    @Test
    void edit_shouldSkipRepresentativeDeptChangeCheckWhenCurrentRepresentativeDeptDoesNotExist() {
        HrGroupUser.DTO editInput = HrGroupUser.DTO
                .builder()
                .oid("group-user-1")
                .userOid("user-1")
                .groupOid("dept-2")
                .orgYn("Y")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .updateUser("actor-1")
                .build();

        givenEligibleDepartment(editInput.toBuilder().orgYn("N").build(), "dept-2");
        when(repository.findRepresentativeForUpdate("user-1")).thenReturn(null);
        HrGroupUser.DTO normalizedEditInput = editInput.toBuilder()
                .startTime(CmConst.Date.START_TIME)
                .endTime(CmConst.Date.END_TIME)
                .build();

        when(repository.edit(any(HrGroupUser.DTO.class))).thenReturn(normalizedEditInput);

        HrGroupUser.DTO result = service.edit(editInput);

        assertSame(normalizedEditInput, result);
        verify(repository, never()).invalidateCurrentRepresentativeDept("user-1", "group-user-1");
        verify(eventPublisher, never()).publish(any(HrGroupUser.Event.class));
    }

    /** 일반 가상그룹 소속을 수정할 때는 기존 대표를 조회하거나 해제하지 않고 부서 변경 이벤트도 발행하지 않는다. */
    @Test
    void edit_shouldNotUseRepresentativeDeptLogicForAdditionalGroupRelation() {
        HrGroupUser.DTO editInput = HrGroupUser.DTO
                .builder()
                .oid("group-user-1")
                .userOid("user-1")
                .groupOid("vg-1")
                .orgYn("N")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .startTime(100L)
                .updateUser("actor-1")
                .build();
        HrGroupUser.DTO normalizedEditInput =
                editInput.toBuilder().endTime(CmConst.Date.END_TIME).build();

        when(repository.getForMembershipChange(eq("group-user-1"), nullable(String.class)))
                .thenReturn(normalizedEditInput);
        when(repository.edit(any(HrGroupUser.DTO.class))).thenReturn(normalizedEditInput);

        HrGroupUser.DTO result = service.edit(editInput);

        assertSame(normalizedEditInput, result);
        verify(repository, never()).findRepresentativeForUpdate("user-1");
        verify(repository, never()).invalidateCurrentRepresentativeDept("user-1", "group-user-1");
        verify(eventPublisher, never()).publish(any(HrGroupUser.Event.class));
    }

    /** 기존 대표와 다른 부서를 새 소속으로 등록하면 해제와 저장 후 변경 이벤트가 한 번 발생한다. */
    @Test
    void add_shouldChangeRepresentativeDeptWhenCurrentRepresentativeDeptAlreadyExists() {
        ArgumentCaptor<HrGroupUser.DTO> addCaptor = ArgumentCaptor.forClass(HrGroupUser.DTO.class);
        HrGroupUser.DTO newRepresentativeDept = HrGroupUser.DTO
                .builder()
                .userOid("user-1")
                .groupOid("dept-2")
                .orgYn("Y")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        HrGroupUser.DTO savedRepresentativeDept = HrGroupUser.DTO
                .builder()
                .oid("group-user-2")
                .userOid("user-1")
                .groupOid("dept-2")
                .orgYn("Y")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();

        HrGroupUser.DTO previous = savedRepresentativeDept.toBuilder()
                .oid("group-user-1")
                .groupOid("dept-1")
                .build();
        when(repository.findRepresentativeForUpdate("user-1")).thenReturn(previous);
        when(idGenerator.id()).thenReturn("group-user-2");
        when(hrUserRepository.get("user-1"))
                .thenReturn(
                        HrUser.DTO.builder().oid("user-1").division("EMPLOYEE").build());
        when(hrGroupRepository.get("dept-2"))
                .thenReturn(HrGroup.DTO
                        .builder()
                        .oid("dept-2")
                        .groupType("DEPT")
                        .itemStatus(CmConst.ItemStatus.ENABLED)
                        .build());
        when(repository.add(addCaptor.capture())).thenReturn(savedRepresentativeDept);

        HrGroupUser.DTO result = service.add(newRepresentativeDept);

        assertSame(savedRepresentativeDept, result);
        assertEquals("user-1", addCaptor.getValue().getUserOid());
        assertEquals("dept-2", addCaptor.getValue().getGroupOid());
        assertEquals("Y", addCaptor.getValue().getOrgYn());
        assertEquals(CmConst.ItemStatus.ENABLED, addCaptor.getValue().getItemStatus());

        InOrder inOrder = inOrder(repository, eventPublisher);
        inOrder.verify(repository).invalidateCurrentRepresentativeDept("user-1", "group-user-1");
        inOrder.verify(repository).add(addCaptor.getValue());
        ArgumentCaptor<HrGroupUser.Event> event = ArgumentCaptor.forClass(HrGroupUser.Event.class);
        inOrder.verify(eventPublisher).publish(event.capture());
        assertEquals(
                HrGroupUser.Event.REPRESENTATIVE_DEPT_CHANGE, event.getValue().getEventType());
        assertSame(previous, event.getValue().getBeforeDTO());
        assertSame(savedRepresentativeDept, event.getValue().getDto());
    }

    /** 현재 소속과 미래 예약을 모두 제외하도록 판단을 재정의하면 퇴사 시 저장과 발행을 건너뛴다. */
    @Test
    void cleanupRespectsOverriddenPeriodChecks() {
        DefaultHrGroupUserService custom = spy(service);
        HrGroupUser.DTO current = HrGroupUser.DTO
                .builder()
                .oid("current")
                .startTime(100L)
                .endTime(300L)
                .build();
        HrGroupUser.DTO future =
                current.toBuilder().oid("future").startTime(250L).build();
        when(repository.findActiveAdditionalForUpdate("u")).thenReturn(List.of(current, future));
        doReturn(false).when(custom).isStartedAt(any(), eq(200L));
        doReturn(false).when(custom).isFutureReservedAt(any(), eq(200L));

        List<HrGroupUser.DTO> changed = custom.cleanupForOut("u", 200L, "actor");

        verify(repository, never()).edit(any(HrGroupUser.DTO.class));
        verify(eventPublisher, never()).publish(any(HrGroupUser.Event.class));
        assertTrue(changed.isEmpty());
    }

    /** 퇴사 시각과 같은 시작은 무효화만 하고 이후 예약만 입력 순서로 대표 해제 뒤에 발행한다. */
    @Test
    void cleanupPreservesEventOrderAcrossBoundary() {
        HrGroupUser.DTO dept = HrGroupUser.DTO
                .builder()
                .oid("dept")
                .userOid("u")
                .orgYn("Y")
                .itemStatus("ENABLED")
                .build();
        HrGroupUser.DTO next =
                dept.toBuilder().oid("next").orgYn("N").startTime(201L).build();
        HrGroupUser.DTO boundary =
                next.toBuilder().oid("boundary").startTime(200L).build();
        HrGroupUser.DTO unknown =
                next.toBuilder().oid("unknown").startTime(null).build();
        when(repository.findRepresentativeForUpdate("u")).thenReturn(dept);
        when(repository.findActiveAdditionalForUpdate("u")).thenReturn(List.of(unknown, boundary, next));
        when(repository.edit(any(HrGroupUser.DTO.class))).thenAnswer(call -> call.getArgument(0));

        List<HrGroupUser.DTO> changed = service.cleanupForOut("u", 200L, "actor");

        assertEquals(
                List.of("boundary", "next"),
                changed.stream().map(HrGroupUser.DTO::getOid).toList());
        assertEquals(200L, changed.getFirst().getStartTime());
        assertEquals(CmConst.ItemStatus.DISABLED, changed.getFirst().getItemStatus());
        ArgumentCaptor<HrGroupUser.Event> events = ArgumentCaptor.forClass(HrGroupUser.Event.class);
        verify(eventPublisher, times(2)).publish(events.capture());
        assertEquals(
                HrGroupUser.Event.REPRESENTATIVE_DEPT_CHANGE,
                events.getAllValues().getFirst().getEventType());
        assertEquals(
                HrGroupUser.Event.FUTURE_RESERVED_RELATION_INVALIDATED,
                events.getValue().getEventType());
        assertEquals("next", events.getValue().getDto().getOid());
    }

    /** 늦게 제출된 직무 지정 요청은 새 소속과 기존 소속 모두에서 저장 전에 거부한다. */
    @Test
    void rejectsDisabledJobWithoutChangingMembership(@Mock ShareCodeInterService codes) {
        service = new DefaultHrGroupUserService(
                idGenerator, repository, eventPublisher, hrGroupUserValidator, Optional.of(codes));
        HrGroupUser.DTO row = HrGroupUser.DTO
                .builder()
                .oid("row")
                .userOid("user")
                .groupOid("group")
                .orgYn("N")
                .startTime(100L)
                .jobOid("retired")
                .build();
        doThrow(new CmException(CmErrorCode.DATA_VALIDATE_ERROR)).when(codes).requireSelectable("JOB", "retired");
        when(repository.getForMembershipChange("row", "user"))
                .thenReturn(row.toBuilder().jobOid("previous").build());
        assertThrows(CmException.class, () -> service.add(row));
        assertThrows(CmException.class, () -> service.edit(row));
        verify(codes, times(2)).requireSelectable("JOB", "retired");
        verify(repository, never()).add(any(HrGroupUser.DTO.class));
        verify(repository, never()).edit(any(HrGroupUser.DTO.class));
    }
}
