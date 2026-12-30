package com.nowone.share.service.event;

import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.nowone.cm.event.EventHistoryService;
import com.nowone.share.cmm.dto.ShareGroup;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ShareGroupEventListenerTest {

    private final EventHistoryService history = mock(EventHistoryService.class);
    private final ShareGroupEventListener listener = new ShareGroupEventListener(history);

    /** 그룹 변경 다섯 유형 모두 캐시 키를 위해 DTO를 읽지 않고 원본 이벤트를 이력 서비스에 한 번 전달한다. */
    @ParameterizedTest
    @ValueSource(
            strings = {
                ShareGroup.Event.ADD,
                ShareGroup.Event.EDIT,
                ShareGroup.Event.REMOVE,
                ShareGroup.Event.PATH_CHANGE,
                ShareGroup.Event.USE_YN_CHANGE
            })
    void recordsGroupChangeOnceWithoutReadingDto(String eventType) {
        ShareGroup.DTO dto = mock(ShareGroup.DTO.class);
        ShareGroup.Event event = new ShareGroup.Event(eventType, dto);

        listener.on(event);

        verify(history).add(same(event));
        verifyNoMoreInteractions(history);
        verifyNoInteractions(dto);
    }

    /** 삭제 이벤트에 DTO가 없어도 이력 서비스에 전달한다. */
    @Test
    void recordsRemovalWithoutDto() {
        ShareGroup.Event event = new ShareGroup.Event(ShareGroup.Event.REMOVE);

        listener.on(event);

        verify(history).add(same(event));
    }

    /** 이벤트나 유형이 없거나 지원하지 않는 유형이면 이력을 남기지 않는다. */
    @Test
    void ignoresMissingOrUnsupportedEvents() {
        listener.on(new ShareGroup.Event("UNKNOWN"));
        listener.on(new ShareGroup.Event(null));
        listener.on(null);

        verifyNoInteractions(history);
    }
}
