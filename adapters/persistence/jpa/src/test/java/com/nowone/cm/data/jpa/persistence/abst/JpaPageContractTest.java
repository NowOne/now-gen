package com.nowone.cm.data.jpa.persistence.abst;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SliceImpl;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor.SpecificationFluentQuery;

/**
 * 공개 조회 메서드에서 요청 해석, 저장소 인자, 응답 변환을 분리해 고정한다.
 * 저장소 대역의 행 슬라이스는 SQL 실행 결과가 아니며 정렬·필터·매핑의 DB 정확성을 보장하지 않는다.
 */
class JpaPageContractTest {

    private static final int PAGE_SIZE = 2;
    private static final List<Long> IDS = List.of(1L, 2L, 3L, 4L, 5L);
    private static final Sort ID_ASC = Sort.by(Sort.Direction.ASC, "id");

    @Test
    void capturesPageableAndResponseMetadataThroughPublicQueries() {
        // 기대값은 대역의 계산 결과가 아니라 각 입력별로 명시한다.
        // 마지막 두 행은 명시 offset에 limit이 없어 0 기반 page * size로 내려가는 계약이다.
        List<PageCase> cases = List.of(
                new PageCase(0, -1, -1, 0, 2, 0, 0, List.of(1L, 2L)),
                new PageCase(1, -1, -1, 2, 2, 2, 1, List.of(3L, 4L)),
                new PageCase(2, -1, -1, 4, 2, 4, 2, List.of(5L)),
                new PageCase(0, 2, 2, 2, 2, 2, 1, List.of(3L, 4L)),
                new PageCase(0, 3, 2, 3, 2, 3, 1, List.of(4L, 5L)),
                new PageCase(2, 0, 2, 0, 2, 0, 0, List.of(1L, 2L)),
                new PageCase(1, 3, -1, 3, -1, 2, 1, List.of(3L, 4L)),
                new PageCase(2, 3, -1, 3, -1, 4, 2, List.of(5L)));

        for (PageCase pageCase : cases) {
            SearchParam searchParam = request(pageCase.page(), pageCase.offset(), pageCase.limit(), true, false);
            assertThat(searchParam.getOffset()).isEqualTo(pageCase.searchOffset());
            assertThat(searchParam.getLimit()).isEqualTo(pageCase.searchLimit());

            // list는 fluent slice, listWithPage는 Page 경로를 각각 새 대역으로 관찰한다.
            Fixture listFixture = new Fixture();
            listFixture.stubSlicePage();
            assertThat(listFixture.adapter.list(searchParam)).isEqualTo(pageCase.rows());
            assertPageable(listFixture.captureSlicePageable(), pageCase);
            listFixture.verifyOnlyRepositoryUsed();

            Fixture pageFixture = new Fixture();
            pageFixture.stubPage();
            PageResult<Long> result = pageFixture.adapter.listWithPage(searchParam);
            assertPageable(pageFixture.capturePageable(), pageCase);
            assertResult(result, pageCase.rows(), pageCase.responsePage(), PAGE_SIZE, IDS.size());
            pageFixture.verifyOnlyRepositoryUsed();
        }
    }

    @Test
    void doesNotTreatStandaloneLimitAsAResultCap() {
        // needPage=false에서는 limit을 단독 지정해도 전체 정렬 경로를 사용한다.
        SearchParam unpaged = request(1, -1, 1, false, false);
        Fixture unpagedFixture = new Fixture();
        unpagedFixture.stubSorted();
        assertThat(unpagedFixture.adapter.list(unpaged)).isEqualTo(IDS);
        assertThat(unpagedFixture.captureSort()).isEqualTo(ID_ASC);
        unpagedFixture.verifyOnlyRepositoryUsed();

        // offset 없이 지정한 limit은 needPage=true에서 page/size를 대체하지 않는다.
        PageCase pageCase = new PageCase(1, -1, 1, 2, PAGE_SIZE, 2, 1, List.of(3L, 4L));
        SearchParam searchParam = request(pageCase.page(), pageCase.offset(), pageCase.limit(), true, false);
        assertThat(searchParam.getOffset()).isEqualTo(pageCase.searchOffset());
        assertThat(searchParam.getLimit()).isEqualTo(pageCase.searchLimit());

        Fixture listFixture = new Fixture();
        listFixture.stubSlicePage();
        assertThat(listFixture.adapter.list(searchParam)).isEqualTo(pageCase.rows());
        assertPageable(listFixture.captureSlicePageable(), pageCase);
        listFixture.verifyOnlyRepositoryUsed();

        Fixture pageFixture = new Fixture();
        pageFixture.stubPage();
        PageResult<Long> result = pageFixture.adapter.listWithPage(searchParam);
        assertPageable(pageFixture.capturePageable(), pageCase);
        assertResult(result, pageCase.rows(), pageCase.responsePage(), PAGE_SIZE, IDS.size());
        pageFixture.verifyOnlyRepositoryUsed();
    }

