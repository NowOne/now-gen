package com.nowone.share.inter.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.util.DateUtil;
import com.nowone.share.cmm.dto.ShareDbCache;
import com.nowone.share.service.ShareDbCacheService;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@link DefaultSharePersistCacheInterService}의 그룹 조회·키 생성·제거 계약 단위 테스트.
 *
 * <p>검증 축은 다음 네 가지다.</p>
 * <ol>
 *   <li>그룹 조회의 검색 컬럼명이 <strong>엔티티의 실제 속성명({@code cacheGroup})</strong>인가.</li>
 *   <li>그룹 조회가 <strong>해당 그룹의 유효한 항목만</strong> 담고 다른 그룹 항목이 섞이지 않는가.</li>
 *   <li>키 생성 규칙이 <strong>구분자를 포함한 그룹·이름 조합에서도 충돌하지 않는가.</strong></li>
 *   <li>저장·제거 경로가 그룹 태그와 키 규칙을 일관되게 쓰는가.</li>
 * </ol>
 */
@ExtendWith(MockitoExtension.class)
class DefaultSharePersistCacheInterServiceTest {

    @Mock
    private ShareDbCacheService shareDbCacheService;

    private DefaultSharePersistCacheInterService service;

    @BeforeEach
    void setUp() {
        service = new DefaultSharePersistCacheInterService(shareDbCacheService);
    }

    /**
     * 그룹 조회는 검색 컬럼명으로 엔티티 속성명 {@code cacheGroup} 을 사용한다.
     *
     * <p>값은 DB 그룹 태그와 같은 <strong>원본 그룹 식별자</strong>다.</p>
     */
    @Test
    void groupQueryUsesCacheGroupColumn() {
        when(shareDbCacheService.list(any(SearchParam.class))).thenReturn(List.of());

        service.getByGroup("abc");

        ArgumentCaptor<SearchParam> captor = ArgumentCaptor.forClass(SearchParam.class);
        verify(shareDbCacheService).list(captor.capture());
        SearchParam searchParam = captor.getValue();

        assertEquals(1, searchParam.getColumnList().size());
        assertEquals("cacheGroup", searchParam.getColumnList().get(0).getColumn());
        assertEquals("abc", searchParam.getColumnList().get(0).getKeyword());
    }

    /**
     * 그룹 조회는 접두사에 구분자를 포함해 판정하므로 다른 그룹 항목이 섞이지 않는다.
     *
     * <p>그룹 {@code abc} 조회에 그룹 {@code abcd} 의 키 {@code "abcd:y"} 가 섞이면 안 되고,
     * 섞였다면 이름도 깨진다.</p>
     */
    @Test
    void groupQueryExcludesOtherGroupEntries() {
        when(shareDbCacheService.list(any(SearchParam.class)))
                .thenReturn(List.of(dto("abc:x", "v1"), dto("abcd:y", "v2")));

        Map<String, String> result = service.getByGroup("abc");

        assertEquals(1, result.size());
        assertEquals("v1", result.get("x"));
    }

    /**
     * 같은 그룹에 만료 시각이 조회 시각과 같거나 1ms 앞뒤인 항목과 무기한 항목을 섞는다.
     * 단건 조회와 같이 만료까지 1ms가 남은 항목과 무기한 항목만 반환해야 한다.
     */
    @Test
    void groupQueryReturnsOnlyActiveEntriesAtOneInstant() {
        long now = 1_800_000_000_000L;
        when(shareDbCacheService.list(any(SearchParam.class)))
                .thenReturn(List.of(
                        dto("abc:past", "v1").toBuilder().expiresAt(now - 1).build(),
                        dto("abc:due", "v2").toBuilder().expiresAt(now).build(),
                        dto("abc:future", "v3").toBuilder().expiresAt(now + 1).build(),
                        dto("abc:permanent", "v4")));

        try (MockedStatic<DateUtil> clock = mockStatic(DateUtil.class)) {
            clock.when(DateUtil::currentTime).thenReturn(now);

            assertEquals(Map.of("future", "v3", "permanent", "v4"), service.getByGroup("abc"));
            clock.verify(DateUtil::currentTime);
        }
    }

