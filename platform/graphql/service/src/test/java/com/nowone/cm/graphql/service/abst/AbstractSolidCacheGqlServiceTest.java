package com.nowone.cm.graphql.service.abst;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.dto.SolidCache;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.CmService;
import java.nio.ByteBuffer;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Solid Cache 조회의 UUID 변환과 나머지 연산의 위임 경계를 외부 I/O 없이 확인한다. */
@ExtendWith(MockitoExtension.class)
class AbstractSolidCacheGqlServiceTest {

    private static final String STANDARD_OID = "000000ab-00cd-7def-8abc-000000001234";

    @Mock
    private CmService<SolidCache.DTO, byte[]> cmService;

    private TestSolidCacheGqlService gqlService;

    @BeforeEach
    void setUp() {
        gqlService = new TestSolidCacheGqlService(cmService);
    }

    @Test
    void rejectsNullDelegateAtConstruction() {
        // 캐시 ID 변환 경로에 진입하기 전에 누락된 하위 서비스를 확인한다.
        NullPointerException failure =
                assertThrows(NullPointerException.class, () -> new TestSolidCacheGqlService(null));

        assertEquals("cmService", failure.getMessage());
        verifyNoInteractions(cmService);
    }

    @ParameterizedTest
    @ValueSource(strings = {STANDARD_OID, "000000AB-00CD-7DEF-8ABC-000000001234", "ab-cd-7def-8abc-1234"})
    void getsSameBinaryIdForEachSupportedUuidForm(String oid) {
        SolidCache.DTO found = new SolidCache.DTO();
        when(cmService.get(any(byte[].class))).thenReturn(found);

        assertSame(found, gqlService.get(oid));

        // 운영 변환기를 재사용하지 않고 합성 UUID의 상·하위 비트를 직접 기록해 길이와 순서를 함께 확인한다.
        ArgumentCaptor<byte[]> cacheId = ArgumentCaptor.forClass(byte[].class);
        verify(cmService).get(cacheId.capture());
        assertArrayEquals(expectedCacheId(), cacheId.getValue());
        verifyNoMoreInteractions(cmService);
    }

