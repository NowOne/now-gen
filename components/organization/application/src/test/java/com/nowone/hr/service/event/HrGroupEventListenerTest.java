package com.nowone.hr.service.event;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.nowone.cm.cache.CmSolidCache;
import com.nowone.cm.constant.CmConst;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.service.HrGroupService;
import com.nowone.share.inter.ShareEventHistoryInterService;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class HrGroupEventListenerTest {

    @Mock
    private HrGroupService hrGroupService;

    @Mock
    private CmSolidCache<String> stringSolidCache;

    @Mock
    private ShareEventHistoryInterService eventHistoryService;

    private TestHrGroupEventListener listener;

    @BeforeEach
    void setUp() {
        listener = new TestHrGroupEventListener(hrGroupService, stringSolidCache, eventHistoryService);
    }

    private static class TestHrGroupEventListener extends HrGroupEventListener {

        TestHrGroupEventListener(
                HrGroupService hrGroupService,
                CmSolidCache<String> stringSolidCache,
                com.nowone.share.inter.ShareEventHistoryInterService eventHistoryService) {
            super(hrGroupService, stringSolidCache, eventHistoryService);
        }

        @Override
        protected void addEventHistory(com.nowone.hr.cmm.dto.HrGroup.Event event) {
            // Cache invalidation tests do not need request-scoped event history.
        }
    }

    /** 부서 변경은 요청 회사의 부서 목록만 지운다. */
    @Test
    void removeCache_shouldRemoveDeptCacheForDeptGroupType() {
        HrGroup.DTO dept = HrGroup.DTO.builder().oid("dept-1").groupType("DEPT").build();

        listener.removeCache("A", dept);

        verify(stringSolidCache).remove("HR_DEPT_LIST:A");
    }

    /** 가상그룹 변경은 요청 회사의 가상그룹 목록만 지운다. */
    @Test
    void removeCache_shouldRemoveVuGroupCacheForVirtualGroupType() {
        HrGroup.DTO vuGroup = HrGroup.DTO.builder().oid("vg-1").groupType("VG").build();

        listener.removeCache("A", vuGroup);

        verify(stringSolidCache).remove("HR_VUGROUP_LIST:A");
    }

    /** 알 수 없는 유형은 어떤 목록도 지우지 않는다. */
    @Test
    void removeCache_shouldIgnoreUnknownGroupType() {
        HrGroup.DTO unknown =
                HrGroup.DTO.builder().oid("group-1").groupType("UNKNOWN").build();

        listener.removeCache("A", unknown);

        verify(stringSolidCache, never()).remove(org.mockito.ArgumentMatchers.anyString());
    }

    /** 자식 부서 등록 시 발행 회사의 부서 목록만 한 번 지운다. */
    @Test
    void onAdded_shouldInvalidateOnlyCompanyDeptCache() {
        HrGroup.DTO dept = HrGroup.DTO
                .builder()
                .oid("dept-1")
                .parentOid("parent-1")
                .groupType("DEPT")
                .build();

        listener.onAdded(new HrGroup.Event(HrGroup.Event.ADD, dept, null, Map.of("compOid", "A")));

        verify(stringSolidCache).remove("HR_DEPT_LIST:A");
        verifyNoMoreInteractions(stringSolidCache);
        verifyNoInteractions(hrGroupService);
    }

    /** 루트 가상그룹 등록 시 발행 회사의 가상그룹 목록만 한 번 지운다. */
    @Test
    void onAdded_shouldInvalidateOnlyCompanyRootVgCache() {
        HrGroup.DTO root = HrGroup.DTO.builder().oid("root-1").groupType("VG").build();

        listener.onAdded(new HrGroup.Event(HrGroup.Event.ADD, root, null, Map.of("compOid", "A")));

        verify(stringSolidCache).remove("HR_VUGROUP_LIST:A");
        verifyNoMoreInteractions(stringSolidCache);
        verifyNoInteractions(hrGroupService);
    }

    /** 유형이 바뀌면 발행 회사의 두 목록을 한 번씩 지우고 경로를 다시 갱신하지 않는다. */
    @Test
    void onEdited_shouldInvalidateBothTypesForPublishingCompany() {
        HrGroup.DTO before = HrGroup.DTO
                .builder()
                .oid("group-1")
                .parentOid("old-parent")
                .groupType("DEPT")
                .build();
        HrGroup.DTO after = HrGroup.DTO
                .builder()
                .oid("group-1")
                .parentOid("new-parent")
                .groupType("VG")
                .build();

        listener.onEdited(new HrGroup.Event(HrGroup.Event.EDIT, after, before, Map.of("compOid", "A")));

        verify(stringSolidCache).remove("HR_DEPT_LIST:A");
        verify(stringSolidCache).remove("HR_VUGROUP_LIST:A");
        verifyNoMoreInteractions(stringSolidCache);
        verifyNoInteractions(hrGroupService);
    }

    /** 같은 유형의 경로 변경은 한 번만 지우고 하위 경로를 동기 갱신하지 않는다. */
    @Test
    void onPathChanged_shouldRemoveBeforeAndAfterCachesWithoutUpdatingChildrenPathSynchronously() {
        HrGroup.DTO before = HrGroup.DTO
                .builder()
                .oid("group-1")
                .parentOid("old-parent")
                .groupType("DEPT")
                .build();
        HrGroup.DTO after = HrGroup.DTO
                .builder()
                .oid("group-1")
                .parentOid("new-parent")
                .groupType("DEPT")
                .build();

        listener.on(new HrGroup.Event(HrGroup.Event.PATH_CHANGE, after, before, Map.of("compOid", "A")));

        verify(stringSolidCache).remove("HR_DEPT_LIST:A");
        verify(hrGroupService, never())
                .updateChildrenPath(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.eq(0));
    }

    /** 부서 이동 후 회사별 캐시만 지우고 서비스가 끝낸 경로 갱신이나 보정을 다시 요청하지 않는다. */
    @Test
    void onPathChanged_shouldInvalidateDeptCacheWithoutRepeatingMove() {
        HrGroup.DTO before = HrGroup.DTO
                .builder()
                .oid("group-1")
                .parentOid("old-parent")
                .groupType("DEPT")
                .build();
        HrGroup.DTO after = HrGroup.DTO
                .builder()
                .oid("group-1")
                .parentOid("new-parent")
                .fullPath("/new-parent/group-1")
                .compOid("B")
                .groupType("DEPT")
                .build();

        listener.onPathChanged(new HrGroup.Event(HrGroup.Event.PATH_CHANGE, after, before, Map.of("compOid", "A")));

        verify(stringSolidCache).remove("HR_DEPT_LIST:A");
        verifyNoMoreInteractions(stringSolidCache);
        verifyNoInteractions(hrGroupService);
    }

    /** 가상그룹 이동은 부서 경로 재계산을 요청하지 않는다. */
    @Test
    void onPathChanged_shouldIgnoreVirtualGroupForDeptFullPathRecalculation() {
        HrGroup.DTO before = HrGroup.DTO
                .builder()
                .oid("vg-1")
                .parentOid("old-parent")
                .groupType("VG")
                .build();
        HrGroup.DTO after = HrGroup.DTO
                .builder()
                .oid("vg-1")
                .parentOid("new-parent")
                .groupType("VG")
                .fullPath("/new-parent/vg-1")
                .build();

        listener.onPathChanged(new HrGroup.Event(HrGroup.Event.PATH_CHANGE, after, before, Map.of("compOid", "A")));

        verify(stringSolidCache).remove("HR_VUGROUP_LIST:A");
        verifyNoMoreInteractions(stringSolidCache);
        verifyNoInteractions(hrGroupService);
    }

    /** 사용 중지된 가상그룹의 회사별 목록을 지운다. */
    @Test
    void onUseChanged_shouldRemoveOnlyChangedGroupCache() {
        HrGroup.DTO vuGroup = HrGroup.DTO
                .builder()
                .oid("vg-1")
                .groupType("VG")
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();

        listener.on(new HrGroup.Event(HrGroup.Event.USE_YN_CHANGE, vuGroup, null, Map.of("compOid", "A")));

        verify(stringSolidCache).remove("HR_VUGROUP_LIST:A");
        verify(hrGroupService, never())
                .updateChildrenPath(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.eq(0));
    }

    /** 삭제된 부서의 회사별 목록을 지운다. */
    @Test
    void onRemoved_shouldRemoveDeletedGroupCache() {
        HrGroup.DTO dept = HrGroup.DTO
                .builder()
                .oid("dept-1")
                .groupType("DEPT")
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();

        listener.onRemoved(new HrGroup.Event(HrGroup.Event.REMOVE, dept, null, Map.of("compOid", "A")));

        verify(stringSolidCache).remove("HR_DEPT_LIST:A");
        verify(hrGroupService, never())
                .updateChildrenPath(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.eq(0));
    }

    /** 그룹 등록 시 대상 OID를 보존하고 사전 조회 없이 버전이 비어 있는 이력을 전달한다. */
    @Test
    void recordsHistoryWithoutLookingUpVersion() {
        HrGroupEventListener actual = new HrGroupEventListener(hrGroupService, stringSolidCache, eventHistoryService);
        HrGroup.DTO dto = HrGroup.DTO.builder().oid("target").build();

        actual.addEventHistory(new HrGroup.Event(HrGroup.Event.ADD, dto));

        verify(eventHistoryService)
                .addEvent(argThat(
                        history -> "target".equals(history.getTargetOid()) && history.getTargetVersion() == null));
        verifyNoMoreInteractions(eventHistoryService);
    }
}
