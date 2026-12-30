package com.nowone.cm.data.jpa.persistence.abst;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.persistenceunit.PersistenceManagedTypes;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;

/**
 * 생략 인식 조인 계획(JPA-04)의 계약을 격리된 H2에서 검증한다.
 *
 * <p>선택적(nullable) {@code @ManyToOne} 연관을 가진 엔티티 픽스처로, 평가되지 않는 중첩 필터가
 * 연관이 없는 행을 탈락시키지 않는지 확인한다. 또한 실제 평가되는 필터에서는 INNER JOIN이 그대로
 * 유지되는지, 목록과 COUNT가 같은 조건에서 일치하는지 {@link StatementInspector}로 검증한다.</p>
 */
class JpaNestedJoinContractTest {

    private final SqlCapture sqlCapture = new SqlCapture();
    private LocalContainerEntityManagerFactoryBean factoryBean;
    private EntityManager entityManager;
    private NestedAdapter nestedAdapter;

    /**
     * 연관이 없는 행 1건과 연관이 있는 행 2건을 준비한다.
     *
     * <p>1번 행은 {@code assoc}가 null이므로, 평가되지 않는 중첩 필터가 INNER JOIN을 만들면
     * 결과에서 사라진다. 이 픽스처가 회귀의 판별 기준이 된다.</p>
     */
    @BeforeEach
    void setUp() {
        String url = "jdbc:h2:mem:nested_join_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
        DriverManagerDataSource dataSource = new DriverManagerDataSource(url, "sa", "");
        dataSource.setDriverClassName("org.h2.Driver");
        factoryBean = new LocalContainerEntityManagerFactoryBean();
        factoryBean.setDataSource(dataSource);
        factoryBean.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
        factoryBean.setManagedTypes(PersistenceManagedTypes.of(NestedRow.class.getName(), NestedAssoc.class.getName()));
        String inspectorKey = "hibernate.session_factory.statement_inspector";
        factoryBean.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop", inspectorKey, sqlCapture));
        factoryBean.afterPropertiesSet();
        EntityManagerFactory entityManagerFactory = factoryBean.getObject();
        entityManager = entityManagerFactory.createEntityManager();
        entityManager.getTransaction().begin();
        NestedAssoc matched = new NestedAssoc(10L, "matched");
        NestedAssoc other = new NestedAssoc(11L, "other");
        entityManager.persist(matched);
        entityManager.persist(other);
        entityManager.persist(new NestedRow(1L, "alpha", null));
        entityManager.persist(new NestedRow(2L, "beta", matched));
        entityManager.persist(new NestedRow(3L, "gamma", other));
        entityManager.getTransaction().commit();
        entityManager.clear();
        nestedAdapter = new NestedAdapter(entityManager);
    }

    /** 테스트가 만든 EntityManager와 팩토리를 정리한다. */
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
    void blankKeywordNestedFilterKeepsRowsWithoutAssociation() {
        // 키워드가 빈 중첩 필터는 평가되지 않는다. INNER JOIN이 만들어지면 연관이 없는 1번 행이 탈락한다.
        SearchParam param =
                orderedQuery().addColumn("assoc.assocName", "", OpType.EQUAL).build();

        sqlCapture.reset();
        List<Long> ids = nestedAdapter.list(param);

        assertThat(ids).containsExactly(1L, 2L, 3L);
        sqlCapture.assertNoJoin();
    }

    @Test
    void emptyJavaListNestedFilterNarrowsToZeroRows() {
        // Stage 2 승인 정책: 빈 IN은 생략이 아니라 거짓 조건이므로 결과가 0행이다.
        // 평가되는 조건이므로 조인 계획에는 포함되지만, 거짓 조건이 행을 남기지 않는다.
        SearchParam param =
                orderedQuery().addColumn("assoc.id", List.of(), OpType.IN).build();

        sqlCapture.reset();
        List<Long> ids = nestedAdapter.list(param);

        assertThat(ids).isEmpty();
        assertThat(nestedAdapter.count(param)).isZero();
        sqlCapture.assertNoJoin();
    }

