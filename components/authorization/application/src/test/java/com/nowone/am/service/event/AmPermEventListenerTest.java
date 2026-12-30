package com.nowone.am.service.event;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import com.nowone.am.cmm.dto.AmPerm;
import com.nowone.am.service.AmCacheInvalidationService;
import com.nowone.cm.event.EventHistoryService;
import org.junit.jupiter.api.Test;

class AmPermEventListenerTest {

    private final AmCacheInvalidationService cache = mock(AmCacheInvalidationService.class);

    /** 이력 저장 뒤 권한, 메뉴 순으로 캐시를 무효화한다. */
    @Test
    void recordsBeforeInvalidating() {
        var history = mock(EventHistoryService.class);
        var listener = new AmPermEventListener(history, cache);
        var calls = inOrder(history, cache);
        listener.on(new AmPerm.Event("UNKNOWN"));
        verifyNoInteractions(history, cache);
        for (String action : new String[] {"ADD", "EDIT", "REMOVE"}) {
            var event = new AmPerm.Event(action);
            listener.on(event);
            calls.verify(history).add(event);
            calls.verify(cache).invalidatePermListCache();
            calls.verify(cache).invalidateMenuListCache();
        }
        calls.verifyNoMoreInteractions();
    }

    /** 이력을 기록하지 못한 경우 예외를 그대로 전달하고 캐시를 건드리지 않는다. */
    @Test
    void stopsOnHistoryFailure() {
        var failure = new IllegalStateException();
        var listener = new AmPermEventListener(
                event -> {
                    throw failure;
                },
                cache);
        assertThatThrownBy(() -> listener.on(new AmPerm.Event("EDIT"))).isSameAs(failure);
        verifyNoInteractions(cache);
    }
}
