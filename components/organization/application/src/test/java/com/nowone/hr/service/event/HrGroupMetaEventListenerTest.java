package com.nowone.hr.service.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.cache.CmSolidCache;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.cmm.dto.HrGroupMeta;
import com.nowone.hr.service.HrGroupService;
import com.nowone.share.inter.ShareEventHistoryInterService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class HrGroupMetaEventListenerTest {

    @Mock
    private HrGroupService hrGroupService;

    @Mock
    private CmSolidCache<String> stringSolidCache;

    @Mock
    private ShareEventHistoryInterService eventHistoryService;

    private TestHrGroupMetaEventListener listener;

    @BeforeEach
    void setUp() {
        listener = new TestHrGroupMetaEventListener(hrGroupService, stringSolidCache, eventHistoryService);
    }

    private static class TestHrGroupMetaEventListener extends HrGroupMetaEventListener {

        private final List<HrGroupMeta.Event> historyEvents = new ArrayList<>();

        TestHrGroupMetaEventListener(
                HrGroupService hrGroupService,
                CmSolidCache<String> stringSolidCache,
                ShareEventHistoryInterService eventHistoryService) {
            super(hrGroupService, stringSolidCache, eventHistoryService);
        }

        @Override
        protected void addEventHistory(HrGroupMeta.Event event) {
            historyEvents.add(event);
        }
    }

    /** 요청 종료 후에도 이벤트에 기록한 회사의 부서 목록을 지우고 이력을 남긴다. */
    @Test
    void onAdded_shouldRemoveDeptCacheAndAddHistory() {
        HrGroupMeta.DTO meta =
                HrGroupMeta.DTO.builder().oid("meta-1").groupOid("dept-1").build();
        HrGroup.DTO group =
                HrGroup.DTO.builder().oid("dept-1").groupType("DEPT").build();
        when(hrGroupService.get("dept-1")).thenReturn(group);

        listener.onAdded(new HrGroupMeta.Event(HrGroupMeta.Event.ADD, meta, null, Map.of("compOid", "A")));

        verify(stringSolidCache).remove("HR_DEPT_LIST:A");
        assertEquals(1, listener.historyEvents.size());
    }

    /** 메타의 대상 그룹이 바뀌면 같은 회사의 이전 유형과 새 유형을 모두 지운다. */
    @Test
    void onEdited_shouldRemoveBeforeAndAfterCachesAndAddHistory() {
        HrGroupMeta.DTO beforeMeta =
                HrGroupMeta.DTO.builder().oid("meta-1").groupOid("dept-1").build();
        HrGroupMeta.DTO afterMeta =
                HrGroupMeta.DTO.builder().oid("meta-1").groupOid("vg-1").build();
        HrGroup.DTO dept = HrGroup.DTO.builder().oid("dept-1").groupType("DEPT").build();
        HrGroup.DTO vg = HrGroup.DTO.builder().oid("vg-1").groupType("VG").build();
        when(hrGroupService.get("dept-1")).thenReturn(dept);
        when(hrGroupService.get("vg-1")).thenReturn(vg);

        listener.onEdited(new HrGroupMeta.Event(HrGroupMeta.Event.EDIT, afterMeta, beforeMeta, Map.of("compOid", "A")));

        verify(stringSolidCache).remove("HR_DEPT_LIST:A");
        verify(stringSolidCache).remove("HR_VUGROUP_LIST:A");
        assertEquals(1, listener.historyEvents.size());
    }

    /** 가상그룹 메타 삭제는 해당 회사의 가상그룹 키에만 적용한다. */
    @Test
    void onRemoved_shouldRemoveVuGroupCacheAndAddHistory() {
        HrGroupMeta.DTO meta =
                HrGroupMeta.DTO.builder().oid("meta-1").groupOid("vg-1").build();
        HrGroup.DTO group = HrGroup.DTO.builder().oid("vg-1").groupType("VG").build();
        when(hrGroupService.get("vg-1")).thenReturn(group);

        listener.onRemoved(new HrGroupMeta.Event(HrGroupMeta.Event.REMOVE, meta, null, Map.of("compOid", "A")));

        verify(stringSolidCache).remove("HR_VUGROUP_LIST:A");
        assertEquals(1, listener.historyEvents.size());
    }

    /** 그룹이 지정되지 않은 메타는 그룹 조회와 캐시 삭제를 모두 생략한다. */
    @Test
    void removeCache_shouldIgnoreNullGroupOid() {
        HrGroupMeta.DTO meta = HrGroupMeta.DTO.builder().oid("meta-1").build();

        listener.removeCache("A", meta);

        verify(hrGroupService, never()).get(org.mockito.ArgumentMatchers.anyString());
        verify(stringSolidCache, never()).remove(org.mockito.ArgumentMatchers.anyString());
    }

    /** 목록 키가 정의되지 않은 유형의 그룹은 캐시를 지우지 않는다. */
    @Test
    void removeCache_shouldIgnoreUnknownGroupType() {
        HrGroupMeta.DTO meta =
                HrGroupMeta.DTO.builder().oid("meta-1").groupOid("group-1").build();
        HrGroup.DTO group =
                HrGroup.DTO.builder().oid("group-1").groupType("UNKNOWN").build();
        when(hrGroupService.get("group-1")).thenReturn(group);

        listener.removeCache("A", meta);

        verify(stringSolidCache, never()).remove(org.mockito.ArgumentMatchers.anyString());
    }

    /** 그룹 메타 등록 시 대상 OID를 보존하고 사전 조회 없이 버전이 비어 있는 이력을 전달한다. */
    @Test
    void recordsHistoryWithoutLookingUpVersion() {
        HrGroupMetaEventListener actual =
                new HrGroupMetaEventListener(hrGroupService, stringSolidCache, eventHistoryService);
        HrGroupMeta.DTO dto = HrGroupMeta.DTO.builder().oid("target").build();

        actual.addEventHistory(new HrGroupMeta.Event(HrGroupMeta.Event.ADD, dto));

        verify(eventHistoryService)
                .addEvent(argThat(
                        history -> "target".equals(history.getTargetOid()) && history.getTargetVersion() == null));
        verifyNoMoreInteractions(eventHistoryService);
    }
}
