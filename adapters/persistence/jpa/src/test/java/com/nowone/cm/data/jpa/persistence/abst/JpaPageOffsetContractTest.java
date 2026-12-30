package com.nowone.cm.data.jpa.persistence.abst;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.data.persistence.impl.DefaultMapDataAdapter;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchColumn;
import com.nowone.cm.data.search.SearchGroup;
import com.nowone.cm.data.search.SearchInput;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SliceImpl;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor.SpecificationFluentQuery;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.persistenceunit.PersistenceManagedTypes;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;

/** 어댑터 페이징 계약과 격리된 H2에서 실행한 SQL을 검증한다. */
class JpaPageOffsetContractTest {

    private static final String ID = "id";
    private static final Sort ID_DESC = Sort.by(Sort.Direction.DESC, ID);
    private static final List<Long> SORTED_IDS = List.of(5L, 4L, 3L, 2L, 1L);

    @Test
    void returnsZeroBasedFirstAndLastPages() {
        // 처음에는 2행, 마지막에는 1행이 남으며, 두 어댑터 모두 같은 시작 행과 번호를 반환한다.
        assertSharedPage(request(0).build(), 0, 0, List.of(5L, 4L));
        assertSharedPage(request(2).build(), 4, 2, List.of(1L));
    }

    @Test
    void usesExplicitOffsetAndLimitBeforePageAndSize() {
        // offset 1은 페이지 경계가 아니며, page 2 / size 3보다 offset 1 / limit 2가 우선한다.
        SearchParam param = request(2).size(3).offset(1).limit(2).build();
        assertSharedPage(param, 1, 0, List.of(4L, 3L));
    }

    @Test
    void calculatesStartFromPageWhenExplicitPairIsIncomplete() {
        // JPA에서는 limit 없는 offset을 버린다. 로컬의 정상 page/size 요청과 같은 0 기반 위치다.
        LookupFixture fixture = new LookupFixture();
        SearchParam jpaParam = request(1).offset(1).build();
        PageResult<Long> result = fixture.rowAdapter.listWithPage(jpaParam);
        PageResult<Map<String, Object>> local =
                fixture.defaultMapDataAdapter.listWithPage(request(1).build());

        fixture.assertPageable(1, 2, 1, 2);
        assertResult(result, List.of(3L, 2L), 1, 2);
        assertThat(ids(local.getList())).isEqualTo(result.getList());
        assertThat(local.getPage()).isEqualTo(result.getPage());
    }

    @Test
    void preservesEachAdaptersBehaviorWhenPageFlagIsOff() {
        // JPA는 명시적 offset/limit도 무시하고, 로컬은 페이징 플래그와 무관하게 창을 적용한다.
        LookupFixture fixture = new LookupFixture();
        SearchParam param = request(2).offset(3).limit(2).needPage(false).build();

        assertThat(fixture.rowAdapter.list(param)).isEqualTo(SORTED_IDS);
        assertResult(fixture.rowAdapter.listWithPage(param), SORTED_IDS, 0, 10);
        verify(fixture.rowRepository, times(2)).findAll(anySpecification(), eq(ID_DESC));

        assertThat(ids(fixture.defaultMapDataAdapter.list(param))).containsExactly(2L, 1L);
        PageResult<Map<String, Object>> local = fixture.defaultMapDataAdapter.listWithPage(param);
        assertThat(ids(local.getList())).containsExactly(2L, 1L);
        assertThat(local.getPage()).isEqualTo(1);
        assertThat(local.getSize()).isEqualTo(2);
    }

    @Test
    void preservesAllFlagWhileNumberingPagedJpaResponseFromZero() {
        // 두 목록은 isAll을 우선한다. 페이지 응답에서는 JPA가 needPage, 로컬이 isAll을 우선한다.
        LookupFixture fixture = new LookupFixture();
        SearchParam param = request(1).isAll(true).build();

        assertThat(fixture.rowAdapter.list(param)).isEqualTo(SORTED_IDS);
        assertThat(ids(fixture.defaultMapDataAdapter.list(param))).isEqualTo(SORTED_IDS);
        verify(fixture.rowRepository).findAll(anySpecification(), eq(ID_DESC));
        assertResult(fixture.rowAdapter.listWithPage(param), List.of(3L, 2L), 1, 2);
        fixture.assertPageable(1, 2, 1, 2);

        PageResult<Map<String, Object>> local = fixture.defaultMapDataAdapter.listWithPage(param);
        assertThat(ids(local.getList())).isEqualTo(SORTED_IDS);
        assertThat(local.getPage()).isZero();
        assertThat(local.getSize()).isEqualTo(SORTED_IDS.size());
        assertThat(local.getTotalCount()).isEqualTo(SORTED_IDS.size());
    }

