package com.nowone.cm.graphql.service.abst;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.service.CmService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** 일반 GraphQL 서비스가 입력과 결과를 변환하지 않고 하위 서비스에 위임하는지 확인한다. */
@ExtendWith(MockitoExtension.class)
class AbstractGqlServiceTest {

    @Mock
    private CmService<TestDto, TestId> cmService;

    private TestGqlService gqlService;

    @BeforeEach
    void setUp() {
        gqlService = new TestGqlService(cmService);
    }

    @Test
    void rejectsNullDelegateAtConstruction() {
        // 최초 요청까지 미루지 않고 생성 시점에 누락된 의존성을 식별한다.
        NullPointerException failure = assertThrows(NullPointerException.class, () -> new TestGqlService(null));

        assertEquals("cmService", failure.getMessage());
        verifyNoInteractions(cmService);
    }

    @Test
    void delegatesGetWithOriginalIdAndReturnsOriginalDto() {
        TestId oid = new TestId();
        TestDto found = new TestDto();
        when(cmService.get(same(oid))).thenReturn(found);

        // 일반 조회는 ID 타입에 관한 별도 규칙을 적용하지 않는다.
        assertSame(found, gqlService.get(oid));

        verify(cmService).get(same(oid));
        verifyNoMoreInteractions(cmService);
    }

    @Test
    void delegatesEachMutationWithOriginalDtoAndReturnsOriginalResult() {
        TestDto input = new TestDto();
        TestDto added = new TestDto();
        TestDto edited = new TestDto();
        TestDto removed = new TestDto();
        when(cmService.add(same(input))).thenReturn(added);
        when(cmService.edit(same(input))).thenReturn(edited);
        when(cmService.remove(same(input))).thenReturn(removed);

        // 삭제도 ID가 아닌 원본 DTO를 넘기며, 각 작업은 하위 서비스의 반환 객체를 그대로 돌려준다.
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
        List<TestDto> list = List.of(new TestDto());
        PageResult<TestDto> page = new PageResult<>(list, 2, 10, 23L);
        Long filteredCount = 23L;
        Long totalCount = 41L;
        when(cmService.list(same(searchParam))).thenReturn(list);
        when(cmService.listWithPage(same(searchParam))).thenReturn(page);
        when(cmService.count(same(searchParam))).thenReturn(filteredCount);
        when(cmService.countAll()).thenReturn(totalCount);

        // 목록과 페이지는 복사 여부를 검사하고, 하위 반환 타입이 long인 카운트는 값만 비교한다.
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
    void preservesNullResultsFromDelegate() {
        TestId oid = new TestId();
        SearchParam searchParam = new SearchParam();
        when(cmService.get(same(oid))).thenReturn(null);
        when(cmService.list(same(searchParam))).thenReturn(null);

        // 조회 결과가 없을 때 예외나 빈 목록으로 바꾸지 않는다.
        assertNull(gqlService.get(oid));
        assertNull(gqlService.list(searchParam));

        verify(cmService).get(same(oid));
        verify(cmService).list(same(searchParam));
        verifyNoMoreInteractions(cmService);
    }

    @Test
    void passesNullSearchParametersToDelegate() {
        // 검색 조건이 없을 때의 의미는 하위 서비스가 결정한다.
        gqlService.list(null);
        gqlService.listWithPage(null);
        gqlService.count(null);

        verify(cmService).list(null);
        verify(cmService).listWithPage(null);
        verify(cmService).count(null);
        verifyNoMoreInteractions(cmService);
    }

    @Test
    void propagatesSameExceptionFromDelegate() {
        TestDto input = new TestDto();
        IllegalStateException failure = new IllegalStateException("하위 서비스 수정 실패");
        when(cmService.edit(same(input))).thenThrow(failure);

        // 타입뿐 아니라 인스턴스도 같아야 하위 예외를 재생성하거나 감싸지 않았음을 확인할 수 있다.
        assertSame(failure, assertThrows(IllegalStateException.class, () -> gqlService.edit(input)));

        verify(cmService).edit(same(input));
        verifyNoMoreInteractions(cmService);
    }

    private static final class TestGqlService extends AbstractGqlService<TestDto, TestId> {
        private TestGqlService(CmService<TestDto, TestId> cmService) {
            super(cmService);
        }
    }

    private static final class TestDto {}

    private static final class TestId {}
}
