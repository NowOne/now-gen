package com.nowone.hr.service.event;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.nowone.cm.cache.CmCache;
import com.nowone.cm.event.EventHistoryService;
import com.nowone.cm.event.EventPublisher;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.persistence.HrUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class HrUserEventListenerTest {

    @Mock
    private EventHistoryService eventHistoryService;

    @Mock
    private HrUserRepository repository;

    @Mock
    private CmCache<HrUser.DTO> hrUserCache;

    @Mock
    private CmCache<String> idToOidCache;

    private HrUserEventListener listener;

    @BeforeEach
    void setUp() {
        listener = new TestHrUserEventListener(eventHistoryService, repository, hrUserCache, idToOidCache);
    }

    @Test
    void removeCache_shouldRemoveUserCacheAndUserIdMapping() {
        HrUser.DTO user =
                HrUser.DTO.builder().oid("user-oid-1").userId("user-1").build();

        listener.removeCache(user);

        verify(hrUserCache).remove("user-oid-1");
        verify(idToOidCache).remove("USER:user-1");
    }

    @Test
    void removeCache_shouldIgnoreNullIdentifiers() {
        HrUser.DTO user = HrUser.DTO.builder().build();

        listener.removeCache(user);

        verify(hrUserCache, never()).remove(org.mockito.ArgumentMatchers.anyString());
        verify(idToOidCache, never()).remove(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void onEdited_shouldRemoveBeforeAndAfterCaches() {
        HrUser.DTO before =
                HrUser.DTO.builder().oid("before-oid").userId("before-user").build();
        HrUser.DTO after =
                HrUser.DTO.builder().oid("after-oid").userId("after-user").build();

        listener.onEdited(new HrUser.Event(HrUser.Event.EDIT, after, before));

        verify(hrUserCache).remove("before-oid");
        verify(idToOidCache).remove("USER:before-user");
        verify(hrUserCache).remove("after-oid");
        verify(idToOidCache).remove("USER:after-user");
    }

    @Test
    void onRemoved_shouldRemoveDeletedUserCache() {
        HrUser.DTO removed =
                HrUser.DTO.builder().oid("user-oid-1").userId("user-1").build();

        listener.onRemoved(new HrUser.Event(HrUser.Event.REMOVE, removed, null));

        verify(hrUserCache).remove("user-oid-1");
        verify(idToOidCache).remove("USER:user-1");
    }

    @Test
    void onRollback_shouldRestoreUserAndRemoveCache() {
        HrUser.DTO user =
                HrUser.DTO.builder().oid("user-oid-1").userId("user-1").build();

        listener.onRollback(new HrUser.Event(HrUser.Event.ROLLBACK, user, null));

        verify(repository).edit(user);
        verify(hrUserCache).remove("user-oid-1");
        verify(idToOidCache).remove("USER:user-1");
    }

    private static class TestHrUserEventListener extends HrUserEventListener {

        TestHrUserEventListener(
                EventHistoryService eventHistoryService,
                HrUserRepository repository,
                CmCache<HrUser.DTO> hrUserCache,
                CmCache<String> idToOidCache) {
            super(eventHistoryService, mock(EventPublisher.class), repository, hrUserCache, idToOidCache);
        }

        @Override
        protected void addEventHistory(HrUser.Event event) {
            // Cache invalidation tests do not need request-scoped event history.
        }
    }
}
