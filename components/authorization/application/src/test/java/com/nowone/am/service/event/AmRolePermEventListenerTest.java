package com.nowone.am.service.event;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.am.cmm.dto.AmRolePerm;
import com.nowone.am.service.AmCacheInvalidationService;
import com.nowone.am.service.AmRoleSubjectService;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.event.EventHistoryService;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AmRolePermEventListenerTest {

    @Mock
    private EventHistoryService eventHistoryService;

    @Mock
    private AmCacheInvalidationService amCacheInvalidationService;

    @Mock
    private AmRoleSubjectService amRoleSubjectService;

    private String COMP_OID = "comp-1";

    private AmRolePermEventListener listener;

    @BeforeEach
    void setUp() {
        listener = new AmRolePermEventListener(eventHistoryService, amCacheInvalidationService, amRoleSubjectService);
        doNothing().when(eventHistoryService).add(org.mockito.ArgumentMatchers.any());
    }

    private void withCtx(Runnable action) {
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("test-request", "test-session", "test-compoid"))
                .run(action);
    }

    @Test
    void onAdded_shouldInvalidatePermAndMenuCacheForAffectedUsers() {
        AmRolePerm.DTO dto = AmRolePerm.DTO
                .builder()
                .oid("rp-1")
                .roleOid("role-1")
                .permOid("perm-1")
                .build();

        List<String> affectedUsers = Arrays.asList("user-1", "user-2", "user-3");
        when(amRoleSubjectService.listUserOidsByRoleOid("role-1")).thenReturn(affectedUsers);

        withCtx(() -> listener.on(new AmRolePerm.Event(AmRolePerm.Event.ADD, dto, null)));

        verify(amCacheInvalidationService).invalidatePermListCacheByUserOids(affectedUsers);
        verify(amCacheInvalidationService).invalidateMenuListCacheByUserOids(affectedUsers);
    }

    @Test
    void onEdited_shouldInvalidatePermAndMenuCacheForAffectedUsers() {
        AmRolePerm.DTO dto = AmRolePerm.DTO
                .builder()
                .oid("rp-1")
                .roleOid("role-1")
                .permOid("perm-1")
                .build();

        List<String> affectedUsers = Arrays.asList("user-1", "user-2");
        when(amRoleSubjectService.listUserOidsByRoleOid("role-1")).thenReturn(affectedUsers);

        withCtx(() -> listener.on(new AmRolePerm.Event(AmRolePerm.Event.EDIT, dto, null)));

        verify(amCacheInvalidationService).invalidatePermListCacheByUserOids(affectedUsers);
        verify(amCacheInvalidationService).invalidateMenuListCacheByUserOids(affectedUsers);
    }

    @Test
    void onRemoved_shouldInvalidatePermAndMenuCacheForAffectedUsers() {
        AmRolePerm.DTO dto = AmRolePerm.DTO
                .builder()
                .oid("rp-1")
                .roleOid("role-1")
                .permOid("perm-1")
                .build();

        List<String> affectedUsers = Arrays.asList("user-1");
        when(amRoleSubjectService.listUserOidsByRoleOid("role-1")).thenReturn(affectedUsers);

        withCtx(() -> listener.on(new AmRolePerm.Event(AmRolePerm.Event.REMOVE, dto, null)));

        verify(amCacheInvalidationService).invalidatePermListCacheByUserOids(affectedUsers);
        verify(amCacheInvalidationService).invalidateMenuListCacheByUserOids(affectedUsers);
    }

    @Test
    void onAdded_whenRepositoryThrows_shouldFallbackToFullInvalidation() {
        AmRolePerm.DTO dto = AmRolePerm.DTO
                .builder()
                .oid("rp-1")
                .roleOid("role-1")
                .permOid("perm-1")
                .build();

        when(amRoleSubjectService.listUserOidsByRoleOid("role-1")).thenThrow(new RuntimeException("DB error"));

        withCtx(() -> listener.on(new AmRolePerm.Event(AmRolePerm.Event.ADD, dto, null)));

        verify(amCacheInvalidationService).invalidatePermListCache();
        verify(amCacheInvalidationService).invalidateMenuListCache();
    }

    @Test
    void onAdded_nullDto_shouldFallbackToFullInvalidation() {
        withCtx(() -> listener.on(new AmRolePerm.Event(AmRolePerm.Event.ADD, null, null)));

        verify(amCacheInvalidationService).invalidatePermListCache();
        verify(amCacheInvalidationService).invalidateMenuListCache();
    }

    @Test
    void onAdded_emptyUserList_shouldFallbackToFullInvalidation() {
        AmRolePerm.DTO dto = AmRolePerm.DTO
                .builder()
                .oid("rp-1")
                .roleOid("role-1")
                .permOid("perm-1")
                .build();

        when(amRoleSubjectService.listUserOidsByRoleOid("role-1")).thenReturn(Arrays.asList());

        withCtx(() -> listener.on(new AmRolePerm.Event(AmRolePerm.Event.ADD, dto, null)));

        verify(amCacheInvalidationService).invalidatePermListCache();
        verify(amCacheInvalidationService).invalidateMenuListCache();
    }
}