    /**
     * 이름에 구분자가 들어 있어도 이름 전체가 그대로 반환된다.
     *
     * <p>키 {@code "abc:b:c"} 에서 이름은 첫 번째 구분자 이후 전체인 {@code "b:c"} 다.</p>
     */
    @Test
    void groupQueryKeepsSeparatorInName() {
        when(shareDbCacheService.list(any(SearchParam.class))).thenReturn(List.of(dto("abc:b:c", "v1")));

        Map<String, String> result = service.getByGroup("abc");

        assertEquals(1, result.size());
        assertEquals("v1", result.get("b:c"));
    }

    /**
     * 그룹 식별자의 구분자는 인코딩되어 다른 그룹과 키가 충돌하지 않는다.
     */
    @Test
    void keyGenerationEncodesGroupIdSeparator() {
        assertEquals("a%3Ab:c", service.getKey("a:b", "c"));
        assertEquals("a:b:c", service.getKey("a", "b:c"));
        assertNotEquals(service.getKey("a:b", "c"), service.getKey("a", "b:c"));
    }

    /**
     * 퍼센트를 먼저 인코딩하므로 {@code "%3A"} 를 입력한 그룹과 구분자를 포함한 그룹이 충돌하지 않는다.
     */
    @Test
    void keyGenerationEscapesPercentBeforeSeparator() {
        assertEquals("a%253Ab:c", service.getKey("a%3Ab", "c"));
        assertNotEquals(service.getKey("a%3Ab", "c"), service.getKey("a:b", "c"));
    }

    /**
     * 그룹 단위 제거는 그룹 태그 기준 위임으로 동작한다(회귀 계약).
     */
    @Test
    void removeByGroupDelegatesToRemoveByGroup() {
        service.remove("g1");

        verify(shareDbCacheService).removeByGroup("g1");
    }

    /**
     * 항목 단위 제거는 키 기준 위임으로 동작한다(회귀 계약).
     */
    @Test
    void removeByNameDelegatesToRemoveByKey() {
        service.remove("g1", "n1");

        verify(shareDbCacheService).removeByKey(service.getKey("g1", "n1"));
    }

    /**
     * 저장은 키와 <strong>원본 그룹 식별자</strong>를 그대로 전달한다(회귀 계약).
     */
    @Test
    void setSavesRawGroupId() {
        service.set("g1", "n1", "v1", 0L);

        verify(shareDbCacheService).saveValue("g1:n1", "v1", 0L, "g1");
    }

    /**
     * 캐시 DTO를 만든다.
     *
     * @param key 캐시 키
     * @param value 캐시 값
     * @return 캐시 DTO
     */
    private static ShareDbCache.DTO dto(String key, String value) {
        return ShareDbCache.DTO
                .builder()
                .cacheKey(key)
                .cacheValue(value)
                .cacheGroup("test-group")
                .build();
    }

    /** 구분자가 포함된 그룹을 조회하고 소비할 때 같은 인코딩 키를 사용하고 각 저장소 결과를 반환한다. */
    @Test
    void readsAndConsumesValuesUnderTheEncodedGroupKey() {
        when(shareDbCacheService.getValueByKey("a%3Ab:n")).thenReturn("first");
        when(shareDbCacheService.removeAndGetValueByKey("a%3Ab:n")).thenReturn("last");

        assertEquals("first", service.get("a:b", "n"));
        assertEquals("last", service.removeAndGet("a:b", "n"));
        verify(shareDbCacheService).removeAndGetValueByKey("a%3Ab:n");
    }

    /** 미지정·음수 기한은 무기한으로 저장하고 최소 양수 1ms는 그대로 유지한다. */
    @Test
    void normalizesOnlyMissingOrNegativeTtl() {
        service.set("g", "missing", "v", null);
        service.set("g", "negative", "v", -1L);
        service.set("g", "short", "v", 1L);

        verify(shareDbCacheService).saveValue("g:missing", "v", 0L, "g");
        verify(shareDbCacheService).saveValue("g:negative", "v", 0L, "g");
        verify(shareDbCacheService).saveValue("g:short", "v", 1L, "g");
    }
}
