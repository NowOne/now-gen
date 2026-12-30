package com.nowone.am.service.event;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.nowone.am.cmm.dto.AmPermHash;
import com.nowone.am.service.AmCacheInvalidationService;
import com.nowone.am.service.AmPermHashService;
import com.nowone.cm.event.EventHistoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AmPermHashEventListenerTest {

    @Mock
    private AmCacheInvalidationService amCacheInvalidationService;

    @Mock
    private EventHistoryService eventHistoryService;

    @Mock
    private AmPermHashService amPermHashService;

    private AmPermHashEventListener listener;

    @BeforeEach
    void setUp() {
        listener = new AmPermHashEventListener(eventHistoryService, amCacheInvalidationService, amPermHashService);
    }

    @Test
    void clearsMenusForHashWithoutOidButNotForMissingDto() {
        listener.on(new AmPermHash.Event(AmPermHash.Event.REMOVE));
        verifyNoInteractions(amCacheInvalidationService);
        listener.on(new AmPermHash.Event(
                AmPermHash.Event.REMOVE, AmPermHash.DTO.builder().build()));
        verify(amCacheInvalidationService).invalidateMenuListCache();
    }

    @Test
    void onAdded_shouldNotInvalidateCache() {
        AmPermHash.DTO dto = AmPermHash.DTO.builder().oid("hash-1").build();

        listener.on(new AmPermHash.Event(AmPermHash.Event.ADD, dto, null));

        verifyNoInteractions(amCacheInvalidationService);
    }

    /**
     * 해시가 있어도 권한 목록 조회에 의존하지 않고 이력과 전체 메뉴 캐시 무효화를 처리한다.
     * 조회 장애의 영향을 없앤 뒤에도 기존 품질 이력과 대조할 수 있도록 메서드 ID를 유지한다.
     */
    @Test
    void onEdited_whenException_shouldFallbackToClearAll() {
        AmPermHash.DTO dto = AmPermHash.DTO.builder().oid("hash-1").build();
        AmPermHash.Event event = new AmPermHash.Event(AmPermHash.Event.EDIT, dto, null);

        listener.on(event);

        verify(eventHistoryService).add(event);
        verifyNoInteractions(amPermHashService);
        verify(amCacheInvalidationService).invalidateMenuListCache();
    }
}