    @Test
    void ignoresPageAndExplicitOffsetWhenNeedPageIsFalse() {
        // 유효한 offset/limit도 needPage=false이면 공개 진입점에서는 적용되지 않는다.
        for (int page : List.of(0, 1, 2)) {
            for (int offset : List.of(-1, 2, 3)) {
                int limit = offset < 0 ? -1 : PAGE_SIZE;
                SearchParam searchParam = request(page, offset, limit, false, false);
                assertThat(searchParam.getOffset()).isEqualTo(offset);
                assertThat(searchParam.getLimit()).isEqualTo(limit);

                Fixture listFixture = new Fixture();
                listFixture.stubSorted();
                assertThat(listFixture.adapter.list(searchParam)).isEqualTo(IDS);
                assertThat(listFixture.captureSort()).isEqualTo(ID_ASC);
                listFixture.verifyOnlyRepositoryUsed();

                Fixture pageFixture = new Fixture();
                pageFixture.stubSorted();
                PageResult<Long> result = pageFixture.adapter.listWithPage(searchParam);
                assertThat(pageFixture.captureSort()).isEqualTo(ID_ASC);
                // 무페이징 응답은 요청 크기 2 대신 PageResult(List)의 기본 크기 10을 유지한다.
                assertResult(result, IDS, 0, 10, IDS.size());
                pageFixture.verifyOnlyRepositoryUsed();
            }
        }
    }

    @Test
    void distinguishesAllFlagBetweenListAndListWithPage() {
        // isAll=true는 list에서만 페이징을 우회한다. listWithPage는 needPage를 우선한다.
        SearchParam searchParam = request(1, -1, -1, true, true);
        Fixture listFixture = new Fixture();
        listFixture.stubSorted();
        assertThat(listFixture.adapter.list(searchParam)).isEqualTo(IDS);
        assertThat(listFixture.captureSort()).isEqualTo(ID_ASC);
        listFixture.verifyOnlyRepositoryUsed();

        Fixture pageFixture = new Fixture();
        pageFixture.stubPage();
        PageResult<Long> result = pageFixture.adapter.listWithPage(searchParam);
        Pageable pageable = pageFixture.capturePageable();
        assertThat(pageable).isInstanceOf(OffsetLimitPageable.class);
        assertThat(pageable.getOffset()).isEqualTo(2);
        assertThat(pageable.getPageSize()).isEqualTo(PAGE_SIZE);
        assertThat(pageable.getSort()).isEqualTo(ID_ASC);
        assertResult(result, List.of(3L, 4L), 1, PAGE_SIZE, IDS.size());
        pageFixture.verifyOnlyRepositoryUsed();
    }

    private static SearchParam request(int page, int offset, int limit, boolean needPage, boolean isAll) {
        return SearchParam.builder()
                .page(page)
                .size(PAGE_SIZE)
                .offset(offset)
                .limit(limit)
                .needPage(needPage)
                .isAll(isAll)
                .addSort("id", SortOrderType.ASC)
                .build();
    }

    private static void assertPageable(Pageable pageable, PageCase pageCase) {
        assertThat(pageable).isInstanceOf(OffsetLimitPageable.class);
        assertThat(pageable.getOffset()).isEqualTo(pageCase.queryOffset());
        assertThat(pageable.getPageSize()).isEqualTo(PAGE_SIZE);
        assertThat(pageable.getPageNumber()).isEqualTo(pageCase.responsePage());
        assertThat(pageable.getSort()).isEqualTo(ID_ASC);
    }

    private static void assertResult(PageResult<Long> result, List<Long> rows, int page, int size, long totalCount) {
        assertThat(result.getList()).isEqualTo(rows);
        assertThat(result.getPage()).isEqualTo(page);
        assertThat(result.getSize()).isEqualTo(size);
        assertThat(result.getTotalCount()).isEqualTo(totalCount);
    }

    private record PageCase(
            int page,
            int offset,
            int limit,
            int searchOffset,
            int searchLimit,
            long queryOffset,
            int responsePage,
            List<Long> rows) {}

    /** DB를 띄우지 않고 실제 어댑터의 공개 조회 경계까지만 실행하는 독립 대역이다. */
    private static final class Fixture {
        private final IdRepository idRepository = mock(IdRepository.class);
        private final IdFluentQuery fluentQuery = mock(IdFluentQuery.class);
        private final EntityManager entityManager = mock(EntityManager.class);
        private final ModelMapper modelMapper = mock(ModelMapper.class);
        private final IdGenerator idGenerator = mock(IdGenerator.class);
        private final IdAdapter adapter = new IdAdapter(entityManager, modelMapper, idGenerator, idRepository);

