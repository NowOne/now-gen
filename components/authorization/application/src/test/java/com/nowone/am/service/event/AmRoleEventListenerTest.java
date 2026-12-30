package com.nowone.am.service.event;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;

import com.nowone.am.cmm.dto.AmRole;
import com.nowone.am.service.AmCacheInvalidationService;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.event.EventHistoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AmRoleEventListenerTest {

    @Mock
    private EventHistoryService eventHistoryService;

    @Mock
    private AmCacheInvalidationService amCacheInvalidationService;

    private AmRoleEventListener listener;

    @BeforeEach
    void setUp() {
        listener = new AmRoleEventListener(eventHistoryService, amCacheInvalidationService);

        doNothing().when(eventHistoryService).add(org.mockito.ArgumentMatchers.any());
    }

    private void withCtx(Runnable action) {
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("test-request", "test-session", "test-compoid"))
                .run(action);
    }

    @Test
    void onAdded_shouldInvalidateAllAuthorityCaches() {
        AmRole.DTO dto = AmRole.DTO.builder().oid("role-1").build();
        withCtx(() -> listener.on(new AmRole.Event(AmRole.Event.ADD, dto, null)));

        verify(amCacheInvalidationService).invalidateAllAuthorityCaches();
    }

    @Test
    void onEdited_shouldInvalidateAllAuthorityCaches() {
        AmRole.DTO dto = AmRole.DTO.builder().oid("role-1").build();
        withCtx(() -> listener.on(new AmRole.Event(AmRole.Event.EDIT, dto, null)));

        verify(amCacheInvalidationService).invalidateAllAuthorityCaches();
    }

    @Test
    void onRemoved_shouldInvalidateAllAuthorityCaches() {
        AmRole.DTO dto = AmRole.DTO.builder().oid("role-1").build();
        withCtx(() -> listener.on(new AmRole.Event(AmRole.Event.REMOVE, dto, null)));

        verify(amCacheInvalidationService).invalidateAllAuthorityCaches();
    }
}
