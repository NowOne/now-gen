package com.nowone.hr.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.dto.validator.CmValidator;
import com.nowone.cm.dto.validator.ValidTarget;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmException;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.persistence.HrGroupRepository;
import com.nowone.hr.persistence.HrGroupUserRepository;
import com.nowone.hr.persistence.HrUserRepository;
import com.nowone.hr.service.validator.HrGroupUserValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class HrGroupUserPeriodOverlapTest {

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

    /** 실제 소속 유효성 검사기와 저장소 대역을 연결한다. */
    @BeforeEach
    void setUp() {
        hrGroupUserValidator = new HrGroupUserValidator(hrGroupRepository, hrUserRepository);
        service = new DefaultHrGroupUserService(idGenerator, repository, eventPublisher, hrGroupUserValidator);
    }

    /** 충돌 오류는 입력한 사용자와 그룹을 식별한다. 건수 조회는 기존 관계 OID를 반환하지 않는다. */
    @Test
    void add_shouldIdentifyUserAndGroupWhenRejectingOverlap() {
        HrGroupUser.DTO dto = additionalGroupRelation(null, 100L, 200L, CmConst.ItemStatus.ENABLED);
        when(repository.countOverlappingAdditionalGroup("user-1", "vg-1", 100L, 200L, null))
                .thenReturn(1L);

        CmException error = assertThrows(CmException.class, () -> service.add(dto));

        assertEquals("periodOverlap", error.getMsgNameId());
        assertEquals("user-1", error.getMsgArgs()[0]);
        assertEquals("vg-1", error.getMsgArgs()[1]);
        verify(repository, never()).add(any(HrGroupUser.DTO.class));
    }

    /** 수정 중인 소속을 제외하고도 같은 사용자와 그룹에 겹치는 기간이 한 건 남으면 periodOverlap 오류로 저장을 거부한다. */
    @Test
    void edit_shouldRejectOverlapWithDifferentAdditionalGroupRelation() {
        HrGroupUser.DTO dto = additionalGroupRelation("group-user-2", 100L, 200L, CmConst.ItemStatus.ENABLED);
        when(repository.getForMembershipChange("group-user-2", "user-1")).thenReturn(dto);
        when(repository.countOverlappingAdditionalGroup("user-1", "vg-1", 100L, 200L, "group-user-2"))
                .thenReturn(1L);

        CmException error = assertThrows(CmException.class, () -> service.edit(dto));

        assertEquals("periodOverlap", error.getMsgNameId());
        verify(repository, never()).edit(any(HrGroupUser.DTO.class));
    }

    /** 기존 기간을 그대로 저장할 때 자기 자신과 충돌하지 않도록 중복 조회에 수정 대상 OID를 제외 조건으로 전달한다. */
    @Test
    void edit_shouldIgnoreSelfWhenCheckingAdditionalGroupRelationOverlap() {
        HrGroupUser.DTO dto = additionalGroupRelation("group-user-1", 100L, 200L, CmConst.ItemStatus.ENABLED);
        when(repository.getForMembershipChange("group-user-1", "user-1")).thenReturn(dto);
        when(repository.edit(any(HrGroupUser.DTO.class))).thenReturn(dto);

        service.edit(dto);

        verify(repository).countOverlappingAdditionalGroup("user-1", "vg-1", 100L, 200L, "group-user-1");
        verify(repository).edit(any(HrGroupUser.DTO.class));
    }

    /** 비활성으로 등록하는 관계는 활성 기간 중복 검사 대상에서 제외한다. */
    @Test
    void add_shouldSkipOverlapCheckForDisabledInput() {
        HrGroupUser.DTO dto = additionalGroupRelation("group-user-2", 100L, 200L, CmConst.ItemStatus.DISABLED);
        when(repository.add(any(HrGroupUser.DTO.class))).thenReturn(dto);

        service.add(dto);

        verify(repository, never()).countOverlappingAdditionalGroup(any(), any(), any(), any(), any());
        verify(repository).add(any(HrGroupUser.DTO.class));
    }

    /** 인접 기간을 저장소가 중복 0건으로 판단하면 입력 경계를 그대로 전달하고 등록한다. */
    @Test
    void add_shouldPreservePeriodBoundsWhenRepositoryFindsNoOverlap() {
        HrGroupUser.DTO dto = additionalGroupRelation(null, 100L, 150L, CmConst.ItemStatus.ENABLED);
        when(idGenerator.id()).thenReturn("group-user-2");
        when(repository.add(any(HrGroupUser.DTO.class)))
                .thenReturn(dto.toBuilder().oid("group-user-2").build());

        service.add(dto);

        verify(repository).countOverlappingAdditionalGroup("user-1", "vg-1", 100L, 150L, null);
        verify(repository).add(any(HrGroupUser.DTO.class));
    }

    /** 등록 시 입력 OID가 있더라도 수정처럼 자기 자신을 제외하지 않는다. */
    @Test
    void add_shouldRejectOverlapWithoutExcludingSuppliedOid() {
        HrGroupUser.DTO dto = additionalGroupRelation("group-user-1", 100L, 200L, CmConst.ItemStatus.ENABLED);
        when(repository.countOverlappingAdditionalGroup("user-1", "vg-1", 100L, 200L, null))
                .thenReturn(1L);

        CmException error = assertThrows(CmException.class, () -> service.add(dto));

        assertEquals("periodOverlap", error.getMsgNameId());
        verify(repository, never()).add(any(HrGroupUser.DTO.class));
    }

    /** 대표 부서 여부와 활성 상태를 별도 필드로 지정한 일반 그룹 관계를 만든다. */
    private HrGroupUser.DTO additionalGroupRelation(String oid, Long startTime, Long endTime, String itemStatus) {
        return HrGroupUser.DTO
                .builder()
                .oid(oid)
                .userOid("user-1")
                .groupOid("vg-1")
                .orgYn("N")
                .itemStatus(itemStatus)
                .startTime(startTime)
                .endTime(endTime)
                .build();
    }
}
