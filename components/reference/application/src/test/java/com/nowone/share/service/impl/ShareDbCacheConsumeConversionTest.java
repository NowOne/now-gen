package com.nowone.share.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.nowone.share.persistence.ShareDbCacheRepository;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class ShareDbCacheConsumeConversionTest {

    @Test
    void convertsUtf8AndPreservesNullAndEmptyValue() {
        // 일반 문자열과 JSON은 UTF-8 그대로 복원하며 빈 값은 부재(null)와 구분한다.
        ShareDbCacheRepository shareDbCacheRepository = mock(ShareDbCacheRepository.class);
        DefaultShareDbCacheService service = new DefaultShareDbCacheService(() -> "unused", shareDbCacheRepository);
        when(shareDbCacheRepository.removeAndGetValueByKey("key"))
                .thenReturn(
                        "한글+%:".getBytes(StandardCharsets.UTF_8),
                        "{\"state\":\"값\"}".getBytes(StandardCharsets.UTF_8),
                        new byte[0],
                        null);

        assertEquals("한글+%:", service.removeAndGetValueByKey("key"));
        assertEquals("{\"state\":\"값\"}", service.removeAndGetValueByKey("key"));
        assertEquals("", service.removeAndGetValueByKey("key"));
        assertNull(service.removeAndGetValueByKey("key"));

        verify(shareDbCacheRepository, org.mockito.Mockito.times(4)).removeAndGetValueByKey("key");
        verifyNoMoreInteractions(shareDbCacheRepository);
    }
}
