package com.nowone.share.inter.impl;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.nowone.share.service.ShareDbCacheService;
import com.nowone.share.service.ShareSolidCacheService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** 캐시 연계 계층에서 선택적인 TTL을 저장 서비스의 밀리초 값으로 변환하는 계약을 검증한다. */
class ShareCacheTtlDelegationTest {

    private final ShareSolidCacheService solid = mock(ShareSolidCacheService.class);
    private final ShareDbCacheService db = mock(ShareDbCacheService.class);
    private final DefaultShareSolidCacheInterService shared = new DefaultShareSolidCacheInterService(solid);
    private final DefaultSharePersistCacheInterService persisted = new DefaultSharePersistCacheInterService(db);

    /** TTL을 생략한 두 인자 호출이 예외를 숨기고 끝나지 않도록 기본값 0으로 한 번 저장하는지 확인한다. */
    @Test
    void defaultPutDelegatesOnceWithoutExpiry() {
        shared.put("key", "value");

        verify(solid).saveValue("key", "value", 0L, null);
        verifyNoMoreInteractions(solid);
    }

    /** 그룹을 생략한 호출에서 null은 만료 없음으로, 초 단위로 나누어떨어지지 않는 양수는 그대로 전달한다. */
    @ParameterizedTest
    @CsvSource({", 0", "1234, 1234"})
    void putWithoutGroupUsesMilliseconds(Long ttlMillis, long expectedMillis) {
        shared.put("key", "value", ttlMillis);

        verify(solid).saveValue("key", "value", expectedMillis, null);
        verifyNoMoreInteractions(solid);
    }

    /** 그룹을 지정한 공유 캐시에서 null과 비양수는 0으로 바꾸고 양수와 그룹은 그대로 보존한다. */
    @ParameterizedTest
    @CsvSource({", 0", "0, 0", "-1, 0", "1, 1", "1234, 1234"})
    void putPreservesGroupAndPositiveTtl(Long ttlMillis, long expectedMillis) {
        shared.put("key", "value", ttlMillis, "group");

        verify(solid).saveValue("key", "value", expectedMillis, "group");
        verifyNoMoreInteractions(solid);
    }

    /** 구분자가 있는 영속 캐시 그룹으로 TTL 경계값을 바꿔도 인코딩한 키와 원본 그룹 태그를 구별해 저장한다. */
    @ParameterizedTest
    @CsvSource({", 0", "0, 0", "-1, 0", "1, 1", "1234, 1234"})
    void setPreservesEncodedKeyAndRawGroup(Long ttlMillis, long expectedMillis) {
        persisted.set("g:1", "name", "value", ttlMillis);

        verify(db).saveValue("g%3A1:name", "value", expectedMillis, "g:1");
        verifyNoMoreInteractions(db);
    }

    /** 기본 TTL을 적용해도 빈 키나 null 값은 기존처럼 저장 서비스에 전달하지 않는다. */
    @Test
    void defaultPutStillIgnoresInvalidEntries() {
        shared.put(" ", "value");
        shared.put(null, "value");
        shared.put("key", null);

        verifyNoInteractions(solid);
    }
}
