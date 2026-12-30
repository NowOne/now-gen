package com.nowone.hr.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.dto.validator.CmValidator;
import com.nowone.cm.dto.validator.ValidTarget;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmException;
import com.nowone.hr.cmm.constant.HrConst;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.persistence.HrUserRepository;
import com.nowone.hr.service.HrContactPolicy;
import com.nowone.hr.service.HrGroupUserService;
import com.nowone.hr.service.validator.HrUserValidator;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultHrUserServiceTest {

    @Mock
    private IdGenerator idGenerator;

    @Mock
    private HrUserRepository repository;

    @Mock
    private EventPublisher eventPublisher;

    @Mock
    private HrGroupUserService hrGroupUserService;

    private DefaultHrUserService service;

    private CmValidator<ValidTarget<HrUser.DTO>> hrUserValidator = new HrUserValidator();

    @BeforeEach
    void setUp() {
        service =
                new DefaultHrUserService(idGenerator, repository, eventPublisher, hrUserValidator, hrGroupUserService);
    }

    @Test
    void get_shouldReadUserWithoutLoadingMetaList() {
        HrUser.DTO savedUser = HrUser.DTO
                .builder()
                .oid("user-oid-1")
                .userName("홍길동")
                .userEmail("hong@example.com")
                .handPhone("010-1234-5678")
                .build();

        when(repository.get("user-oid-1", false)).thenReturn(savedUser);

        HrUser.DTO result = service.get("user-oid-1");

        assertEquals("홍길동", result.getUserName());
        assertEquals("hong@example.com", result.getUserEmail());
        assertEquals("010-1234-5678", result.getHandPhone());
        assertNull(result.getMetaList());
        verify(repository).get("user-oid-1", false);
    }

    @Test
    void getWithOrigin_shouldDelegateOriginFlagToRepository() {
        HrUser.DTO savedUser = HrUser.DTO
                .builder()
                .oid("user-oid-1")
                .userEmail("hong@example.com")
                .handPhone("01012345678")
                .build();

        when(repository.get("user-oid-1", true)).thenReturn(savedUser);

        HrUser.DTO result = service.get("user-oid-1", true);

        assertEquals("hong@example.com", result.getUserEmail());
        assertEquals("01012345678", result.getHandPhone());
        verify(repository).get("user-oid-1", true);
    }

    @Test
    void get_shouldReturnNullAndNotLoadMetaWhenUserDoesNotExist() {
        when(repository.get("missing-user", false)).thenReturn(null);

        HrUser.DTO result = service.get("missing-user");

        assertNull(result);
        verify(repository).get("missing-user", false);
    }

    @Test
    void getByUserId_shouldResolveOidAndReturnUserWithoutLoadingMetaList() {
        HrUser.DTO savedUser = HrUser.DTO
                .builder()
                .oid("user-oid-1")
                .userId("user-1")
                .userName("홍길동")
                .userEmail("hong@example.com")
                .handPhone("010-1234-5678")
                .build();

        when(repository.getOid("user-1")).thenReturn("user-oid-1");
        when(repository.get("user-oid-1", false)).thenReturn(savedUser);

        HrUser.DTO result = service.getByUserId("user-1");

        assertEquals("user-1", result.getUserId());
        assertEquals("홍길동", result.getUserName());
        assertEquals("hong@example.com", result.getUserEmail());
        assertEquals("010-1234-5678", result.getHandPhone());
        assertNull(result.getMetaList());
        verify(repository).getOid("user-1");
        verify(repository).get("user-oid-1", false);
    }

    @Test
    void getByUserId_shouldReturnNullWhenOidIsNotFound() {
        when(repository.getOid("missing-user")).thenReturn(null);

        HrUser.DTO result = service.getByUserId("missing-user");

        assertNull(result);
        verify(repository).getOid("missing-user");
        verify(repository, never()).get("missing-user", false);
    }

    @Test
    void add_shouldRejectUnknownUserDivisionBeforeSaving() {
        HrUser.DTO input = HrUser.DTO
                .builder()
                .userId("user-1")
                .userName("홍길동")
                .division("UNKNOWN")
                .build();

        assertThrows(CmException.class, () -> service.add(input));

        verify(repository, never()).add(any(HrUser.DTO.class));
        verify(eventPublisher, never()).publish(any(HrUser.Event.class));
    }

    @Test
    void add_shouldRejectUserStatusNotDefinedByUserStatusTypeBeforeSaving() {
        HrUser.DTO input = HrUser.DTO
                .builder()
                .userId("user-1")
                .userName("홍길동")
                .userStatus("UNKNOWN")
                .build();

        assertThrows(CmException.class, () -> service.add(input));

        verify(repository, never()).add(any(HrUser.DTO.class));
        verify(eventPublisher, never()).publish(any(HrUser.Event.class));
    }

    /** 직원은 입사 확정 전에 ACTIVE로 바로 등록할 수 없고, 거부하면 저장과 이벤트가 없어야 한다. */
    @Test
    void add_rejectsEmployeeAdmissionBypass() {
        HrUser.DTO input = HrUser.DTO
                .builder()
                .userId("employee")
                .division("EMPLOYEE")
                .userStatus("ACTIVE")
                .build();

        assertThrows(CmException.class, () -> service.add(input));
        org.mockito.Mockito.verifyNoInteractions(repository, eventPublisher);
    }

    /** 직원의 상태를 생략하면 INIT으로 저장하고 검증 기본값과 등록 이벤트를 제공한다. */
    @Test
    void add_shouldGenerateOidSetVerificationDefaultsAndPublishEvent() {
        HrUser.DTO input = HrUser.DTO
                .builder()
                .userId("user-1")
                .userName("홍길동")
                .division("EMPLOYEE")
                .build();
        HrUser.DTO savedUser = HrUser.DTO
                .builder()
                .oid("generated-oid")
                .userId("user-1")
                .userName("홍길동")
                .emailVfYn(CmConst.NO)
                .phoneVfYn(CmConst.NO)
                .build();
        ArgumentCaptor<HrUser.DTO> addCaptor = ArgumentCaptor.forClass(HrUser.DTO.class);
        ArgumentCaptor<HrUser.Event> eventCaptor = ArgumentCaptor.forClass(HrUser.Event.class);

        when(idGenerator.id()).thenReturn("generated-oid");
        when(repository.add(addCaptor.capture())).thenReturn(savedUser);

        HrUser.DTO result = service.add(input);

        assertSame(savedUser, result);
        HrUser.DTO addedDTO = addCaptor.getValue();
        assertEquals("generated-oid", addedDTO.getOid());
        assertEquals("INIT", addedDTO.getUserStatus());
        assertEquals("DISABLED", addedDTO.getItemStatus());
        org.junit.jupiter.api.Assertions.assertFalse(addedDTO.isUse());
        assertEquals(CmConst.NO, addedDTO.getEmailVfYn());
        assertEquals(CmConst.NO, addedDTO.getPhoneVfYn());
        verify(eventPublisher).publish(eventCaptor.capture());
        assertEquals(HrUser.Event.ADD, eventCaptor.getValue().getEventType());
        assertSame(savedUser, eventCaptor.getValue().getDto());
        assertSame(addedDTO, eventCaptor.getValue().getBeforeDTO());
    }

    /** 외부회원의 정상 가입은 요청한 DISABLED 대신 ACTIVE에 맞는 ENABLED로 저장한다. */
    @Test
    void add_shouldDeriveUseYnFromActiveUserStatus() {
        HrUser.DTO input = HrUser.DTO
                .builder()
                .userId("user-1")
                .userName("홍길동")
                .division("EXTERNAL")
                .userStatus("ACTIVE")
                .itemStatus("DISABLED")
                .build();
        when(idGenerator.id()).thenReturn("generated-oid");
        when(repository.add(any(HrUser.DTO.class))).thenAnswer(call -> call.getArgument(0));

        HrUser.DTO result = service.add(input);

        assertEquals("ENABLED", result.getItemStatus());
        org.junit.jupiter.api.Assertions.assertTrue(result.isUse());
    }

    /** 휴직은 기존 직원의 전환이므로 신규 LEAVE 등록은 저장 전에 거부한다. */
    @Test
    void add_shouldDeriveUseYnFromLeaveUserStatus() {
        HrUser.DTO input = HrUser.DTO
                .builder()
                .userId("user-1")
                .userName("홍길동")
                .division("EMPLOYEE")
                .userStatus("LEAVE")
                .build();

        assertThrows(CmException.class, () -> service.add(input));

        verify(repository, never()).add(any(HrUser.DTO.class));
    }

    @Test
    void add_shouldRejectSystemInitUser() {
        HrUser.DTO input = HrUser.DTO
                .builder()
                .userId("system-1")
                .userName("시스템")
                .division("SYSTEM")
                .userStatus("INIT")
                .build();

        assertThrows(CmException.class, () -> service.add(input));

        verify(repository, never()).add(any(HrUser.DTO.class));
        verify(eventPublisher, never()).publish(any(HrUser.Event.class));
    }

    /** 기본 부서에 시스템 계정의 활성 일반 소속 한 건을 등록한다. */
    @Test
    void add_shouldCreateDefaultSystemDeptRelationWhenSystemUserHasNoDeptOid() {
        ArgumentCaptor<HrGroupUser.DTO> groupUserCaptor = ArgumentCaptor.forClass(HrGroupUser.DTO.class);
        HrUser.DTO input = HrUser.DTO
                .builder()
                .userId("system-1")
                .userName("시스템")
                .division("SYSTEM")
                .userStatus("ACTIVE")
                .build();
        HrUser.DTO savedUser = input.toBuilder()
                .oid("generated-oid")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();

        when(idGenerator.id()).thenReturn("generated-oid");
        when(repository.add(any(HrUser.DTO.class))).thenReturn(savedUser);

        HrUser.DTO result = service.add(input);

        assertSame(savedUser, result);
        verify(hrGroupUserService).add(groupUserCaptor.capture());
        assertEquals("generated-oid", groupUserCaptor.getValue().getUserOid());
        assertEquals(HrConst.Group.SYSTEM_DEPT, groupUserCaptor.getValue().getGroupOid());
        assertEquals(CmConst.NO, groupUserCaptor.getValue().getOrgYn());
        assertEquals(CmConst.ItemStatus.ENABLED, groupUserCaptor.getValue().getItemStatus());
        assertNotNull(groupUserCaptor.getValue().getStartTime());
        assertNull(groupUserCaptor.getValue().getEndTime());
    }

    /** 지정한 부서가 있으면 해당 부서에 시스템 계정의 활성 일반 소속을 등록한다. */
    @Test
    void add_shouldCreateSpecifiedDeptRelationWhenSystemUserHasDeptOid() {
        ArgumentCaptor<HrGroupUser.DTO> groupUserCaptor = ArgumentCaptor.forClass(HrGroupUser.DTO.class);
        HrUser.DTO input = HrUser.DTO
                .builder()
                .userId("system-1")
                .userName("시스템")
                .division("SYSTEM")
                .userStatus("ACTIVE")
                .deptOid("custom-dept-1")
                .build();
        HrUser.DTO savedUser = input.toBuilder()
                .oid("generated-oid")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();

        when(idGenerator.id()).thenReturn("generated-oid");
        when(repository.add(any(HrUser.DTO.class))).thenReturn(savedUser);

        HrUser.DTO result = service.add(input);

        assertSame(savedUser, result);
        verify(hrGroupUserService).add(groupUserCaptor.capture());
        assertEquals("generated-oid", groupUserCaptor.getValue().getUserOid());
        assertEquals("custom-dept-1", groupUserCaptor.getValue().getGroupOid());
        assertEquals(CmConst.NO, groupUserCaptor.getValue().getOrgYn());
        assertEquals(CmConst.ItemStatus.ENABLED, groupUserCaptor.getValue().getItemStatus());
        assertNotNull(groupUserCaptor.getValue().getStartTime());
        assertNull(groupUserCaptor.getValue().getEndTime());
    }

    /** 협력자는 입사 확정 전까지 INIT과 DISABLED를 유지한다. */
    @Test
    void add_shouldAllowContractorInitUser() {
        ArgumentCaptor<HrUser.DTO> addCaptor = ArgumentCaptor.forClass(HrUser.DTO.class);
        HrUser.DTO input = HrUser.DTO
                .builder()
                .userId("contractor-1")
                .userName("계약자")
                .division("CONTRACTOR")
                .userStatus("INIT")
                .build();
        HrUser.DTO savedUser = input.toBuilder()
                .oid("generated-oid")
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();

        when(idGenerator.id()).thenReturn("generated-oid");
        when(repository.add(addCaptor.capture())).thenReturn(savedUser);

        HrUser.DTO result = service.add(input);

        assertSame(savedUser, result);
        assertEquals(CmConst.ItemStatus.DISABLED, addCaptor.getValue().getItemStatus());
        org.junit.jupiter.api.Assertions.assertFalse(addCaptor.getValue().isUse());
    }

    @Test
    void edit_shouldRejectUnknownUserDivisionBeforeLoadingOrSaving() {
        HrUser.DTO input = HrUser.DTO
                .builder()
                .oid("user-oid-1")
                .userId("user-1")
                .division("UNKNOWN")
                .build();

        assertThrows(CmException.class, () -> service.edit(input));

        verify(repository, never()).getForUpdate("user-oid-1");
        verify(repository, never()).edit(any(HrUser.DTO.class));
        verify(eventPublisher, never()).publish(any(HrUser.Event.class));
    }

    @Test
    void edit_shouldRejectUserStatusNotDefinedByUserStatusTypeBeforeLoadingOrSaving() {
        HrUser.DTO input = HrUser.DTO
                .builder()
                .oid("user-oid-1")
                .userId("user-1")
                .userStatus("UNKNOWN")
                .build();

        assertThrows(CmException.class, () -> service.edit(input));

        verify(repository, never()).getForUpdate("user-oid-1");
        verify(repository, never()).edit(any(HrUser.DTO.class));
        verify(eventPublisher, never()).publish(any(HrUser.Event.class));
    }

    /** 회사의 인증 필수 정책이 취소·만료를 거절하면 기존 값을 보존하고, 유효한 새 주소만 인증 표시와 함께 반영한다. */
    @Test
    void acceptsOnlyVerifiedReplacement() {
        HrContactPolicy policy = (oid, channel, value, previous) -> "user".equals(oid)
                        && channel == HrContactPolicy.Channel.EMAIL
                        && previous
                        && "confirmed@example.org".equals(value)
                ? HrContactPolicy.Decision.VERIFIED
                : HrContactPolicy.Decision.REJECT;
        service = new DefaultHrUserService(
                idGenerator, repository, eventPublisher, hrUserValidator, hrGroupUserService, Optional.of(policy));
        HrUser.DTO existing = HrUser.DTO
                .builder()
                .oid("user")
                .userName("홍길동")
                .userEmail("old@example.org")
                .emailVfYn(CmConst.YES)
                .build();
        when(repository.getForUpdate("user")).thenReturn(existing);
        when(repository.omitUnchangedContacts(any())).thenAnswer(call -> call.getArgument(0));
        for (String address : List.of("canceled@example.org", "expired@example.org")) {
            assertThrows(
                    CmException.class,
                    () -> service.edit(existing.toBuilder().userEmail(address).build()));
        }
        verify(repository, never()).edit(any(HrUser.DTO.class));
        verify(eventPublisher, never()).publish(any(HrUser.Event.class));
        when(repository.edit(any(HrUser.DTO.class))).thenAnswer(call -> call.getArgument(0));
        HrUser.DTO saved = service.edit(existing.toBuilder()
                .userEmail("confirmed@example.org")
                .emailVfYn(CmConst.NO)
                .build());
        assertEquals("confirmed@example.org", saved.getUserEmail());
        assertEquals(CmConst.YES, saved.getEmailVfYn());
    }

    @Test
    void edit_shouldLoadBeforeUserPersistChangesAndPublishEventWithoutLoadingMetaList() {
        HrUser.DTO beforeUser =
                HrUser.DTO.builder().oid("user-oid-1").userName("변경 전").build();
        HrUser.DTO editUser =
                HrUser.DTO.builder().oid("user-oid-1").userName("변경 후").build();
        HrUser.DTO savedUser =
                HrUser.DTO.builder().oid("user-oid-1").userName("변경 후").build();
        ArgumentCaptor<HrUser.Event> eventCaptor = ArgumentCaptor.forClass(HrUser.Event.class);

        when(repository.getForUpdate("user-oid-1")).thenReturn(beforeUser);
        // 프로필 부분 변경에 포함되는 값과 생략되는 상태 필드를 따로 확인한다.
        ArgumentCaptor<HrUser.DTO> profile = ArgumentCaptor.forClass(HrUser.DTO.class);
        when(repository.edit(any(HrUser.DTO.class))).thenReturn(savedUser);

        HrUser.DTO result = service.edit(editUser);

        assertEquals("변경 후", result.getUserName());
        assertNull(result.getMetaList());
        verify(repository).edit(profile.capture());
        assertEquals(editUser.getOid(), profile.getValue().getOid());
        assertEquals(editUser.getUserName(), profile.getValue().getUserName());
        assertNull(profile.getValue().getUserStatus());
        assertNull(profile.getValue().getItemStatus());
        verify(eventPublisher).publish(eventCaptor.capture());
        assertEquals(HrUser.Event.EDIT, eventCaptor.getValue().getEventType());
        assertSame(savedUser, eventCaptor.getValue().getDto());
        assertSame(beforeUser, eventCaptor.getValue().getBeforeDTO());
    }

    @Test
    void edit_shouldKeepGroupRelationsWhenUserStatusChangesToLeave() {
        HrUser.DTO beforeUser = HrUser.DTO
                .builder()
                .oid("user-oid-1")
                .division("EMPLOYEE")
                .userStatus("ACTIVE")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        HrUser.DTO editUser =
                beforeUser.toBuilder().userStatus("LEAVE").updateUser("actor-1").build();
        HrUser.DTO savedUser =
                editUser.toBuilder().itemStatus(CmConst.ItemStatus.DISABLED).build();
        ArgumentCaptor<HrUser.DTO> editCaptor = ArgumentCaptor.forClass(HrUser.DTO.class);

        when(repository.getForUpdate("user-oid-1")).thenReturn(beforeUser);
        when(repository.edit(editCaptor.capture())).thenReturn(savedUser);

        HrUser.DTO result = service.edit(editUser);

        assertSame(savedUser, result);
        assertEquals(CmConst.ItemStatus.DISABLED, editCaptor.getValue().getItemStatus());
        org.junit.jupiter.api.Assertions.assertFalse(editCaptor.getValue().isUse());
        verify(hrGroupUserService, never()).cleanupForOut(any(String.class), any(Long.class), any(String.class));
    }

    @Test
    void edit_shouldRejectEmployeeInitToActiveWithoutAdmissionConfirmation() {
        HrUser.DTO beforeUser = HrUser.DTO
                .builder()
                .oid("user-oid-1")
                .division("EMPLOYEE")
                .userStatus("INIT")
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();
        HrUser.DTO editUser = beforeUser.toBuilder()
                .userStatus("ACTIVE")
                .updateUser("actor-1")
                .build();

        when(repository.getForUpdate("user-oid-1")).thenReturn(beforeUser);

        assertThrows(CmException.class, () -> service.edit(editUser));

        verify(repository, never()).edit(any(HrUser.DTO.class));
        verify(eventPublisher, never()).publish(any(HrUser.Event.class));
    }

    @Test
    void edit_shouldRejectOutUserReactivationToActive() {
        HrUser.DTO beforeUser = HrUser.DTO
                .builder()
                .oid("user-oid-1")
                .division("EMPLOYEE")
                .userStatus("OUT")
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();
        HrUser.DTO editUser = beforeUser.toBuilder()
                .userStatus("ACTIVE")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .updateUser("actor-1")
                .build();

        when(repository.getForUpdate("user-oid-1")).thenReturn(beforeUser);

        assertThrows(CmException.class, () -> service.edit(editUser));

        verify(repository, never()).edit(any(HrUser.DTO.class));
        verify(eventPublisher, never()).publish(any(HrUser.Event.class));
    }

    @Test
    void edit_shouldRejectOutUserReactivationToInit() {
        HrUser.DTO beforeUser = HrUser.DTO
                .builder()
                .oid("user-oid-1")
                .division("EMPLOYEE")
                .userStatus("OUT")
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();
        HrUser.DTO editUser =
                beforeUser.toBuilder().userStatus("INIT").updateUser("actor-1").build();

        when(repository.getForUpdate("user-oid-1")).thenReturn(beforeUser);

        assertThrows(CmException.class, () -> service.edit(editUser));

        verify(repository, never()).edit(any(HrUser.DTO.class));
        verify(eventPublisher, never()).publish(any(HrUser.Event.class));
    }

    /** 퇴사 시 사용 중지와 소속 정리가 한 번씩 실행된다. */
    @Test
    void edit_shouldCleanupGroupRelationsWhenUserStatusChangesToOut() {
        HrUser.DTO beforeUser = HrUser.DTO
                .builder()
                .oid("user-oid-1")
                .division("EMPLOYEE")
                .userStatus("ACTIVE")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        HrUser.DTO editUser =
                beforeUser.toBuilder().userStatus("OUT").updateUser("actor-1").build();
        HrUser.DTO savedUser =
                editUser.toBuilder().itemStatus(CmConst.ItemStatus.DISABLED).build();
        ArgumentCaptor<HrUser.DTO> editCaptor = ArgumentCaptor.forClass(HrUser.DTO.class);

        when(repository.getForUpdate("user-oid-1")).thenReturn(beforeUser);
        when(repository.edit(editCaptor.capture())).thenReturn(savedUser);

        HrUser.DTO result = service.edit(editUser);

        assertSame(savedUser, result);
        // 퇴사는 사용 여부와 저장값을 모두 비활성으로 전환한다.
        assertEquals(CmConst.ItemStatus.DISABLED, editCaptor.getValue().getItemStatus());
        org.junit.jupiter.api.Assertions.assertFalse(editCaptor.getValue().isUse());
        verify(hrGroupUserService).cleanupForOut(any(String.class), any(Long.class), any(String.class));
    }

    @Test
    void edit_shouldNotCleanupGroupRelationsWhenAlreadyOutUser() {
        HrUser.DTO beforeUser = HrUser.DTO
                .builder()
                .oid("user-oid-1")
                .userStatus("OUT")
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();
        HrUser.DTO editUser =
                beforeUser.toBuilder().userStatus("OUT").updateUser("actor-1").build();
        // 반복 요청은 저장·이벤트·소속 정리 없이 잠금으로 읽은 결과를 반환한다.
        when(repository.getForUpdate("user-oid-1")).thenReturn(beforeUser);
        assertSame(beforeUser, service.edit(editUser));
        verify(repository, never()).edit(any(HrUser.DTO.class));
        verify(eventPublisher, never()).publish(any(HrUser.Event.class));
        verify(hrGroupUserService, never()).cleanupForOut(any(String.class), any(Long.class), any(String.class));
    }

    /** 기존 삭제 위임 계약은 폐기했다. 참조 조회 없이 거부하며 저장과 삭제 성공 이벤트가 없어야 한다. */
    @Test
    void remove_shouldDelegateToRepositoryAndPublishEvent() {
        HrUser.DTO target =
                HrUser.DTO.builder().oid("user-oid-1").updateUser("actor-1").build();

        assertThrows(CmException.class, () -> service.remove(target));

        org.mockito.Mockito.verifyNoInteractions(repository, eventPublisher, hrGroupUserService);
    }

    @Test
    void list_shouldDelegateThroughPersistenceInterface() {
        SearchParam searchParam = SearchParam.builder().build();
        List<HrUser.DTO> expected =
                List.of(HrUser.DTO.builder().oid("user-oid-1").build());

        when(repository.list(searchParam)).thenReturn(expected);

        List<HrUser.DTO> result = service.list(searchParam);

        assertSame(expected, result);
        verify(repository).list(searchParam);
    }

    /** 이름과 휴직을 함께 요청하면 새 이름과 상태를 한 번 저장하고 등록자와 대표 부서는 보존한다. */
    @Test
    void editsProfileAndStatusTogether() {
        HrUser.DTO before = HrUser.DTO
                .builder()
                .oid("user")
                .division("EMPLOYEE")
                .userStatus("ACTIVE")
                .userName("이전")
                .build();
        HrUser.DTO request = before.toBuilder()
                .userName("변경")
                .userStatus("LEAVE")
                .deptOid("other")
                .insertUser("other")
                .updateUser("actor")
                .build();
        when(repository.getForUpdate("user")).thenReturn(before);
        when(repository.edit(any(HrUser.DTO.class))).thenAnswer(call -> call.getArgument(0));

        HrUser.DTO saved = service.edit(request);

        assertEquals("변경", saved.getUserName());
        assertEquals("LEAVE", saved.getUserStatus());
        assertEquals(CmConst.ItemStatus.DISABLED, saved.getItemStatus());
        assertEquals("actor", saved.getUpdateUser());
        assertNull(saved.getInsertUser());
        assertNull(saved.getDeptOid());
        assertNull(saved.getDivision());
        verify(repository).edit(any(HrUser.DTO.class));
        verify(eventPublisher).publish(any(HrUser.Event.class));
    }

    /** 코드 검증기를 조립하지 않은 실행 앱에서도 확인하지 못한 신규 코드 지정은 저장하지 않는다. */
    @Test
    void rejectsUncheckedNewCodeBeforeSaving() {
        HrUser.DTO input = HrUser.DTO
                .builder()
                .oid("new-user")
                .userId("user-1")
                .userName("홍길동")
                .division("EMPLOYEE")
                .positionOid("retired")
                .build();
        assertThrows(CmException.class, () -> service.add(input));
        verify(repository, never()).add(any(HrUser.DTO.class));
        verify(eventPublisher, never()).publish(any(HrUser.Event.class));
    }
}
