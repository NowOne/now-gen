package com.nowone.share.persistence.jpa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.nowone.share.persistence.jpa.entity.ShareSolidCacheEntity;
import com.nowone.share.persistence.jpa.repository.ShareSolidCacheJPARepository;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.slf4j.LoggerFactory;

class ShareSolidCacheJpaLoggingTest {

    /** 미조회는 서비스에서만 기록하고 다른 키의 행을 받은 경우에만 키와 해시 없는 오류를 남긴다. */
    @Test
    void onlyMismatchedKeyLogsAnError() {
        ShareSolidCacheJPARepository repository = mock(ShareSolidCacheJPARepository.class);
        ShareSolidCacheJPAdapterRepository adapter = new ShareSolidCacheJPAdapterRepository(
                repository,
                mock(EntityManager.class),
                new ModelMapper(),
                () -> "test-id",
                ShareCacheJpaTestSupport.H2_UPSERT_TEMPLATE);
        ShareSolidCacheEntity other = new ShareSolidCacheEntity();
        other.setCacheKey("other-key".getBytes(StandardCharsets.UTF_8));
        when(repository.findActive(anyLong(), any(byte[].class), anyLong()))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(other));

        Logger logger = (Logger) LoggerFactory.getLogger(ShareSolidCacheJPAdapterRepository.class);
        Level originalLevel = logger.getLevel();
        boolean originalAdditive = logger.isAdditive();
        ListAppender<ILoggingEvent> events = new ListAppender<>();
        events.start();
        logger.setAdditive(false);
        logger.setLevel(Level.DEBUG);
        logger.addAppender(events);
        try {
            assertNull(adapter.getValueByKey("missing-key"));
            assertTrue(events.list.isEmpty());
            assertNull(adapter.getValueByKey("requested-key"));
            assertEquals(1, events.list.size());
            ILoggingEvent event = events.list.getFirst();
            assertEquals(Level.ERROR, event.getLevel());
            assertEquals("L2 cache key mismatch", event.getFormattedMessage());
            assertNull(event.getArgumentArray());
            assertNull(event.getThrowableProxy());
        } finally {
            logger.detachAppender(events);
            logger.setLevel(originalLevel);
            logger.setAdditive(originalAdditive);
            events.stop();
        }
    }
}
