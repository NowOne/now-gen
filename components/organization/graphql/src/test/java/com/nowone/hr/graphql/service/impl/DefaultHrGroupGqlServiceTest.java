package com.nowone.hr.graphql.service.impl;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.dto.KeyValueDTO;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.service.HrGroupService;
import com.nowone.hr.service.HrGroupUserService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultHrGroupGqlServiceTest {

    @Mock
    private HrGroupService hrGroupService;

    @Mock
    private HrGroupUserService hrGroupUserService;

    private DefaultHrGroupGqlService service;

    @BeforeEach
    void setUp() {
        service = new DefaultHrGroupGqlService(hrGroupService, hrGroupUserService);
    }

    @Test
    void changeParentOrder_shouldDelegateToHrGroupService() {
        HrGroup.DTO expected = HrGroup.DTO.builder().oid("group-1").build();

        when(hrGroupService.changeParentOrder("group-1", "parent-1", "pre-1")).thenReturn(expected);

        HrGroup.DTO result = service.changeParentOrder("group-1", "parent-1", "pre-1");

        assertSame(expected, result);
        verify(hrGroupService).changeParentOrder("group-1", "parent-1", "pre-1");
    }

    @Test
    void changeUseYn_shouldDelegateToHrGroupService() {
        HrGroup.DTO expected =
                HrGroup.DTO.builder().oid("group-1").useYn(CmConst.NO).build();

        when(hrGroupService.changeUseYn("group-1", CmConst.NO)).thenReturn(expected);

        HrGroup.DTO result = service.changeUseYn("group-1", CmConst.NO);

        assertSame(expected, result);
        verify(hrGroupService).changeUseYn("group-1", CmConst.NO);
    }

    @Test
    void groupUserCount_shouldDelegateToHrGroupUserService() {
        List<KeyValueDTO<Long>> expected = List.of(new KeyValueDTO<>("group-1", 2L));

        when(hrGroupUserService.getUserCount("VG")).thenReturn(expected);

        List<KeyValueDTO<Long>> result = service.groupUserCount("VG");

        assertSame(expected, result);
        verify(hrGroupUserService).getUserCount("VG");
    }
}