    @Test
    void acceptsValidVersionFourUuid() {
        String oid = "000000ab-00cd-4def-8abc-000000001234";
        byte[] expected = ByteBuffer.allocate(2 * Long.BYTES)
                .putLong(0x000000AB00CD4DEFL)
                .putLong(0x8ABC000000001234L)
                .array();
        ArgumentCaptor<byte[]> cacheId = ArgumentCaptor.forClass(byte[].class);

        // 현재 파서는 UUID 버전을 제한하지 않으므로 v4도 조회에 사용할 수 있다.
        gqlService.get(oid);

        verify(cmService).get(cacheId.capture());
        assertArrayEquals(expected, cacheId.getValue());
        verifyNoMoreInteractions(cmService);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t\n"})
    void rejectsMissingUuidBeforeCallingDelegate(String oid) {
        // 누락된 식별자는 파싱 실패와 구분하고 하위 조회를 시작하지 않는다.
        CmException failure = assertThrows(CmException.class, () -> gqlService.get(oid));

        assertEquals(CmErrorCode.NULL_ERROR.getErrorId(), failure.getErrorId());
        assertArrayEquals(new String[] {"oid"}, failure.getMsgArgs());
        verifyNoInteractions(cmService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"synthetic-invalid-uuid", " " + STANDARD_OID, STANDARD_OID + " "})
    void rejectsMalformedUuidWithoutExposingInput(String oid) {
        // 앞뒤 공백을 보정하지 않으며 원문이 들어갈 수 있는 파서 예외도 노출하지 않는다.
        CmException failure = assertThrows(CmException.class, () -> gqlService.get(oid));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), failure.getErrorId());
        assertArrayEquals(new String[] {"oid"}, failure.getMsgArgs());
        assertFalse(String.valueOf(failure.getMessage()).contains(oid));
        assertNull(failure.getCause());
        verifyNoInteractions(cmService);
    }

    @Test
    void preservesNullForValidUuid() {
        when(cmService.get(any(byte[].class))).thenReturn(null);

        // UUID 변환이 정상이어도 조회 대상이 없다면 하위 서비스의 null을 그대로 반환한다.
        assertNull(gqlService.get(STANDARD_OID));

        verify(cmService).get(any(byte[].class));
        verifyNoMoreInteractions(cmService);
    }

    @Test
    void propagatesSameDelegateExceptionForValidUuid() {
        IllegalArgumentException failure = new IllegalArgumentException("하위 캐시 조회 실패");
        when(cmService.get(any(byte[].class))).thenThrow(failure);

        // 유효 UUID로 조회했으므로 하위 서비스가 던진 예외는 파싱 실패와 구분되어야 한다.
        assertSame(failure, assertThrows(IllegalArgumentException.class, () -> gqlService.get(STANDARD_OID)));

        verify(cmService).get(any(byte[].class));
        verifyNoMoreInteractions(cmService);
    }

    @Test
    void delegatesEachMutationWithOriginalDtoAndReturnsOriginalResult() {
        // 문자열 OID와 바이너리 ID를 함께 주어도 DTO 복사나 ID 선택은 이 계층의 책임이 아니다.
        SolidCache.DTO input = SolidCache.DTO
                .builder()
                .oid(STANDARD_OID)
                .cacheId(expectedCacheId())
                .cacheKey("synthetic-key")
                .build();
        SolidCache.DTO added = new SolidCache.DTO();
        SolidCache.DTO edited = new SolidCache.DTO();
        SolidCache.DTO removed = new SolidCache.DTO();
        when(cmService.add(same(input))).thenReturn(added);
        when(cmService.edit(same(input))).thenReturn(edited);
        when(cmService.remove(same(input))).thenReturn(removed);

        assertSame(added, gqlService.add(input));
        assertSame(edited, gqlService.edit(input));
        assertSame(removed, gqlService.remove(input));

        verify(cmService).add(same(input));
        verify(cmService).edit(same(input));
        verify(cmService).remove(same(input));
        verifyNoMoreInteractions(cmService);
    }

    @Test
    void delegatesSearchAndCountWithOriginalParameters() {
        SearchParam searchParam = new SearchParam();
        List<SolidCache.DTO> list = List.of(new SolidCache.DTO());
        PageResult<SolidCache.DTO> page = new PageResult<>(list, 1, 10, 12L);
        Long filteredCount = 12L;
        Long totalCount = 31L;
        when(cmService.list(same(searchParam))).thenReturn(list);
        when(cmService.listWithPage(same(searchParam))).thenReturn(page);
        when(cmService.count(same(searchParam))).thenReturn(filteredCount);
        when(cmService.countAll()).thenReturn(totalCount);

        // 단건 조회와 달리 검색 조건은 변환하지 않으며 반환된 목록과 페이지도 다시 포장하지 않는다.
        assertSame(list, gqlService.list(searchParam));
        assertSame(page, gqlService.listWithPage(searchParam));
        assertEquals(filteredCount, gqlService.count(searchParam));
        assertEquals(totalCount, gqlService.countAll());

        verify(cmService).list(same(searchParam));
        verify(cmService).listWithPage(same(searchParam));
        verify(cmService).count(same(searchParam));
        verify(cmService).countAll();
        verifyNoMoreInteractions(cmService);
    }

    @Test
    void passesNullSearchParametersToDelegate() {
        // UUID 입력 검증은 단건 조회에만 적용되며 검색 조건에는 적용하지 않는다.
        gqlService.list(null);
        gqlService.listWithPage(null);
        gqlService.count(null);

        verify(cmService).list(null);
        verify(cmService).listWithPage(null);
        verify(cmService).count(null);
        verifyNoMoreInteractions(cmService);
    }

    private static byte[] expectedCacheId() {
        return ByteBuffer.allocate(2 * Long.BYTES)
                .putLong(0x000000AB00CD7DEFL)
                .putLong(0x8ABC000000001234L)
                .array();
    }

    private static final class TestSolidCacheGqlService extends AbstractSolidCacheGqlService<SolidCache.DTO> {
        private TestSolidCacheGqlService(CmService<SolidCache.DTO, byte[]> cmService) {
            super(cmService);
        }
    }
}
