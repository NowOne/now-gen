package com.nowone.am.service.event;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.nowone.am.cmm.dto.AmResource;
import com.nowone.am.service.AmCacheInvalidationService;
import com.nowone.am.service.AmPermHashService;
import com.nowone.am.service.AmResourceService;
import com.nowone.cm.event.EventHistoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AmResourceEventListenerTest {

    @Mock
    private AmResourceService amResourceService;

    @Mock
    private AmCacheInvalidationService amCacheInvalidationService;

    @Mock
    private EventHistoryService eventHistoryService;

    @Mock
    private AmPermHashService amPermHashService;

    private AmResourceEventListener listener;

    @BeforeEach
    void setUp() {
        listener = new AmResourceEventListener(
                eventHistoryService, amResourceService, amCacheInvalidationService, amPermHashService);
    }

    @Test
    void structureChangesInvalidateOnlyMenus() {
        var dto = AmResource.DTO.builder().oid("resource").build();
        listener.on(new AmResource.Event(AmResource.Event.PATH_CHANGE, dto));
        listener.on(new AmResource.Event(AmResource.Event.USE_YN_CHANGE, dto));

        verify(amCacheInvalidationService, times(2)).invalidateMenuListCache();
        verifyNoInteractions(eventHistoryService, amResourceService, amPermHashService);
    }

    @Test
    void onAdded_publicMenu_shouldFallbackToClearAll() {
        AmResource.DTO dto =
                AmResource.DTO.builder().oid("res-1").permHashOid("").build();

        listener.on(new AmResource.Event(AmResource.Event.ADD, dto, null));

        verify(amCacheInvalidationService).invalidateMenuListCache();
        verifyNoInteractions(amPermHashService);
    }

    /**
     * 부모가 있는 리소스도 등록 후에는 경로를 다시 쓰지 않고 이력과 메뉴 캐시만 갱신한다.
     * 경로 갱신은 부모 변경 시 서비스에서 처리한다. 메서드 ID는 이전 품질 이력과 대조하기 위해 유지한다.
     */
    @Test
    void onAdded_shouldUpdateChildrenPath_whenParentExists() {
        AmResource.DTO dto = AmResource.DTO
                .builder()
                .oid("res-1")
                .parentOid("parent-1")
                .permHashOid("hash-1")
                .build();
        AmResource.Event event = new AmResource.Event(AmResource.Event.ADD, dto, null);

        listener.on(event);

        verify(eventHistoryService).add(event);
        verify(amCacheInvalidationService).invalidateMenuListCache();
        verifyNoInteractions(amResourceService, amPermHashService);
    }
}
