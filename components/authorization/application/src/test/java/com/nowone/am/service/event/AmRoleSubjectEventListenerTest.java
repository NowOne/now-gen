package com.nowone.am.service.event;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.am.cmm.constant.AmConst;
import com.nowone.am.cmm.dto.AmRoleSubject;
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
class AmRoleSubjectEventListenerTest {

    @Mock
    private EventHistoryService eventHistoryService;

    @Mock
    private AmCacheInvalidationService amCacheInvalidationService;

    @Mock
    private AmRoleSubjectService amRoleSubjectService;

    private AmRoleSubjectEventListener listener;

    @BeforeEach
    void setUp() {
        listener =
                new AmRoleSubjectEventListener(eventHistoryService, amCacheInvalidationService, amRoleSubjectService);
        doNothing().when(eventHistoryService).add(org.mockito.ArgumentMatchers.any());
    }

    private void withCtx(Runnable action) {
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("test-request", "test-session", "test-compoid"))
                .run(action);
    }

    @Test
    void onAdded_userType_shouldInvalidateCacheForSpecificUser() {
        AmRoleSubject.DTO dto = AmRoleSubject.DTO
                .builder()
                .oid("rs-1")
                .roleOid("role-1")
                .subjectType(AmConst.SubjectType.USER)
                .subjectOid("user-1")
                .build();

        List<String> expectedUsers = Arrays.asList("user-1");

        withCtx(() -> listener.on(new AmRoleSubject.Event(AmRoleSubject.Event.ADD, dto, null)));

        verify(amCacheInvalidationService).invalidateAllAuthorityCachesByUserOids(expectedUsers);
    }

    @Test
    void onAdded_groupType_shouldInvalidateCacheForGroupMembers() {
        AmRoleSubject.DTO dto = AmRoleSubject.DTO
                .builder()
                .oid("rs-1")
                .roleOid("role-1")
                .subjectType(AmConst.SubjectType.GROUP)
                .subjectOid("group-1")
                .build();

        List<String> groupUsers = Arrays.asList("user-1", "user-2");
        when(amRoleSubjectService.listUserOidsByGroupOid("group-1")).thenReturn(groupUsers);

        withCtx(() -> listener.on(new AmRoleSubject.Event(AmRoleSubject.Event.ADD, dto, null)));

        verify(amCacheInvalidationService).invalidateAllAuthorityCachesByUserOids(groupUsers);
    }

    @Test
    void onAdded_groupType_whenRepositoryThrows_shouldFallbackToFullInvalidation() {
        AmRoleSubject.DTO dto = AmRoleSubject.DTO
                .builder()
                .oid("rs-1")
                .roleOid("role-1")
                .subjectType(AmConst.SubjectType.GROUP)
                .subjectOid("group-1")
                .build();

        when(amRoleSubjectService.listUserOidsByGroupOid("group-1")).thenThrow(new RuntimeException("DB error"));

        withCtx(() -> listener.on(new AmRoleSubject.Event(AmRoleSubject.Event.ADD, dto, null)));

        verify(amCacheInvalidationService).invalidateRoleListCache();
        verify(amCacheInvalidationService).invalidatePermListCache();
        verify(amCacheInvalidationService).invalidateMenuListCache();
    }

    @Test
    void onEdited_userType_shouldInvalidateCacheForSpecificUser() {
        AmRoleSubject.DTO dto = AmRoleSubject.DTO
                .builder()
                .oid("rs-1")
                .roleOid("role-1")
                .subjectType(AmConst.SubjectType.USER)
                .subjectOid("user-1")
                .build();

        List<String> expectedUsers = Arrays.asList("user-1");

        withCtx(() -> listener.on(new AmRoleSubject.Event(AmRoleSubject.Event.EDIT, dto, null)));

        verify(amCacheInvalidationService).invalidateAllAuthorityCachesByUserOids(expectedUsers);
    }

    @Test
    void onRemoved_userType_shouldInvalidateCacheForSpecificUser() {
        AmRoleSubject.DTO dto = AmRoleSubject.DTO
                .builder()
                .oid("rs-1")
                .roleOid("role-1")
                .subjectType(AmConst.SubjectType.USER)
                .subjectOid("user-1")
                .build();

        List<String> expectedUsers = Arrays.asList("user-1");

        withCtx(() -> listener.on(new AmRoleSubject.Event(AmRoleSubject.Event.REMOVE, dto, null)));

        verify(amCacheInvalidationService).invalidateAllAuthorityCachesByUserOids(expectedUsers);
    }

    @Test
    void onAdded_nullDto_shouldFallbackToFullInvalidation() {
        withCtx(() -> listener.on(new AmRoleSubject.Event(AmRoleSubject.Event.ADD, null, null)));

        verify(amCacheInvalidationService).invalidateRoleListCache();
        verify(amCacheInvalidationService).invalidatePermListCache();
        verify(amCacheInvalidationService).invalidateMenuListCache();
    }
}