    @Test
    void emptyNotInNestedFilterKeepsRowsWithoutAssociation() {
        // 빈 NOT_IN은 참(항등원)이므로 연관이 없는 행도 남아야 한다. 조인을 만들면 그 의미가 깨진다.
        SearchParam listParam =
                orderedQuery().addColumn("assoc.id", List.of(), OpType.NOT_IN).build();
        SearchParam jsonParam =
                orderedQuery().addColumn("assoc.id", "[]", OpType.NOT_IN).build();

        sqlCapture.reset();
        List<Long> fromList = nestedAdapter.list(listParam);
        assertThat(fromList).containsExactly(1L, 2L, 3L);
        sqlCapture.assertNoJoin();

        sqlCapture.reset();
        List<Long> fromJson = nestedAdapter.list(jsonParam);
        assertThat(fromJson).containsExactly(1L, 2L, 3L);
        sqlCapture.assertNoJoin();

        assertThat(nestedAdapter.count(listParam)).isEqualTo(fromList.size());
        assertThat(nestedAdapter.count(jsonParam)).isEqualTo(fromJson.size());
    }

    @Test
    void jsonEmptyArrayInNestedFilterNarrowsToZeroRowsWithoutJoin() {
        // JSON "[]"의 IN도 Java 빈 List와 같은 거짓 상수 술어이며 조인을 만들지 않는다.
        SearchParam param =
                orderedQuery().addColumn("assoc.id", "[]", OpType.IN).build();

        sqlCapture.reset();
        List<Long> ids = nestedAdapter.list(param);

        assertThat(ids).isEmpty();
        assertThat(nestedAdapter.count(param)).isZero();
        sqlCapture.assertNoJoin();
    }

    @Test
    void orCompositionDoesNotDropRowsForOmittedNestedFilter() {
        // OR 결합에서 생략된 중첩 조건이 조인을 만들면, id=1 조건이 맞아도 연관이 없어 탈락한다.
        SearchParam param = orderedQuery()
                .isOr(true)
                .addColumn("id", 1L, OpType.EQUAL)
                .addColumn("assoc.assocName", "", OpType.EQUAL)
                .build();

        sqlCapture.reset();
        List<Long> ids = nestedAdapter.list(param);

        assertThat(ids).containsExactly(1L);
        sqlCapture.assertNoJoin();
    }

    @Test
    void effectiveNestedFilterStillJoinsAndFilters() {
        // 실제 평가되는 필터의 INNER JOIN은 그대로 유지되어야 한다. 연관이 없는 1번 행은 제외된다.
        SearchParam param = orderedQuery()
                .addColumn("assoc.assocName", "matched", OpType.EQUAL)
                .build();

        sqlCapture.reset();
        List<Long> ids = nestedAdapter.list(param);

        assertThat(ids).containsExactly(2L);
        sqlCapture.assertJoin();
    }

    @Test
    void listAndCountAgreeForOmittedAndEffectiveNestedFilters() {
        // 같은 Specification을 공유하는 목록과 COUNT가 생략·평가 조건 모두에서 일치해야 한다.
        SearchParam blankKeyword =
                orderedQuery().addColumn("assoc.assocName", "", OpType.EQUAL).build();
        SearchParam emptyList =
                orderedQuery().addColumn("assoc.id", List.of(), OpType.IN).build();
        SearchParam effective = orderedQuery()
                .addColumn("assoc.assocName", "matched", OpType.EQUAL)
                .build();

        assertThat(nestedAdapter.count(blankKeyword))
                .isEqualTo(nestedAdapter.list(blankKeyword).size());
        assertThat(nestedAdapter.count(emptyList))
                .isEqualTo(nestedAdapter.list(emptyList).size());
        assertThat(nestedAdapter.count(effective))
                .isEqualTo(nestedAdapter.list(effective).size());
        assertThat(nestedAdapter.count(blankKeyword)).isEqualTo(3L);
        assertThat(nestedAdapter.count(emptyList)).isZero();
        assertThat(nestedAdapter.count(effective)).isEqualTo(1L);
    }

