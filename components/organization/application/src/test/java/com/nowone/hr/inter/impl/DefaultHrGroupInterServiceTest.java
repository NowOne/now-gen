package com.nowone.hr.inter.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.google.gson.reflect.TypeToken;
import com.nowone.cm.cache.CmSolidCache;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchColumn;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.cmm.dto.HrGroupMeta;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.service.HrGroupMetaService;
import com.nowone.hr.service.HrGroupService;
import com.nowone.hr.service.HrGroupUserService;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultHrGroupInterServiceTest {

    @Mock
    private HrGroupService hrGroupService;

    @Mock
    private HrGroupMetaService hrGroupMetaService;

    @Mock
    private HrGroupUserService hrGroupUserService;

    @Mock
    private CmSolidCache<String> stringSolidCache;

    private DefaultHrGroupInterService service;

    @BeforeEach
    void setUp() {
        service = new DefaultHrGroupInterService(
                hrGroupService, hrGroupMetaService, hrGroupUserService, stringSolidCache, 300L);
    }

    /** 회사 A의 두 부서 메타를 한 번에 가져와 비활성 메타를 제외한 목록을 같은 회사 키에 저장한다. */
    @Test
    void listDept_shouldLoadMetaWithSingleInQueryGroupByGroupOidAndCacheEnrichedList() {

        HrGroup.DTO dept1 = HrGroup.DTO
                .builder()
                .oid("dept-1")
                .groupType("DEPT")
                .groupName("개발팀")
                .build();
        HrGroup.DTO dept2 = HrGroup.DTO
                .builder()
                .oid("dept-2")
                .groupType("DEPT")
                .groupName("운영팀")
                .build();
        HrGroupMeta.DTO dept1Meta = HrGroupMeta.DTO
                .builder()
                .oid("meta-1")
                .groupOid("dept-1")
                .metaName("지역")
                .metaValue("서울")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        HrGroupMeta.DTO disabled = dept1Meta.toBuilder()
                .oid("old")
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();
        HrGroupMeta.DTO dept2Meta = HrGroupMeta.DTO
                .builder()
                .oid("meta-2")
                .groupOid("dept-2")
                .metaName("지역")
                .metaValue("부산")
                .build();
        ArgumentCaptor<SearchParam> groupSearchCaptor = ArgumentCaptor.forClass(SearchParam.class);
        ArgumentCaptor<SearchParam> metaSearchCaptor = ArgumentCaptor.forClass(SearchParam.class);
        ArgumentCaptor<String> cacheDataCaptor = ArgumentCaptor.forClass(String.class);

        when(stringSolidCache.get("HR_DEPT_LIST:A")).thenReturn(Optional.empty());
        when(hrGroupService.list(groupSearchCaptor.capture())).thenReturn(List.of(dept1, dept2));
        when(hrGroupMetaService.list(metaSearchCaptor.capture())).thenReturn(List.of(dept1Meta, disabled, dept2Meta));

        List<HrGroup.DTO> result = inCompany("A", service::listDept);

        assertEquals(List.of(dept1Meta), result.get(0).getMetaList());
        assertEquals(List.of(dept2Meta), result.get(1).getMetaList());
        assertEquals("DEPT", groupSearchCaptor.getValue().getColumnMap().get("groupType"));
        assertEquals(
                CmConst.ItemStatus.ENABLED,
                groupSearchCaptor.getValue().getColumnMap().get("itemStatus"));
        SearchColumn groupOidColumn = column(metaSearchCaptor.getValue(), "groupOid");
        assertEquals(OpType.IN, groupOidColumn.getOpType());
        assertTrue(groupOidColumn.getKeyword().toString().contains("dept-1"));
        assertTrue(groupOidColumn.getKeyword().toString().contains("dept-2"));
        verify(hrGroupMetaService).list(metaSearchCaptor.getValue());
        verify(stringSolidCache).put(eq("HR_DEPT_LIST:A"), cacheDataCaptor.capture(), eq(300L));
        List<HrGroup.DTO> cachedList =
                JsonUtil.stringToType(cacheDataCaptor.getValue(), new TypeToken<List<HrGroup.DTO>>() {}.getType());
        assertEquals(1, cachedList.get(0).getMetaList().size());
        assertEquals("meta-1", cachedList.get(0).getMetaList().get(0).getOid());
        assertEquals("meta-2", cachedList.get(1).getMetaList().get(0).getOid());
    }

    /** 회사별 캐시에 메타까지 들어 있으면 두 서비스를 다시 호출하지 않는다. */
    @Test
    void listDept_shouldReturnCachedMetaListWithoutReloadingServices() {

        HrGroupMeta.DTO meta =
                HrGroupMeta.DTO.builder().oid("meta-1").groupOid("dept-1").build();
        HrGroup.DTO cachedDept = HrGroup.DTO
                .builder()
                .oid("dept-1")
                .groupType("DEPT")
                .metaList(List.of(meta))
                .build();

        when(stringSolidCache.get("HR_DEPT_LIST:A"))
                .thenReturn(Optional.of(JsonUtil.objectToString(List.of(cachedDept))));

        List<HrGroup.DTO> result = inCompany("A", service::listDept);

        assertEquals("dept-1", result.get(0).getOid());
        assertEquals("meta-1", result.get(0).getMetaList().get(0).getOid());
        verify(hrGroupService, never()).list(org.mockito.ArgumentMatchers.any(SearchParam.class));
        verify(hrGroupMetaService, never()).list(org.mockito.ArgumentMatchers.any(SearchParam.class));
    }

    /** 빈 부서 목록은 메타 조회 없이 반환한다. */
    @Test
    void listDept_shouldNotLoadMetaWhenGroupListIsEmpty() {

        when(stringSolidCache.get("HR_DEPT_LIST:A")).thenReturn(Optional.empty());
        when(hrGroupService.list(org.mockito.ArgumentMatchers.any(SearchParam.class)))
                .thenReturn(List.of());

        List<HrGroup.DTO> result = inCompany("A", service::listDept);

        assertTrue(result.isEmpty());
        verify(hrGroupMetaService, never()).list(org.mockito.ArgumentMatchers.any(SearchParam.class));
    }

    /** null 자리는 유지하지만 메타 조회의 그룹 식별자에는 넣지 않는다. */
    @Test
    void listDept_shouldKeepNullGroupWithoutLoadingMetaForIt() {

        HrGroup.DTO dept = HrGroup.DTO.builder().oid("dept-1").groupType("DEPT").build();
        HrGroupMeta.DTO meta =
                HrGroupMeta.DTO.builder().oid("meta-1").groupOid("dept-1").build();

        when(stringSolidCache.get("HR_DEPT_LIST:A")).thenReturn(Optional.empty());
        when(hrGroupService.list(org.mockito.ArgumentMatchers.any(SearchParam.class)))
                .thenReturn(java.util.Arrays.asList(null, dept));
        when(hrGroupMetaService.list(org.mockito.ArgumentMatchers.any(SearchParam.class)))
                .thenReturn(List.of(meta));

        List<HrGroup.DTO> result = inCompany("A", service::listDept);

        assertEquals(null, result.get(0));
        assertEquals(List.of(meta), result.get(1).getMetaList());
    }

    /** 같은 회사의 가상그룹은 부서 목록과 다른 키에 메타를 포함해 저장한다. */
    @Test
    void listVuGroup_shouldUseVuGroupCacheKeyAndAttachMetaList() {

        HrGroup.DTO vuGroup = HrGroup.DTO.builder().oid("vg-1").groupType("VG").build();
        HrGroupMeta.DTO meta =
                HrGroupMeta.DTO.builder().oid("meta-vg-1").groupOid("vg-1").build();
        ArgumentCaptor<SearchParam> groupSearchCaptor = ArgumentCaptor.forClass(SearchParam.class);

        when(stringSolidCache.get("HR_VUGROUP_LIST:A")).thenReturn(Optional.empty());
        when(hrGroupService.list(groupSearchCaptor.capture())).thenReturn(List.of(vuGroup));
        when(hrGroupMetaService.list(org.mockito.ArgumentMatchers.any(SearchParam.class)))
                .thenReturn(List.of(meta));

        List<HrGroup.DTO> result = inCompany("A", service::listVuGroup);

        assertEquals("VG", groupSearchCaptor.getValue().getColumnMap().get("groupType"));
        assertEquals(List.of(meta), result.get(0).getMetaList());
        verify(stringSolidCache).put(eq("HR_VUGROUP_LIST:A"), org.mockito.ArgumentMatchers.any(String.class), eq(300L));
    }

    /** 겸직 시작 시각은 허용하고 종료 시각과 예약 기간은 거절한다. AM 무효화 목록과 구분한다. */
    @Test
    void admissionChecksMembershipBoundaries() {
        when(hrGroupService.list(org.mockito.ArgumentMatchers.any(SearchParam.class)))
                .thenReturn(List.of(
                        HrGroup.DTO.builder().oid("A").itemStatus("ENABLED").build()));
        when(hrGroupUserService.list(org.mockito.ArgumentMatchers.any(SearchParam.class)))
                .thenReturn(List.of(HrGroupUser.DTO
                        .builder()
                        .userOid("u")
                        .groupOid("A")
                        .itemStatus("ENABLED")
                        .orgYn("N")
                        .startTime(100L)
                        .endTime(200L)
                        .build()));
        assertEquals(false, service.hasActiveMembership("u", List.of("A"), 99L));
        assertTrue(service.hasActiveMembership("u", List.of("A"), 100L));
        assertEquals(false, service.hasActiveMembership("u", List.of("A"), 200L));
    }

    /** AM 무효화는 종료·예약 소속도 포함해야 하므로 단일·복수 그룹 모두 그룹과 소속 상태만 지정한다. */
    @Test
    void invalidationIncludesPastAndReservedMemberships() {
        ArgumentCaptor<SearchParam> captor = ArgumentCaptor.forClass(SearchParam.class);
        when(hrGroupUserService.list(captor.capture()))
                .thenReturn(List.of(
                        HrGroupUser.DTO.builder().userOid("past").endTime(100L).build(),
                        HrGroupUser.DTO
                                .builder()
                                .userOid("future")
                                .startTime(CmConst.Date.END_TIME)
                                .build()));

        assertEquals(List.of("past", "future"), service.listGroupUser("A"));
        assertEquals(List.of("past", "future"), service.listGroupUser(List.of("A", "B")));
        assertEquals(List.of(), service.listGroupUser(List.of()));
        assertEquals(2, captor.getAllValues().size());
        assertEquals(
                Map.of("groupOid", "A", "itemStatus", "ENABLED"),
                captor.getAllValues().getFirst().getColumnMap());
        assertEquals(
                Map.of("groupOid", List.of("A", "B"), "itemStatus", "ENABLED"),
                captor.getValue().getColumnMap());
        assertEquals(OpType.IN, column(captor.getValue(), "groupOid").getOpType());
    }

    /** 요청이 없거나 회사가 비어 있으면 공용 키에 접근하지 않고 원본 목록만 조회한다. */
    @Test
    void bypassesCacheWithoutCompany() {
        when(hrGroupService.list(org.mockito.ArgumentMatchers.any(SearchParam.class)))
                .thenReturn(List.of());
        assertEquals(List.of(), service.listDept());
        assertEquals(List.of(), inCompany(" ", service::listVuGroup));
        assertEquals(List.of(), inCompany(null, service::listDept));
        org.mockito.Mockito.verifyNoInteractions(stringSolidCache);
    }

    /** 회사 A와 B의 목록을 분리하고 300초 만료 경계와 변경에 따른 키 삭제 후만 다시 읽는다. */
    @Test
    void isolatesCompaniesAndReloadsOnExpiryOrRemoval() {
        AtomicLong seconds = new AtomicLong();
        Map<String, CachedList> entries = new HashMap<>();
        when(stringSolidCache.get(anyString())).thenAnswer(call -> {
            CachedList entry = entries.get(call.getArgument(0, String.class));
            return entry != null && seconds.get() < entry.expiresAt() ? Optional.of(entry.value()) : Optional.empty();
        });
        doAnswer(call -> {
                    long ttl = call.getArgument(2);
                    entries.put(call.getArgument(0), new CachedList(call.getArgument(1), seconds.get() + ttl));
                    return null;
                })
                .when(stringSolidCache)
                .put(anyString(), anyString(), anyLong());
        doAnswer(call -> {
                    entries.remove(call.getArgument(0, String.class));
                    return null;
                })
                .when(stringSolidCache)
                .remove(anyString());

        when(hrGroupService.list(org.mockito.ArgumentMatchers.any(SearchParam.class)))
                .thenAnswer(call -> List.of(HrGroup.DTO
                        .builder()
                        .oid(CmScopedHelper.ctx().getCompOid() + "-" + seconds.get())
                        .groupType("DEPT")
                        .build()));
        assertEquals("A-0", inCompany("A", service::listDept).getFirst().getOid());
        seconds.set(299);
        assertEquals("B-299", inCompany("B", service::listDept).getFirst().getOid());
        assertEquals("A-0", inCompany("A", service::listDept).getFirst().getOid());
        seconds.set(300);
        assertEquals("A-300", inCompany("A", service::listDept).getFirst().getOid());

        // 이벤트 처리기가 삭제하는 키로 캐시를 비우고, 다른 회사는 여전히 적중하는지 확인한다.
        stringSolidCache.remove("HR_DEPT_LIST:A");
        seconds.set(301);
        assertEquals("A-301", inCompany("A", service::listDept).getFirst().getOid());
        assertEquals("B-299", inCompany("B", service::listDept).getFirst().getOid());
        verify(hrGroupService, times(4)).list(org.mockito.ArgumentMatchers.any(SearchParam.class));
    }

    /** 같은 회사에서 활성 부서명만 제공하고 사용 중지 직후 기존 캐시 없이 재검사한다. */
    @Test
    void departmentsForAccess() {
        HrGroup.DTO dept = HrGroup.DTO
                .builder()
                .oid("dev")
                .groupName("개발")
                .groupType("DEPT")
                .itemStatus("ENABLED")
                .build();
        when(hrGroupService.list(org.mockito.ArgumentMatchers.any(SearchParam.class)))
                .thenReturn(List.of(
                        dept,
                        dept.toBuilder().oid("vg").groupType("VG").build(),
                        dept.toBuilder().oid("other").compOid("other").build()))
                .thenReturn(List.of(dept.toBuilder().itemStatus("DISABLED").build()));
        assertTrue(service.activeDepartments(null).isEmpty());
        CmRequestContext context = new CmRequestContext("request", "session", "company", "schema");
        ScopedValue.where(CmScopedHelper.CTX, context).run(() -> {
            assertEquals(List.of(dept), service.activeDepartments(null));
            assertTrue(service.activeDepartments("dev").isEmpty());
        });
        verify(stringSolidCache, never()).get(anyString());
    }

    private record CachedList(String value, long expiresAt) {}

    private List<HrGroup.DTO> inCompany(String company, Supplier<List<HrGroup.DTO>> load) {
        CmRequestContext request = new CmRequestContext("request", "session", company);
        return ScopedValue.where(CmScopedHelper.CTX, request).call(load::get);
    }

    private SearchColumn column(SearchParam searchParam, String columnName) {
        return searchParam.getColumnList().stream()
                .filter(column -> columnName.equals(column.getColumn()))
                .findFirst()
                .orElseThrow();
    }
}