    private static void assertSharedPage(SearchParam param, int offset, int page, List<Long> expected) {
        LookupFixture fixture = new LookupFixture();
        assertThat(fixture.rowAdapter.list(param)).isEqualTo(expected);
        assertThat(ids(fixture.defaultMapDataAdapter.list(param))).isEqualTo(expected);
        assertResult(fixture.rowAdapter.listWithPage(param), expected, page, 2);
        fixture.assertPageable(1, offset, page, 2);
        fixture.assertSlicePageable(offset, page, 2);

        PageResult<Map<String, Object>> local = fixture.defaultMapDataAdapter.listWithPage(param);
        assertThat(ids(local.getList())).isEqualTo(expected);
        assertThat(local.getPage()).isEqualTo(page);
        assertThat(local.getSize()).isEqualTo(2);
        assertThat(local.getTotalCount()).isEqualTo(SORTED_IDS.size());
    }

    private static void assertResult(PageResult<Long> result, List<Long> ids, int page, int size) {
        assertThat(result.getList()).isEqualTo(ids);
        assertThat(result.getPage()).isEqualTo(page);
        assertThat(result.getSize()).isEqualTo(size);
        assertThat(result.getTotalCount()).isEqualTo(SORTED_IDS.size());
    }

    private static SearchParam.Builder request(int page) {
        return SearchParam.builder().needPage(true).page(page).size(2).addSort(ID, SortOrderType.DESC);
    }

    private static List<Long> ids(List<Map<String, Object>> rows) {
        return rows.stream().map(row -> (Long) row.get(ID)).toList();
    }

    private static Specification<Row> anySpecification() {
        return any();
    }

    private static final class LookupFixture {
        private final RowRepository rowRepository = mock(RowRepository.class);
        private final RowFluentQuery rowFluentQuery = mock(RowFluentQuery.class);
        private final RowAdapter rowAdapter = new RowAdapter(rowRepository);
        private final DefaultMapDataAdapter defaultMapDataAdapter = new DefaultMapDataAdapter(List.of(
                Map.of("key", "3", ID, 3L),
                Map.of("key", "1", ID, 1L),
                Map.of("key", "5", ID, 5L),
                Map.of("key", "2", ID, 2L),
                Map.of("key", "4", ID, 4L)));

        private LookupFixture() {
            // 저장소 대역은 정렬된 고정 데이터에서 요청 오프셋에 해당하는 행만 반환한다.
            List<Row> rows = SORTED_IDS.stream().map(Row::new).toList();
            when(rowRepository.findAll(anySpecification(), any(Sort.class))).thenReturn(rows);
            when(rowRepository.findAll(anySpecification(), any(Pageable.class))).thenAnswer(invocation -> {
                Pageable pageable = invocation.getArgument(1);
                return new PageImpl<>(content(rows, pageable), pageable, rows.size());
            });
            when(rowFluentQuery.slice(any(Pageable.class))).thenAnswer(invocation -> {
                Pageable pageable = invocation.getArgument(0);
                boolean hasNext = pageable.getOffset() + pageable.getPageSize() < rows.size();
                return new SliceImpl<>(content(rows, pageable), pageable, hasNext);
            });
            when(rowRepository.findBy(anySpecification(), any())).thenAnswer(invocation -> {
                Function<SpecificationFluentQuery<Row>, List<Row>> queryFunction = invocation.getArgument(1);
                return queryFunction.apply(rowFluentQuery);
            });
        }

        private static List<Row> content(List<Row> rows, Pageable pageable) {
            int start = (int) pageable.getOffset();
            int end = Math.min(start + pageable.getPageSize(), rows.size());
            return rows.subList(start, end);
        }

        private void assertPageable(int calls, long offset, int page, int size) {
            ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
            verify(rowRepository, times(calls)).findAll(anySpecification(), captor.capture());
            for (Pageable pageable : captor.getAllValues()) {
                assertWindow(pageable, offset, page, size);
            }
        }

        private void assertSlicePageable(long offset, int page, int size) {
            ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
            verify(rowFluentQuery).slice(captor.capture());
            assertWindow(captor.getValue(), offset, page, size);
        }

        private static void assertWindow(Pageable pageable, long offset, int page, int size) {
            assertThat(pageable.getOffset()).isEqualTo(offset);
            assertThat(pageable.getPageNumber()).isEqualTo(page);
            assertThat(pageable.getPageSize()).isEqualTo(size);
            assertThat(pageable.getSort()).isEqualTo(ID_DESC);
        }
    }

