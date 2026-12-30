package com.nowone.hr.service.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.nowone.cm.cache.CmCache;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.cmm.dto.HrUserMeta;
import com.nowone.share.inter.ShareEventHistoryInterService;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class HrUserMetaEventListenerTest {

    @Mock
    private CmCache<HrUser.DTO> hrUserCache;

    @Mock
    private ShareEventHistoryInterService eventHistoryService;

    private TestHrUserMetaEventListener listener;

    @BeforeEach
    void setUp() {
        listener = new TestHrUserMetaEventListener(eventHistoryService, hrUserCache);
    }

    private static class TestHrUserMetaEventListener extends HrUserMetaEventListener {

        private final List<HrUserMeta.Event> historyEvents = new ArrayList<>();

        TestHrUserMetaEventListener(
                ShareEventHistoryInterService eventHistoryService, CmCache<HrUser.DTO> hrUserCache) {
            super(eventHistoryService, hrUserCache);
        }

        @Override
        protected void addEventHistory(HrUserMeta.Event event) {
            historyEvents.add(event);
        }
    }

    @Test
    void onAdded_shouldRemoveUserCacheForMetaUserOid() {
        HrUserMeta.DTO meta =
                HrUserMeta.DTO.builder().oid("meta-1").userOid("user-oid-1").build();

        listener.onAdded(new HrUserMeta.Event(HrUserMeta.Event.ADD, meta, null));

        verify(hrUserCache).remove("user-oid-1");
        assertEquals(1, listener.historyEvents.size());
    }

    @Test
    void onEdited_shouldRemoveBeforeAndAfterUserCaches() {
        HrUserMeta.DTO beforeMeta = HrUserMeta.DTO
                .builder()
                .oid("meta-1")
                .userOid("before-user-oid")
                .build();
        HrUserMeta.DTO afterMeta =
                HrUserMeta.DTO.builder().oid("meta-1").userOid("after-user-oid").build();

        listener.onEdited(new HrUserMeta.Event(HrUserMeta.Event.EDIT, afterMeta, beforeMeta));

        verify(hrUserCache).remove("before-user-oid");
        verify(hrUserCache).remove("after-user-oid");
        assertEquals(1, listener.historyEvents.size());
    }

    @Test
    void removeCache_shouldIgnoreNullUserOid() {
        HrUserMeta.DTO meta = HrUserMeta.DTO.builder().oid("meta-1").build();

        listener.removeCache(meta);

        verify(hrUserCache, never()).remove(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void onRemoved_shouldRemoveUserCacheForRemovedMeta() {
        HrUserMeta.DTO meta =
                HrUserMeta.DTO.builder().oid("meta-1").userOid("user-oid-1").build();

        listener.onRemoved(new HrUserMeta.Event(HrUserMeta.Event.REMOVE, meta, null));

        verify(hrUserCache).remove("user-oid-1");
        assertEquals(1, listener.historyEvents.size());
    }

    /** 사용자 메타 등록 시 대상 OID를 보존하고 사전 조회 없이 버전이 비어 있는 이력을 전달한다. */
    @Test
    void recordsHistoryWithoutLookingUpVersion() {
        HrUserMetaEventListener actual = new HrUserMetaEventListener(eventHistoryService, hrUserCache);
        HrUserMeta.DTO dto = HrUserMeta.DTO.builder().oid("target").build();

        actual.addEventHistory(new HrUserMeta.Event(HrUserMeta.Event.ADD, dto));

        verify(eventHistoryService)
                .addEvent(argThat(
                        history -> "target".equals(history.getTargetOid()) && history.getTargetVersion() == null));
        verifyNoMoreInteractions(eventHistoryService);
    }
}
