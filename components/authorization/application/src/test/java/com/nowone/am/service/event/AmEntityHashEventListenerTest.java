package com.nowone.am.service.event;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.nowone.am.cmm.dto.AmEntityHash;
import com.nowone.share.inter.ShareEventHistoryInterService;
import org.junit.jupiter.api.Test;

class AmEntityHashEventListenerTest {

    private final ShareEventHistoryInterService eventHistoryService = mock(ShareEventHistoryInterService.class);

    /** 엔티티 해시 등록 시 대상 OID를 보존하고 사전 조회 없이 버전이 비어 있는 이력을 전달한다. */
    @Test
    void recordsHistoryWithoutLookingUpVersion() {
        AmEntityHashEventListener actual = new AmEntityHashEventListener(eventHistoryService);
        AmEntityHash.DTO dto = AmEntityHash.DTO.builder().oid("target").build();

        actual.addEventHistory(new AmEntityHash.Event(AmEntityHash.Event.ADD, dto));

        verify(eventHistoryService)
                .addEvent(argThat(
                        history -> "target".equals(history.getTargetOid()) && history.getTargetVersion() == null));
        verifyNoMoreInteractions(eventHistoryService);
    }
}
