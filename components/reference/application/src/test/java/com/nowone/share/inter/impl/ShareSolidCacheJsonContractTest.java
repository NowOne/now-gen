package com.nowone.share.inter.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.share.service.ShareSolidCacheService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

/** 저장 서비스만 대체하고 공유 캐시의 실제 JSON 변환과 실패 후 동작을 확인한다. */
class ShareSolidCacheJsonContractTest {

    private static final String KEY = "sensor:temperature";
    private final ShareSolidCacheService service = mock(ShareSolidCacheService.class);
    private final DefaultShareSolidCacheInterService cache = new DefaultShareSolidCacheInterService(service);

    private record Reading(String label, double value) {}

    /**
     * JSON 숫자로 표현할 수 없는 측정값은 원인을 보존한 JSON_SYNTAX_ERROR로 전달하고 저장소를 건드리지 않는다.
     * 같은 키로 정상 값을 다시 저장하면 TTL과 그룹이 유지되고 실제 저장 문자열에서 객체가 복원된다.
     */
    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void serializationFailureLeavesStorageUntouchedAndAllowsRetry(double invalidValue) {
        CmException failure = assertThrows(
                CmException.class, () -> cache.put(KEY, new Reading("온도", invalidValue), 1500L, "sensors"));

        assertEquals(CmErrorCode.JSON_SYNTAX_ERROR.getErrorId(), failure.getErrorId());
        assertInstanceOf(IllegalArgumentException.class, failure.getCause());
        verifyNoInteractions(service);

        Reading valid = new Reading("온도", 21.5);
        cache.put(KEY, valid, 1500L, "sensors");
        ArgumentCaptor<String> stored = ArgumentCaptor.forClass(String.class);
        verify(service).saveValue(eq(KEY), stored.capture(), eq(1500L), eq("sensors"));
        when(service.getValueByKey(KEY)).thenReturn(stored.getValue());

        assertEquals(valid, cache.get(KEY, Reading.class).orElseThrow());
        verify(service).getValueByKey(KEY);
        verifyNoMoreInteractions(service);
    }

    /**
     * 잘린 JSON, 구조 불일치, 숫자 변환 오류, 뒤에 다른 객체가 붙은 값은 빈 결과로 처리한다.
     * 실패한 값을 삭제하거나 덮어쓰지 않고 다음 조회에서 교체된 정상 값을 읽는다.
     */
    @ParameterizedTest
    @ValueSource(strings = {"{\"value\":", "[]", "{\"value\":\"invalid\"}", "{\"value\":1} {}"})
    void deserializationFailureDoesNotModifyStorageOrBlockNextRead(String invalidJson) {
        when(service.getValueByKey(KEY)).thenReturn(invalidJson, "{\"label\":\"온도\",\"value\":-2.5}");

        assertTrue(cache.get(KEY, Reading.class).isEmpty());
        verify(service).getValueByKey(KEY);
        verifyNoMoreInteractions(service);

        assertEquals(new Reading("온도", -2.5), cache.get(KEY, Reading.class).orElseThrow());
        verify(service, times(2)).getValueByKey(KEY);
        verifyNoMoreInteractions(service);
    }

    /** 빈 값과 JSON null은 객체 조회에서 비어 있지만 문자열로 요청하면 공백까지 그대로 보존한다. */
    @ParameterizedTest
    @EmptySource
    @ValueSource(strings = {"  \t", "null"})
    void emptyJsonResultPreservesRawString(String raw) {
        when(service.getValueByKey(KEY)).thenReturn(raw);

        assertTrue(cache.get(KEY, Reading.class).isEmpty());
        assertEquals(raw, cache.get(KEY, String.class).orElseThrow());
        verify(service, times(2)).getValueByKey(KEY);
        verifyNoMoreInteractions(service);
    }
}