    private interface RowFluentQuery extends SpecificationFluentQuery<Row> {}

    private interface RowRepository extends SearchableJpaRepository<Row, Long> {}

    private record Row(Long id) {}

    private static final class RowAdapter extends AbstractJPAAdapter<Long, Row, Long> {
        private final RowRepository rowRepository;

        private RowAdapter(RowRepository rowRepository) {
            super(Long.class, Row.class, mock(EntityManager.class), mock(ModelMapper.class), mock(IdGenerator.class));
            this.rowRepository = rowRepository;
        }

        /** 공개 JPA 조회 경로가 사용할 저장소 대역을 반환한다. */
        @Override
        protected SearchableJpaRepository<Row, Long> getJPARepository() {
            return rowRepository;
        }

        /** 이 테스트에서는 DTO 매핑 대신 식별자 전달만 검증한다. */
        @Override
        protected Long convertToDTO(Row entity, boolean isOrigin) {
            return entity.id();
        }
    }

    @Nested
    class SqlTests {
        private final SqlCapture sqlCapture = new SqlCapture();
        private LocalContainerEntityManagerFactoryBean factoryBean;
        private EntityManager entityManager;
        private SqlAdapter sqlAdapter;

        @BeforeEach
        void setUp() {
            String url = "jdbc:h2:mem:page_offset_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
            DriverManagerDataSource dataSource = new DriverManagerDataSource(url, "sa", "");
            dataSource.setDriverClassName("org.h2.Driver");
            factoryBean = new LocalContainerEntityManagerFactoryBean();
            factoryBean.setDataSource(dataSource);
            factoryBean.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            factoryBean.setManagedTypes(PersistenceManagedTypes.of(SqlRow.class.getName()));
            String inspectorKey = "hibernate.session_factory.statement_inspector";
            factoryBean.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop", inspectorKey, sqlCapture));
            factoryBean.afterPropertiesSet();
            EntityManagerFactory entityManagerFactory = factoryBean.getObject();
            entityManager = entityManagerFactory.createEntityManager();
            entityManager.getTransaction().begin();
            for (long id : SORTED_IDS) {
                entityManager.persist(new SqlRow(id, "matched"));
            }
            entityManager.persist(new SqlRow(9L, "excluded"));
            entityManager.getTransaction().commit();
            entityManager.clear();
            sqlAdapter = new SqlAdapter(entityManager);
        }

        @AfterEach
        void tearDown() {
            if (entityManager != null) {
                entityManager.close();
            }
            if (factoryBean != null) {
                factoryBean.destroy();
            }
        }

        @Test
        void skipsCountOnlyForContentQueryOnFullWindow() {
            // 일치 ID 5,4,3,2,1 중 offset 1에서 두 행을 읽으며, 뒤에 일치 행이 더 남는다.
            SearchParam param = sqlRequest(2);
            sqlCapture.reset();
            Page<SqlRow> before = sqlAdapter.findLegacyPage(param);
            sqlCapture.assertQueries(2, 1);
            assertThat(before.getPageable().getOffset()).isEqualTo(1);
            assertThat(rowIds(before)).containsExactly(4L, 3L);

            sqlCapture.reset();
            List<Long> content = sqlAdapter.list(param);
            sqlCapture.assertQueries(1, 0);
            assertThat(content).isEqualTo(rowIds(before));

            sqlCapture.reset();
            PageResult<Long> page = sqlAdapter.listWithPage(param);
            sqlCapture.assertQueries(2, 1);
            assertResult(page, content, 0, 2);
            assertThat(page.getTotalCount()).isEqualTo(before.getTotalElements());
        }

        /** offset만 있고 page 또는 size가 유효하지 않으면 두 조회 모두 보정한 페이지의 정렬된 행을 반환한다. */
        @ParameterizedTest
        @CsvSource({"0, 0, 0, 10", "-1, 2, 0, 2", "1, -1, 1, 10"})
        void normalizesInvalidPageWithOffsetButNoLimit(int page, int size, int expectedPage, int expectedSize) {
            SearchParam param = request(page)
                    .offset(0)
                    .size(size)
                    .addColumn("category", "matched", OpType.EQUAL)
                    .build();
            List<Long> expectedRows = SORTED_IDS.stream()
                    .skip((long) expectedPage * expectedSize)
                    .limit(expectedSize)
                    .toList();

            assertThat(sqlAdapter.list(param)).isEqualTo(expectedRows);
            assertResult(sqlAdapter.listWithPage(param), expectedRows, expectedPage, expectedSize);
        }