        private void stubSlicePage() {
            // 콘텐츠 전용 경로는 fluent slice를 사용하므로 그 경계에서 고정 ID를 잘라 반환한다.
            when(fluentQuery.slice(any(Pageable.class))).thenAnswer(invocation -> {
                Pageable pageable = invocation.getArgument(0);
                int start = (int) Math.min(pageable.getOffset(), IDS.size());
                int end = Math.min(start + pageable.getPageSize(), IDS.size());
                List<IdEntity> entities =
                        IDS.subList(start, end).stream().map(IdEntity::new).toList();
                return new SliceImpl<>(entities, pageable, end < IDS.size());
            });
            when(idRepository.findBy(anyIdSpecification(), any())).thenAnswer(invocation -> {
                Function<SpecificationFluentQuery<IdEntity>, List<IdEntity>> queryFunction = invocation.getArgument(1);
                return queryFunction.apply(fluentQuery);
            });
        }

        private void stubPage() {
            // 캡처 대상 Pageable로 고정 ID를 잘라 돌려줄 뿐, Specification/SQL은 실행하지 않는다.
            when(idRepository.findAll(anyIdSpecification(), any(Pageable.class)))
                    .thenAnswer(invocation -> {
                        Pageable pageable = invocation.getArgument(1);
                        int start = (int) Math.min(pageable.getOffset(), IDS.size());
                        int end = Math.min(start + pageable.getPageSize(), IDS.size());
                        List<IdEntity> entities = IDS.subList(start, end).stream()
                                .map(IdEntity::new)
                                .toList();
                        return new PageImpl<>(entities, pageable, IDS.size());
                    });
        }

        private void stubSorted() {
            when(idRepository.findAll(anyIdSpecification(), any(Sort.class)))
                    .thenReturn(IDS.stream().map(IdEntity::new).toList());
        }

        private Pageable capturePageable() {
            ArgumentCaptor<Pageable> argumentCaptor = ArgumentCaptor.forClass(Pageable.class);
            verify(idRepository).findAll(anyIdSpecification(), argumentCaptor.capture());
            return argumentCaptor.getValue();
        }

        private Pageable captureSlicePageable() {
            ArgumentCaptor<Pageable> argumentCaptor = ArgumentCaptor.forClass(Pageable.class);
            verify(fluentQuery).slice(argumentCaptor.capture());
            verify(idRepository).findBy(anyIdSpecification(), any());
            return argumentCaptor.getValue();
        }

        private Sort captureSort() {
            ArgumentCaptor<Sort> argumentCaptor = ArgumentCaptor.forClass(Sort.class);
            verify(idRepository).findAll(anyIdSpecification(), argumentCaptor.capture());
            return argumentCaptor.getValue();
        }

        private void verifyOnlyRepositoryUsed() {
            verifyNoMoreInteractions(idRepository, fluentQuery);
            verifyNoInteractions(entityManager, modelMapper, idGenerator);
        }

        private static Specification<IdEntity> anyIdSpecification() {
            return org.mockito.ArgumentMatchers.<Specification<IdEntity>>any();
        }
    }

    /** 제네릭 저장소를 raw type 없이 Mockito로 대체하기 위한 테스트 전용 타입이다. */
    private interface IdRepository extends SearchableJpaRepository<IdEntity, Long> {}

    /** fluent 조회 경계를 대역으로 대체하기 위한 테스트 전용 타입이다. */
    private interface IdFluentQuery extends SpecificationFluentQuery<IdEntity> {}

    /** 엔티티 타입과 식별자 타입을 분리하되 비교에 사용하는 ID 값은 그대로 유지한다. */
    private record IdEntity(Long id) {}

    private static final class IdAdapter extends AbstractJPAAdapter<Long, IdEntity, Long> {
        private final IdRepository idRepository;

        private IdAdapter(
                EntityManager entityManager,
                ModelMapper modelMapper,
                IdGenerator idGenerator,
                IdRepository idRepository) {
            super(Long.class, IdEntity.class, entityManager, modelMapper, idGenerator);
            this.idRepository = idRepository;
        }

        /** 실제 조회 구현에 저장소 대역만 주입하며 페이지 변환은 재정의하지 않는다. */
        @Override
        protected SearchableJpaRepository<IdEntity, Long> getJPARepository() {
            return idRepository;
        }

        /** ID 전달만 관찰하므로 실제 매핑 대신 테스트 엔티티의 ID를 추출한다. */
        @Override
        protected Long convertToDTO(IdEntity entity, boolean isOrigin) {
            return entity.id();
        }
    }
}
