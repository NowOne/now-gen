package com.nowone.share.graphql.service.impl;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.nowone.share.cmm.dto.ShareSolidCache;
import com.nowone.share.service.ShareSolidCacheService;
import java.nio.ByteBuffer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Solid Cache의 수정 식별자 변환과 삭제 위임의 책임을 실제 GraphQL 구현체에서 확인한다. */
@ExtendWith(MockitoExtension.class)
class DefaultShareSolidCacheGqlServiceTest {

    private static final String OID = "000000ab-00cd-7def-8abc-000000001234";
    private static final long OID_LOW_BITS = 0x8ABC000000001234L;

    @Mock
    private ShareSolidCacheService shareSolidCacheService;

    @Captor
    private ArgumentCaptor<ShareSolidCache.DTO> dtoCaptor;

    private DefaultShareSolidCacheGqlService gqlService;

    @BeforeEach
    void setUp() {
        gqlService = new DefaultShareSolidCacheGqlService(shareSolidCacheService);
    }

    @Test
    void editsCopyWithBinaryIdWhenOnlyOidIsPresent() {
        ShareSolidCache.DTO input = inputDto(OID, null);
        ShareSolidCache.DTO saved = new ShareSolidCache.DTO();
        when(shareSolidCacheService.edit(any(ShareSolidCache.DTO.class))).thenReturn(saved);

        // OID만 있으면 새 DTO에 바이너리 ID를 채우고 하위 반환 객체는 재포장하지 않는다.
        assertSame(saved, gqlService.edit(input));

        assertEditedCopy(input);
        assertEquals(OID, input.getOid());
        assertNull(input.getCacheId());
    }

    @Test
    void rejectsCacheIdOnlyEditWithoutCallingDelegate() {
        ShareSolidCache.DTO input = inputDto(null, binaryId(OID_LOW_BITS));

        // 수정에는 삭제와 같은 ID 폴백이 없으므로 기존 OID 변환 단계에서 실패한다.
        assertThrows(NullPointerException.class, () -> gqlService.edit(input));

        verifyNoInteractions(shareSolidCacheService);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void prefersOidWhenBothIdsArePresent(boolean matchingIds) {
        long inputLowBits = matchingIds ? OID_LOW_BITS : OID_LOW_BITS + 1;
        ShareSolidCache.DTO input = inputDto(OID, binaryId(inputLowBits));

        // 두 ID의 일치 여부와 관계없이 OID로 정규화하되 원본의 식별자 값은 보존한다.
        gqlService.edit(input);

        assertEditedCopy(input);
        assertEquals(OID, input.getOid());
        assertArrayEquals(binaryId(inputLowBits), input.getCacheId());
    }

    @Test
    void preservesNullEditResult() {
        ShareSolidCache.DTO input = inputDto(OID, null);
        when(shareSolidCacheService.edit(any(ShareSolidCache.DTO.class))).thenReturn(null);

        // 하위 서비스가 수정 결과를 반환하지 않아도 예외나 대체 DTO로 변경하지 않는다.
        assertNull(gqlService.edit(input));

        assertEditedCopy(input);
    }

    @Test
    void propagatesSameEditFailure() {
        ShareSolidCache.DTO input = inputDto(OID, null);
        IllegalStateException failure = new IllegalStateException("하위 Solid Cache 수정 실패");
        when(shareSolidCacheService.edit(any(ShareSolidCache.DTO.class))).thenThrow(failure);

        // 유효 OID의 수정 호출이 던진 예외를 입력 오류로 바꾸거나 감싸지 않는다.
        assertSame(failure, assertThrows(IllegalStateException.class, () -> gqlService.edit(input)));

        assertEditedCopy(input);
    }

    @Test
    void delegatesCacheIdOnlyRemoveWithOriginalDto() {
        ShareSolidCache.DTO input = inputDto(null, binaryId(OID_LOW_BITS));
        ShareSolidCache.DTO removed = new ShareSolidCache.DTO();
        when(shareSolidCacheService.remove(same(input))).thenReturn(removed);

        // 삭제는 수정의 OID 변환을 적용하지 않고 ID 선택을 하위 서비스에 맡긴다.
        assertSame(removed, gqlService.remove(input));

        verify(shareSolidCacheService).remove(same(input));
        verifyNoMoreInteractions(shareSolidCacheService);
    }

    private void assertEditedCopy(ShareSolidCache.DTO input) {
        verify(shareSolidCacheService).edit(dtoCaptor.capture());
        ShareSolidCache.DTO forwarded = dtoCaptor.getValue();
        assertNotSame(input, forwarded);
        assertEquals(OID, forwarded.getOid());
        assertArrayEquals(binaryId(OID_LOW_BITS), forwarded.getCacheId());
        assertEquals(input.getCacheKey(), forwarded.getCacheKey());
        assertEquals(input.getCacheGroup(), forwarded.getCacheGroup());
        assertEquals(input.getCacheValue(), forwarded.getCacheValue());
        // 배열의 내용만 비교하고 얕은 복사나 깊은 복사를 강제하지 않는다.
        assertArrayEquals(input.getValueBytes(), forwarded.getValueBytes());
        assertEquals(input.getTtlMillis(), forwarded.getTtlMillis());
        verifyNoMoreInteractions(shareSolidCacheService);
    }

    private static ShareSolidCache.DTO inputDto(String oid, byte[] cacheId) {
        return ShareSolidCache.DTO
                .builder()
                .oid(oid)
                .cacheId(cacheId)
                .cacheKey("synthetic-key")
                .cacheGroup("synthetic-group")
                .cacheValue("synthetic-value")
                .valueBytes(new byte[] {1, 2, 3})
                .ttlMillis(5_000L)
                .build();
    }

    private static byte[] binaryId(long lowBits) {
        // 운영 변환기의 구현을 호출하지 않고 합성 UUID의 상·하위 비트를 기록한다.
        ByteBuffer buffer = ByteBuffer.allocate(2 * Long.BYTES);
        buffer.putLong(0x000000AB00CD7DEFL);
        buffer.putLong(lowBits);
        return buffer.array();
    }
}