        @Test
        void keepsLegacyContentAtMaximumPageSize() {
            // 최대 limit도 기존처럼 offset 1부터 전부 반환하며, slice의 size + 1을 수행하지 않는다.
            SearchParam param = sqlRequest(Integer.MAX_VALUE);
            sqlCapture.reset();
            Page<SqlRow> before = sqlAdapter.findLegacyPage(param);
            sqlCapture.assertQueries(1, 0);
            assertThat(before.getPageable().getOffset()).isEqualTo(1);
            assertThat(rowIds(before)).containsExactly(4L, 3L, 2L, 1L);

            sqlCapture.reset();
            assertThat(sqlAdapter.list(param)).isEqualTo(rowIds(before));
            sqlCapture.assertQueries(1, 0);
        }

        /** 평면 조건과 중첩 AND·OR를 실제 H2에서 비교하고 저장 검색의 페이지·집계도 대조한다. */
        @Test
        void savedNestedSearchMatchesFlatSql() {
            SearchParam flat = request(0)
                    .addColumn("category", "matched")
                    .addColumn(ID, "2", OpType.LE)
                    .build();
            SearchGroup any = new SearchGroup(
                    true,
                    List.of(new SearchColumn(ID, "1"), new SearchColumn(ID, "2"), new SearchColumn(ID, "9")),
                    List.of());
            SearchParam nested = request(0)
                    .group(new SearchGroup(false, List.of(new SearchColumn("category", "matched")), List.of(any)))
                    .build();
            SearchParam restored = SearchInput.Param.restore(nested.save()).toSearchParam();
            assertThat(sqlAdapter.list(flat)).containsExactly(2L, 1L);
            assertThat(sqlAdapter.list(nested)).isEqualTo(sqlAdapter.list(flat));
            assertThat(sqlAdapter.listWithPage(restored).getList()).containsExactly(2L, 1L);
            assertThat(sqlAdapter.count(restored)).isEqualTo(2L);
        }

        private static SearchParam sqlRequest(int limit) {
            SearchParam.Builder builder = request(0).offset(1).limit(limit);
            return builder.addColumn("category", "matched", OpType.EQUAL).build();
        }

        private static List<Long> rowIds(Page<SqlRow> page) {
            return page.getContent().stream().map(row -> row.id).toList();
        }
    }

    private static final class SqlCapture implements StatementInspector {
        private final List<String> statements = new ArrayList<>();

        @Override
        public String inspect(String sql) {
            statements.add(sql);
            return sql;
        }

        private void reset() {
            // DDL, 픽스처 INSERT 및 이전 조회 SQL을 현재 호출 계측에서 제외한다.
            statements.clear();
        }

        private void assertQueries(int statementsCount, long countQueries) {
            assertThat(statements).hasSize(statementsCount);
            long actual = statements.stream().filter(SqlCapture::isCount).count();
            assertThat(actual).isEqualTo(countQueries);
        }

        private static boolean isCount(String sql) {
            return sql.toLowerCase(Locale.ROOT).contains("count(");
        }
    }

    private static final class SqlAdapter extends AbstractJPAAdapter<Long, SqlRow, Long> {
        private final SqlRepository sqlRepository;

        private SqlAdapter(EntityManager entityManager) {
            super(Long.class, SqlRow.class, entityManager, new ModelMapper(), mock(IdGenerator.class));
            sqlRepository = new JpaRepositoryFactory(entityManager).getRepository(SqlRepository.class);
        }

        /** 전환 전 분기와 같은 저장소 호출로 비교 기준을 구한다. */
        private Page<SqlRow> findLegacyPage(SearchParam param) {
            return sqlRepository.findAll(getSpecification(param), toPageable(param));
        }

        /** 페이징 쿼리를 실제 Spring Data 저장소에서 실행한다. */
        @Override
        protected SearchableJpaRepository<SqlRow, Long> getJPARepository() {
            return sqlRepository;
        }

        /** 결과의 순서와 시작 위치를 식별자로 검증한다. */
        @Override
        protected Long convertToDTO(SqlRow entity, boolean isOrigin) {
            return entity.id;
        }
    }

    private interface SqlRepository extends SearchableJpaRepository<SqlRow, Long> {}

    @Entity(name = "PageOffsetTestRow")
    @Table(name = "page_offset_test_row")
    public static class SqlRow {
        @Id
        private Long id;

        private String category;

        protected SqlRow() {}

        private SqlRow(long id, String category) {
            this.id = id;
            this.category = category;
        }
    }
}
