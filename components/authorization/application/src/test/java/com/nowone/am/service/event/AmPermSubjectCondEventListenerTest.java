package com.nowone.am.service.event;

import static org.mockito.Mockito.verify;

import com.nowone.am.cmm.dto.AmPermSubjectCond;
import com.nowone.am.service.AmCacheInvalidationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AmPermSubjectCondEventListenerTest {

    @Mock
    private AmCacheInvalidationService amCacheInvalidationService;

    private AmPermSubjectCondEventListener listener;

    @BeforeEach
    void setUp() {
        listener = new AmPermSubjectCondEventListener(amCacheInvalidationService);
    }

    @Test
    void onAdded_shouldInvalidatePermAndMenuListCaches() {
        AmPermSubjectCond.DTO dto = AmPermSubjectCond.DTO
                .builder()
                .oid("cond-1")
                .permSubjectOid("ps-1")
                .build();
        listener.on(new AmPermSubjectCond.Event(AmPermSubjectCond.Event.ADD, dto, null));

        verify(amCacheInvalidationService).invalidatePermListCache();
        verify(amCacheInvalidationService).invalidateMenuListCache();
    }

    @Test
    void onRemoved_shouldInvalidatePermAndMenuListCaches() {
        AmPermSubjectCond.DTO dto = AmPermSubjectCond.DTO
                .builder()
                .oid("cond-1")
                .permSubjectOid("ps-1")
                .build();
        listener.on(new AmPermSubjectCond.Event(AmPermSubjectCond.Event.REMOVE, dto, null));

        verify(amCacheInvalidationService).invalidatePermListCache();
        verify(amCacheInvalidationService).invalidateMenuListCache();
    }
}
