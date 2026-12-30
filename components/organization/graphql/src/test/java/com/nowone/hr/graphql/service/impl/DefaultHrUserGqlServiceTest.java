package com.nowone.hr.graphql.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.service.HrProfileService;
import com.nowone.hr.service.HrUserService;
import com.nowone.share.cmm.dto.ShareCode;
import com.nowone.share.inter.ShareModelInterService;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultHrUserGqlServiceTest {

    @Mock
    private HrUserService hrUserService;

    @Mock
    private ShareModelInterService shareModelService;

    @Mock
    private HrProfileService hrProfileService;

    @Mock
    private LoggedInfoService loggedInfoService;

    private DefaultHrUserGqlService service;

    @BeforeEach
    void setUp() {
        service = new DefaultHrUserGqlService(hrUserService, shareModelService, hrProfileService, loggedInfoService);
    }

    /** 인사 관리 화면의 수정도 요청자와 회사의 필드 권한을 확인하는 서비스로 보낸다. */
    @Test
    void editsThroughProfilePolicy() {
        HrUser.DTO patch = HrUser.DTO.builder().oid("employee").userName("new").build();
        CmUserInfo actor = CmUserInfo.builder().oid("admin").compOid("A").build();
        when(loggedInfoService.loginUser()).thenReturn(actor);
        when(hrProfileService.change(actor, patch, true)).thenReturn(patch);
        assertSame(patch, service.edit(patch));
        verify(hrProfileService).change(actor, patch, true);
    }

    @Test
    void get_shouldDelegateToHrUserService() {
        HrUser.DTO expected = HrUser.DTO.builder().oid("user-oid-1").build();

        when(hrUserService.get("user-oid-1", false)).thenReturn(expected);

        HrUser.DTO result = service.get("user-oid-1");

        assertSame(expected, result);
        verify(hrUserService).get("user-oid-1", false);
    }

    @Test
    void getWithOrigin_shouldDelegateOriginFlagToHrUserService() {
        HrUser.DTO expected = HrUser.DTO
                .builder()
                .oid("user-oid-1")
                .userEmail("hong@example.com")
                .build();

        when(hrUserService.get("user-oid-1", true)).thenReturn(expected);

        HrUser.DTO result = service.get("user-oid-1", true);

        assertSame(expected, result);
        verify(hrUserService).get("user-oid-1", true);
    }

    @Test
    void getByUserId_shouldDelegateToHrUserService() {
        HrUser.DTO expected =
                HrUser.DTO.builder().oid("user-oid-1").userId("user-1").build();

        when(hrUserService.getByUserId("user-1", false)).thenReturn(expected);

        HrUser.DTO result = service.getByUserId("user-1");

        assertSame(expected, result);
        verify(hrUserService).getByUserId("user-1", false);
    }

    @Test
    void list_shouldDelegateToHrUserService() {
        SearchParam searchParam = SearchParam.builder().build();
        List<HrUser.DTO> expected =
                List.of(HrUser.DTO.builder().oid("user-oid-1").build());

        when(hrUserService.list(searchParam)).thenReturn(expected);

        List<HrUser.DTO> result = service.list(searchParam);

        assertSame(expected, result);
        verify(hrUserService).list(searchParam);
    }

    /** 직위·직급·직책은 한 페이지에 같은 참조가 반복되어도 한 번씩만 조회한다. */
    @Test
    void keepsDisabledPositionAndActiveGradeAndDutyInPage() {
        HrUser.DTO row =
                HrUser.DTO.builder().positionOid("p").gradeOid("g").dutyOid("d").build();
        SearchParam query = SearchParam.builder().build();
        when(hrUserService.listWithPage(query)).thenReturn(new PageResult<>(List.of(row, row), 2, 10, 12L));
        when(shareModelService.getCodeMap("POSITION")).thenReturn(Map.of());
        when(shareModelService.getCodeMap("GRADE")).thenReturn(Map.of("g", "선임"));
        when(shareModelService.getCodeMap("DUTY")).thenReturn(Map.of("d", "팀장"));
        when(shareModelService.listShareCode(List.of("p")))
                .thenReturn(Map.of(
                        "p",
                        ShareCode.DTO
                                .builder()
                                .oid("p")
                                .codeType("POSITION")
                                .itemStatus("DISABLED")
                                .codeName("이전 직위")
                                .build()));
        PageResult<HrUser.DTO> result = service.listWithPage(query);
        assertEquals(12L, result.getTotalCount());
        assertEquals("이전 직위", result.getList().getFirst().getPositionName());
        assertEquals("선임", result.getList().getLast().getGradeName());
        assertEquals("팀장", result.getList().getLast().getDutyName());
        verify(shareModelService).listShareCode(List.of("p"));
    }
}
