package com.nowone.share.inter.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.nowone.share.service.ShareDbCacheService;
import org.junit.jupiter.api.Test;

class SharePersistCacheConsumeDelegationTest {

    @Test
    void delegatesEncodedExactKeyAndPreservesValueAndAbsence() {
        // 구분자·퍼센트가 든 그룹과 이름도 기존 키 규칙으로 한 번만 소비하고 get/remove를 별도 호출하지 않는다.
        ShareDbCacheService shareDbCacheService = mock(ShareDbCacheService.class);
        DefaultSharePersistCacheInterService service = new DefaultSharePersistCacheInterService(shareDbCacheService);
        when(shareDbCacheService.removeAndGetValueByKey("g%25%3Aid:state:name")).thenReturn("{\"state\":\"한글\"}", null);

        assertEquals("{\"state\":\"한글\"}", service.removeAndGet("g%:id", "state:name"));
        assertNull(service.removeAndGet("g%:id", "state:name"));

        verify(shareDbCacheService, org.mockito.Mockito.times(2)).removeAndGetValueByKey("g%25%3Aid:state:name");
        verifyNoMoreInteractions(shareDbCacheService);
    }
}