    /**
     * 행 식별자 오름차순 정렬을 가진 검색 요청 빌더를 만든다.
     *
     * @return 정렬이 설정된 {@link SearchParam.Builder}
     */
    private static SearchParam.Builder orderedQuery() {
        return SearchParam.builder().addSort("id", SortOrderType.ASC);
    }

    /** 목록·COUNT SQL을 수집하고 JOIN 포함 여부를 판정한다. */
    private static final class SqlCapture implements StatementInspector {
        private final List<String> statements = new ArrayList<>();

        /**
         * 실행되는 SQL을 수집한다.
         *
         * @param sql Hibernate가 실행하려는 SQL
         * @return 변경하지 않은 SQL
         */
        @Override
        public String inspect(String sql) {
            statements.add(sql);
            return sql;
        }

        /** 이전 호출의 SQL을 계측 대상에서 제외한다. */
        private void reset() {
            statements.clear();
        }

        /** 평가되지 않는 필터에서는 조인 절이 없어야 한다. */
        private void assertNoJoin() {
            assertThat(statements).isNotEmpty();
            assertThat(statements).noneMatch(SqlCapture::containsJoin);
        }

        /** 평가되는 필터에서는 조인 절이 있어야 한다. */
        private void assertJoin() {
            assertThat(statements).isNotEmpty();
            assertThat(statements).anyMatch(SqlCapture::containsJoin);
        }

        /**
         * SQL에 JOIN 절이 있는지 확인한다.
         *
         * @param sql 검사할 SQL
         * @return 조인 키워드가 포함되면 {@code true}
         */
        private static boolean containsJoin(String sql) {
            return sql.toLowerCase(Locale.ROOT).contains(" join ");
        }
    }

    /** H2에서 실제 조회를 실행하는 어댑터 대역이다. */
    private static final class NestedAdapter extends AbstractJPAAdapter<Long, NestedRow, Long> {
        private final NestedRepository nestedRepository;

        /**
         * 실제 EntityManager로 Spring Data 저장소를 생성한다.
         *
         * @param entityManager 테스트용 EntityManager
         */
        private NestedAdapter(EntityManager entityManager) {
            super(Long.class, NestedRow.class, entityManager, new ModelMapper(), mock(IdGenerator.class));
            this.nestedRepository = new JpaRepositoryFactory(entityManager).getRepository(NestedRepository.class);
        }

        /**
         * 공개 조회 경로가 사용할 저장소를 반환한다.
         *
         * @return Spring Data 저장소
         */
        @Override
        protected SearchableJpaRepository<NestedRow, Long> getJPARepository() {
            return nestedRepository;
        }

        /**
         * 식별자만 DTO로 변환해 행 존재 여부를 검증한다.
         *
         * @param entity 조회된 엔티티
         * @param isOrigin 원본 여부
         * @return 행 식별자
         */
        @Override
        protected Long convertToDTO(NestedRow entity, boolean isOrigin) {
            return entity.id;
        }
    }

    /** 이 테스트 전용 Spring Data 저장소다. */
    private interface NestedRepository extends SearchableJpaRepository<NestedRow, Long> {}

    /** 선택적 연관을 가진 행 엔티티다. */
    @Entity(name = "NestedJoinTestRow")
    @Table(name = "nested_join_test_row")
    public static class NestedRow {
        @Id
        private Long id;

        private String name;

        @ManyToOne(fetch = FetchType.LAZY, optional = true)
        @JoinColumn(name = "assoc_id")
        private NestedAssoc assoc;

        protected NestedRow() {}

        private NestedRow(long id, String name, NestedAssoc assoc) {
            this.id = id;
            this.name = name;
            this.assoc = assoc;
        }
    }

    /** 행이 선택적으로 참조하는 연관 엔티티다. */
    @Entity(name = "NestedJoinTestAssoc")
    @Table(name = "nested_join_test_assoc")
    public static class NestedAssoc {
        @Id
        private Long id;

        private String assocName;

        protected NestedAssoc() {}

        private NestedAssoc(long id, String assocName) {
            this.id = id;
            this.assocName = assocName;
        }
    }
}
