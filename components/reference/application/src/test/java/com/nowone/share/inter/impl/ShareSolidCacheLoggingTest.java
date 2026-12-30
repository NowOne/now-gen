package com.nowone.share.inter.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.share.service.ShareSolidCacheService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.slf4j.LoggerFactory;

class ShareSolidCacheLoggingTest {

    private static final String KEY = "synthetic-cache-key";
    private final ShareSolidCacheService service = mock(ShareSolidCacheService.class);
    private final DefaultShareSolidCacheInterService cache = new DefaultShareSolidCacheInterService(service);
    private final Logger logger = (Logger) LoggerFactory.getLogger(DefaultShareSolidCacheInterService.class);
    private final ListAppender<ILoggingEvent> events = new ListAppender<>();
    private final Level originalLevel = logger.getLevel();
    private final boolean originalAdditive = logger.isAdditive();

    /** 정상 미스까지 확인할 수 있도록 이 서비스의 DEBUG 이상 이벤트만 수집한다. */
    @BeforeEach
    void captureLogs() {
        events.start();
        logger.setAdditive(false);
        logger.setLevel(Level.DEBUG);
        logger.addAppender(events);
    }

    /** 다른 테스트에 영향을 주지 않도록 수집기를 제거하고 기존 로그 설정을 복원한다. */
    @AfterEach
    void restoreLogs() {
        logger.detachAppender(events);
        logger.setLevel(originalLevel);
        logger.setAdditive(originalAdditive);
        events.stop();
    }

    /** 저장소가 값을 반환하지 않으면 빈 결과와 키 없는 DEBUG 한 건만 남긴다. */
    @Test
    void missingValueIsDebugOnly() {
        assertTrue(cache.get(KEY, String.class).isEmpty());
        assertOnlyLog(Level.DEBUG, "L2 cache miss");
    }

    /** 조회 예외의 메시지에 키가 포함돼도 빈 결과를 반환하며 오류 유형만 기록한다. */
    @Test
    void readFailureHidesKey() {
        when(service.getValueByKey(KEY)).thenThrow(new IllegalStateException(KEY));
        assertTrue(cache.get(KEY, String.class).isEmpty());
        assertOnlyLog(Level.ERROR, "L2 cache read failed. exception=java.lang.IllegalStateException");
    }

    /** 값에 키를 포함한 잘못된 JSON이 있어도 역직렬화 오류에 원문을 남기지 않는다. */
    @Test
    void deserializationFailureHidesValue() {
        when(service.getValueByKey(KEY)).thenReturn("{invalid:" + KEY);
        assertTrue(cache.get(KEY, Integer.class).isEmpty());
        assertOnlyLog(Level.ERROR, "L2 cache deserialization failed. exception=" + CmException.class.getName());
    }

    /** 직렬화 실패 시 원인과 오류 코드는 호출자에게 전달하되 키와 원인 메시지는 기록하지 않는다. */
    @Test
    void serializationFailurePreservesCauseOnlyForCaller() {
        Object value = new Object();
        IllegalArgumentException cause = new IllegalArgumentException(KEY);
        try (MockedStatic<JsonUtil> json = mockStatic(JsonUtil.class)) {
            json.when(() -> JsonUtil.objectToString(value)).thenThrow(cause);
            CmException failure = assertThrows(CmException.class, () -> cache.put(KEY, value));
            assertEquals(CmErrorCode.JSON_SYNTAX_ERROR.getErrorId(), failure.getErrorId());
            assertSame(cause, failure.getCause());
        }
        verifyNoInteractions(service);
        assertOnlyLog(Level.ERROR, "L2 cache serialization failed. exception=java.lang.IllegalArgumentException");
    }

    /** 저장 예외가 키를 포함해도 전파하지 않고 작업과 예외 타입만 남긴다. */
    @Test
    void writeFailureHidesKey() {
        doThrow(new IllegalStateException(KEY)).when(service).saveValue(KEY, "value", 0L, null);
        cache.put(KEY, "value");
        assertOnlyLog(Level.ERROR, "L2 cache write failed. exception=java.lang.IllegalStateException");
    }

    /** 삭제 실패는 ERROR로 유지하며 예외 메시지에 포함된 키도 출력하지 않는다. */
    @Test
    void evictionFailureHidesKey() {
        doThrow(new IllegalStateException(KEY)).when(service).removeByKey(KEY);
        cache.evict(KEY);
        assertOnlyLog(Level.ERROR, "L2 cache eviction failed. exception=java.lang.IllegalStateException");
    }

    /** 로그 본문과 별도로 출력될 수 있는 예외 객체도 이벤트에 첨부하지 않는다. */
    private void assertOnlyLog(Level level, String expected) {
        assertEquals(1, events.list.size());
        ILoggingEvent event = events.list.getFirst();
        assertEquals(level, event.getLevel());
        assertEquals(expected, event.getFormattedMessage());
        assertNull(event.getThrowableProxy());
    }
}
