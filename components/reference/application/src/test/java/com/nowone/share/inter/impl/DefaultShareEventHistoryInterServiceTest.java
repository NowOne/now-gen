package com.nowone.share.inter.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.service.ShareHistoryService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class DefaultShareEventHistoryInterServiceTest {

    /** 한글과 null 필드를 포함한 고정 입력으로 기존 UTF-8 체크섬을 유지하고 명시된 체크섬은 보존하는지 확인한다. */
    @Test
    void addEventKeepsTheExistingChecksumFormat() {
        ShareHistoryService service = mock(ShareHistoryService.class);
        DefaultShareEventHistoryInterService events = new DefaultShareEventHistoryInterService(service);
        ShareHistory.DTO history = ShareHistory.DTO
                .builder()
                .actionType("EDIT")
                .targetType("ShareConfig")
                .histBefore("한글")
                .build();

        events.addEvent(history);

        ArgumentCaptor<ShareHistory.DTO> saved = ArgumentCaptor.forClass(ShareHistory.DTO.class);
        verify(service).add(saved.capture());
        assertEquals(
                "1765df9a2fee33ce7ee5e62aaefa197533e3f921d20618fd7c27947cd39a1742",
                saved.getValue().getHistChecksum());

        ShareHistory.DTO supplied = history.toBuilder().histChecksum("provided").build();
        events.addEvent(supplied);
        verify(service).add(same(supplied));
    }
}
