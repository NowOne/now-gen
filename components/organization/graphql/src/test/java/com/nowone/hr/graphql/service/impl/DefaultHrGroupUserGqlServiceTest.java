package com.nowone.hr.graphql.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.service.HrGroupUserService;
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
class DefaultHrGroupUserGqlServiceTest {

    @Mock
    private HrGroupUserService hrGroupUserService;

    @Mock
    private ShareModelInterService shareModelService;

    private DefaultHrGroupUserGqlService service;

    @BeforeEach
    void setUp() {
        service = new DefaultHrGroupUserGqlService(hrGroupUserService, shareModelService);
    }

    @Test
    void list_shouldAttachJobNameWithSingleCodeMapLookup() {
        SearchParam searchParam = SearchParam.builder().build();
        HrGroupUser.DTO firstGroupUser =
                HrGroupUser.DTO.builder().oid("group-user-1").jobOid("job-1").build();
        HrGroupUser.DTO secondGroupUser =
                HrGroupUser.DTO.builder().oid("group-user-2").jobOid("job-2").build();

        when(hrGroupUserService.list(searchParam)).thenReturn(List.of(firstGroupUser, secondGroupUser));
        when(shareModelService.getCodeMap("JOB")).thenReturn(Map.of("job-1", "개발", "job-2", "운영"));

        List<HrGroupUser.DTO> result = service.list(searchParam);

        assertEquals("개발", result.get(0).getJobName());
        assertEquals("운영", result.get(1).getJobName());
        assertNull(firstGroupUser.getJobName());
        assertNull(secondGroupUser.getJobName());
        verify(shareModelService).getCodeMap("JOB");
    }

    @Test
    void listWithPage_shouldAttachJobNameAndPreservePageMetadata() {
        SearchParam searchParam = SearchParam.builder().build();
        HrGroupUser.DTO firstGroupUser =
                HrGroupUser.DTO.builder().oid("group-user-1").jobOid("job-1").build();
        HrGroupUser.DTO secondGroupUser =
                HrGroupUser.DTO.builder().oid("group-user-2").jobOid("job-2").build();
        PageResult<HrGroupUser.DTO> page = new PageResult<>(List.of(firstGroupUser, secondGroupUser), 2, 10, 25L);

        when(hrGroupUserService.listWithPage(searchParam)).thenReturn(page);
        when(shareModelService.getCodeMap("JOB")).thenReturn(Map.of("job-1", "개발", "job-2", "운영"));

        PageResult<HrGroupUser.DTO> result = service.listWithPage(searchParam);

        assertEquals("개발", result.getList().get(0).getJobName());
        assertEquals("운영", result.getList().get(1).getJobName());
        assertEquals(2, result.getPage());
        assertEquals(10, result.getSize());
        assertEquals(25L, result.getTotalCount());
        verify(shareModelService).getCodeMap("JOB");
    }

    @Test
    void listWithPage_shouldReturnOriginalEmptyPageWithoutLoadingCodeMap() {
        SearchParam searchParam = SearchParam.builder().build();
        PageResult<HrGroupUser.DTO> page = new PageResult<>(List.of(), 1, 10, 0L);

        when(hrGroupUserService.listWithPage(searchParam)).thenReturn(page);

        PageResult<HrGroupUser.DTO> result = service.listWithPage(searchParam);

        assertEquals(List.of(), result.getList());
        assertEquals(1, result.getPage());
        assertEquals(10, result.getSize());
        assertEquals(0L, result.getTotalCount());
        verify(shareModelService, never()).getCodeMap("JOB");
    }

    @Test
    void get_shouldAttachJobNameForSingleResult() {
        HrGroupUser.DTO groupUser =
                HrGroupUser.DTO.builder().oid("group-user-1").jobOid("job-1").build();

        when(hrGroupUserService.get("group-user-1")).thenReturn(groupUser);
        when(shareModelService.getCodeMap("JOB")).thenReturn(Map.of("job-1", "개발"));

        HrGroupUser.DTO result = service.get("group-user-1");

        assertEquals("개발", result.getJobName());
    }

    @Test
    void list_shouldNotLoadCodeMapWhenListIsEmpty() {
        SearchParam searchParam = SearchParam.builder().build();

        when(hrGroupUserService.list(searchParam)).thenReturn(List.of());

        List<HrGroupUser.DTO> result = service.list(searchParam);

        assertEquals(List.of(), result);
        verify(shareModelService, never()).getCodeMap("JOB");
    }

    /** 이력에 남은 비활성 코드만 한 번에 보완하고 다른 코드 유형은 표시하지 않는다. */
    @Test
    void keepsDisabledJobNameInHistory() {
        SearchParam query = SearchParam.builder().build();
        HrGroupUser.DTO old = HrGroupUser.DTO.builder().jobOid("old").build();
        HrGroupUser.DTO invalid = HrGroupUser.DTO.builder().jobOid("wrong").build();
        when(hrGroupUserService.list(query)).thenReturn(List.of(old, old, invalid));
        when(shareModelService.getCodeMap("JOB")).thenReturn(Map.of("active", "현직"));
        ShareCode.DTO job = ShareCode.DTO
                .builder()
                .oid("old")
                .codeType("JOB")
                .codeName("이전 직무")
                .itemStatus("DISABLED")
                .build();
        when(shareModelService.listShareCode(List.of("old", "wrong")))
                .thenReturn(Map.of(
                        "old",
                        job,
                        "wrong",
                        job.toBuilder().oid("wrong").codeType("GRADE").build()));
        List<HrGroupUser.DTO> rows = service.list(query);
        assertEquals("이전 직무", rows.getFirst().getJobName());
        assertEquals("이전 직무", rows.get(1).getJobName());
        assertNull(rows.getLast().getJobName());
        verify(shareModelService).listShareCode(List.of("old", "wrong"));
    }
}
