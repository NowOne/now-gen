package com.nowone.cm.data.jpa.persistence.abst;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.data.search.SearchParam;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.modelmapper.ModelMapper;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.orm.jpa.persistenceunit.PersistenceManagedTypes;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.TransactionManager;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionInterceptor;

/**
 * {@code addAll}과 {@code updateNativeQuery}가 주변 트랜잭션의 영속성 컨텍스트를 보존하는지 검증한다.
 *
 * <p>이 테스트는 모의 객체 대신 실제 H2와 Spring의 공유 {@link EntityManager} 프록시,
 * {@link JpaTransactionManager}, {@link TransactionInterceptor}를 사용한다. 어댑터가 주입받는
 * {@code EntityManager}가 트랜잭션에 바인딩된 공유 프록시이므로, 어댑터 내부의 {@code clear()}
 * 호출은 어댑터 자신뿐 아니라 주변 트랜잭션이 관리하는 엔티티까지 분리한다. 이 파일은 그 경계를
 * 실제 트랜잭션·커밋·롤백으로 확인한다.</p>
 */
class JpaPersistenceContextContractTest {

    /** 배치 중간 실패를 유도하는 식별자다. */
    private static final String FAIL_ID = "fail-after-flush";

    /** 실패 시 던지는 예외 메시지다. */
    private static final String FAILURE_MESSAGE = "batch rejected after flush";

    private LocalContainerEntityManagerFactoryBean factoryBean;
    private EntityManagerFactory entityManagerFactory;
    private ContractWriter contractWriter;

    /**
     * 테스트마다 독립된 인메모리 H2와 공유 EntityManager 기반 트랜잭션 프록시를 준비한다.
     *
     * <p>DB URL에 임의 값을 붙여 테스트 간 데이터가 섞이지 않게 하고, 이 테스트 전용 엔티티만
     * 영속성 단위에 등록한다. 공유 EntityManager는 트랜잭션 밖에서 호출되면 예외가 나므로
     * 모든 작업은 {@link ContractWriter} 프록시를 통해 트랜잭션 안에서 수행한다.</p>
     */
    @BeforeEach
    void setUp() {
        String url = "jdbc:h2:mem:jpa_contract_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
        DriverManagerDataSource dataSource = new DriverManagerDataSource(url, "sa", "");
        dataSource.setDriverClassName("org.h2.Driver");

        factoryBean = new LocalContainerEntityManagerFactoryBean();
        factoryBean.setDataSource(dataSource);
        factoryBean.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
        factoryBean.setManagedTypes(
                PersistenceManagedTypes.of(ContractRow.class.getName(), TrackedRow.class.getName()));
        factoryBean.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop"));
        factoryBean.afterPropertiesSet();
        entityManagerFactory = factoryBean.getObject();

        EntityManager entityManager = SharedEntityManagerCreator.createSharedEntityManager(entityManagerFactory);
        ContractAdapter contractAdapter = new ContractAdapter(entityManager);
        TransactionManager transactionManager = new JpaTransactionManager(entityManagerFactory);
        AnnotationTransactionAttributeSource attributes = new AnnotationTransactionAttributeSource();
        TransactionInterceptor interceptor = new TransactionInterceptor(transactionManager, attributes);

        ProxyFactory proxyFactory = new ProxyFactory(new ContractFacade(entityManager, contractAdapter));
        proxyFactory.setInterfaces(ContractWriter.class);
        proxyFactory.addAdvice(interceptor);
        contractWriter = (ContractWriter) proxyFactory.getProxy();
    }

    /**
     * 테스트가 만든 EntityManagerFactory를 정리해 인메모리 DB와 공유 EntityManager를 함께 닫는다.
     */
    @AfterEach
    void tearDown() {
        if (factoryBean != null) {
            factoryBean.destroy();
        }
    }

    /**
     * {@code addAll} 이후에 수정한 무관한 관리 엔티티가 분리되지 않고 커밋에 반영되는지 검증한다.
     *
     * <p>{@code addAll}이 영속성 컨텍스트를 {@code clear()}하면, 호출 전에 조회해 관리 중이던
     * {@link TrackedRow}가 분리되어 {@code addAll} 이후의 setter 변경이 조용히 사라진다.
     * 수정이 커밋에 반영되면 엔티티가 계속 추적되었다는 증거다.</p>
     */
    @Test
    void keepsUnrelatedManagedEntityTrackedAndPersistedAfterAddAll() {
        contractWriter.seedTracked("tracked-1", "before");

        contractWriter.addAllAndMutateTracked(rows(3), "tracked-1", "after");

        assertThat(countContractRows()).isEqualTo(3);
        assertThat(readTrackedValue("tracked-1")).isEqualTo("after");
    }

    /**
     * 청크 경계(99·100·101·199·200건)에서 입력 건수만큼 정확히 커밋되는지 검증한다.
     *
     * <p>100건 경계에서는 경계 flush와 마지막 flush가 각각 실행되지만, 행 수는 입력 수와
     * 같아야 한다. {@code clear()} 제거가 배치 INSERT 정확성에 영향을 주지 않음을 확인한다.</p>
     *
     * @param size 입력 행 수
     */
    @ParameterizedTest
    @ValueSource(ints = {99, 100, 101, 199, 200})
    void persistsExactRowCountsAtChunkBoundaries(int size) {
        contractWriter.addAllRows(rows(size));

        assertThat(countContractRows()).isEqualTo(size);
    }

    /**
     * 첫 청크가 flush된 뒤 배치가 실패하면 배치 행과 무관 엔티티 변경이 함께 롤백되는지 검증한다.
     *
     * <p>100건 경계 flush로 배치 행과 {@link TrackedRow}의 변경이 이미 JDBC 연결에 쓰인 뒤
     * 101번째에서 예외가 발생한다. 트랜잭션 롤백이 두 변경을 모두 되돌려야 하며, 무관 엔티티가
     * 이전 커밋 값으로 남아야 한다.</p>
     */
    @Test
    void rollsBackBatchRowsAndUnrelatedEntityChangeOnMidBatchFailure() {
        contractWriter.seedTracked("tracked-1", "before");
        List<ContractDto> dtos = rows(100);
        dtos.add(new ContractDto(FAIL_ID, "fail"));

        assertThatThrownBy(() -> contractWriter.mutateTrackedThenAddAllWithFailure(dtos, "tracked-1", "after"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage(FAILURE_MESSAGE);

        assertThat(countContractRows()).isZero();
        assertThat(readTrackedValue("tracked-1")).isEqualTo("before");
    }

    /**
     * 네이티브 문장 실행 전에 관리 엔티티의 대기 변경이 flush되는지 검증한다.
     *
     * <p>관리 엔티티를 {@code pending}으로 수정한 뒤 네이티브 SQL이 DB의 현재 값을 읽어
     * 접미사를 붙인다. 선행 flush가 없으면 네이티브 문장은 이전 커밋 값({@code before})을
     * 사용하고, 이후 커밋의 변경 감지가 네이티브 결과를 덮어써 {@code pending}만 남는다.
     * 커밋 결과가 {@code pending-native}이면 네이티브 실행 전에 {@code pending}이 DB에
     * 기록되었다는 증거다.</p>
     */
    @Test
    void flushesPendingManagedChangeBeforeNativeStatement() {
        contractWriter.seedTracked("tracked-1", "before");

        int updated = contractWriter.mutateTrackedThenNativeConcat("tracked-1", "-native");

        assertThat(updated).isEqualTo(1);
        assertThat(readTrackedValue("tracked-1")).isEqualTo("pending-native");
    }

    /**
     * 네이티브 쓰기 이후에도 무관한 관리 엔티티가 추적되어 후속 변경이 커밋되는지 검증한다.
     *
     * <p>{@code updateNativeQuery}가 {@code clear()}를 호출하면 네이티브 쓰기 전에 조회한
     * {@link TrackedRow}가 분리되어 이후 setter 변경이 사라진다. 커밋 값이 {@code after}이면
     * 네이티브 쓰기 이후에도 엔티티가 관리 상태로 남았다는 증거다.</p>
     */
    @Test
    void keepsUnrelatedManagedEntityTrackedAfterNativeWrite() {
        contractWriter.seedTracked("tracked-1", "before");
        contractWriter.seedContract("row-1", "before");

        int updated = contractWriter.nativeUpdateThenMutateTracked("row-1", "tracked-1", "after");

        assertThat(updated).isEqualTo(1);
        assertThat(readTrackedValue("tracked-1")).isEqualTo("after");
        assertThat(readContractValue("row-1")).isEqualTo("native");
    }

    /**
     * 네이티브 벌크 UPDATE 직후 같은 트랜잭션의 재조회가 §2.1에 문서화된 오래된 값을 반환하고,
     * {@code refresh} 후에는 갱신된 값이 보이는지 검증한다.
     *
     * <p>엔티티를 먼저 조회해 1차 캐시에 올린 뒤 네이티브 UPDATE로 DB만 갱신한다. 일반
     * {@code find}는 1차 캐시의 갱신 전 값을 반환하고, {@code entityManager.refresh}는 DB에서
     * 다시 읽어 갱신 후 값을 반환해야 한다. 이 동작이 결정적이지 않거나 계약과 다르면 단언을
     * 약화하지 않고 중단한다.</p>
     */
    @Test
    void assertsDocumentedStaleReReadAfterNativeBulkUpdate() {
        contractWriter.seedContract("row-1", "before");

        StaleReadResult result = contractWriter.nativeUpdateThenRead("row-1", "native");

        assertThat(result.updated()).isEqualTo(1);
        assertThat(result.afterNativeFind()).isEqualTo("before");
        assertThat(result.afterRefresh()).isEqualTo("native");
        assertThat(readContractValue("row-1")).isEqualTo("native");
    }

    /**
     * 읽기 경로(list·단건 조회·getFirst)가 영속성 컨텍스트를 clear하지 않는지 검증한다.
     *
     * <p>관리 엔티티를 조회한 뒤 세 읽기 경로를 모두 수행하고 setter로 수정한다. 읽기 경로가
     * {@code clear()}를 호출하면 엔티티가 분리되어 변경이 사라진다. 커밋 값이 {@code after}이면
     * 읽기 경로가 관리 상태를 보존했다는 증거다.</p>
     */
    @Test
    void doesNotClearPersistenceContextOnReadPaths() {
        contractWriter.seedTracked("tracked-1", "before");
        contractWriter.seedContract("row-1", "before");

        contractWriter.readPathsThenMutateTracked("row-1", "tracked-1", "after");

        assertThat(readTrackedValue("tracked-1")).isEqualTo("after");
    }

    /**
     * 지정한 건수만큼 배치 등록용 DTO를 만든다.
     *
     * @param size 생성할 DTO 수
     * @return 순서가 보장된 DTO 목록
     */
    private static List<ContractDto> rows(int size) {
        List<ContractDto> dtos = new ArrayList<>(size);
        for (int index = 0; index < size; index++) {
            dtos.add(new ContractDto("row-" + index, "value-" + index));
        }
        return dtos;
    }

    /**
     * 새 EntityManager로 커밋된 배치 행 수를 조회한다.
     *
     * <p>트랜잭션 밖의 새 EntityManager를 사용해 1차 캐시가 아닌 실제 커밋 결과를 확인한다.</p>
     *
     * @return 커밋된 배치 행 수
     */
    private long countContractRows() {
        try (EntityManager reader = entityManagerFactory.createEntityManager()) {
            return reader.createQuery("select count(r) from JpaContractRow r", Long.class)
                    .getSingleResult();
        }
    }

    /**
     * 새 EntityManager로 추적 엔티티의 커밋된 값을 조회한다.
     *
     * @param id 추적 엔티티 식별자
     * @return 커밋된 값, 행이 없으면 {@code null}
     */
    private String readTrackedValue(String id) {
        try (EntityManager reader = entityManagerFactory.createEntityManager()) {
            TrackedRow row = reader.find(TrackedRow.class, id);
            return row == null ? null : row.getValue();
        }
    }

    /**
     * 새 EntityManager로 계약 행 엔티티의 커밋된 값을 조회한다.
     *
     * @param id 계약 행 식별자
     * @return 커밋된 값, 행이 없으면 {@code null}
     */
    private String readContractValue(String id) {
        try (EntityManager reader = entityManagerFactory.createEntityManager()) {
            ContractRow row = reader.find(ContractRow.class, id);
            return row == null ? null : row.getValue();
        }
    }

    /**
     * 트랜잭션 경계를 제공하는 테스트 전용 인터페이스다.
     *
     * <p>Spring AOP 프록시가 이 인터페이스의 구현 메서드에 선언된 {@code @Transactional}을
     * 적용하도록 한다.</p>
     */
    private interface ContractWriter {

        /**
         * 추적 대상 엔티티를 별도 트랜잭션으로 커밋해 둔다.
         *
         * @param id 식별자
         * @param value 초기 값
         */
        void seedTracked(String id, String value);

        /**
         * 배치를 등록한 뒤 무관한 관리 엔티티를 수정한다.
         *
         * @param dtos 등록할 DTO 목록
         * @param trackedId 수정할 추적 엔티티 식별자
         * @param newValue 수정할 값
         */
        void addAllAndMutateTracked(List<ContractDto> dtos, String trackedId, String newValue);

        /**
         * 배치만 등록한다.
         *
         * @param dtos 등록할 DTO 목록
         */
        void addAllRows(List<ContractDto> dtos);

        /**
         * 무관한 관리 엔티티를 먼저 수정한 뒤 배치 등록을 실패시킨다.
         *
         * @param dtos 등록할 DTO 목록(중간에 실패 식별자 포함)
         * @param trackedId 수정할 추적 엔티티 식별자
         * @param newValue 수정할 값
         */
        void mutateTrackedThenAddAllWithFailure(List<ContractDto> dtos, String trackedId, String newValue);

        /**
         * 계약 행 엔티티를 별도 트랜잭션으로 커밋해 둔다.
         *
         * @param id 식별자
         * @param value 초기 값
         */
        void seedContract(String id, String value);

        /**
         * 관리 엔티티를 수정한 뒤 네이티브 SQL로 현재 DB 값에 접미사를 붙인다.
         *
         * @param trackedId 수정할 추적 엔티티 식별자
         * @param suffix 네이티브 SQL이 덧붙일 접미사
         * @return 네이티브 UPDATE 영향 행 수
         */
        int mutateTrackedThenNativeConcat(String trackedId, String suffix);

        /**
         * 네이티브 쓰기 전에 관리 엔티티를 조회하고, 쓰기 후 setter로 수정한다.
         *
         * @param contractId 네이티브 UPDATE 대상 계약 행 식별자
         * @param trackedId 추적 엔티티 식별자
         * @param newValue 네이티브 쓰기 이후 적용할 값
         * @return 네이티브 UPDATE 영향 행 수
         */
        int nativeUpdateThenMutateTracked(String contractId, String trackedId, String newValue);

        /**
         * 네이티브 벌크 UPDATE 후 일반 재조회와 {@code refresh} 결과를 반환한다.
         *
         * @param contractId 갱신할 계약 행 식별자
         * @param newValue 네이티브 UPDATE가 기록할 값
         * @return 재조회 결과
         */
        StaleReadResult nativeUpdateThenRead(String contractId, String newValue);

        /**
         * list·단건 조회·getFirst를 수행한 뒤 관리 엔티티를 수정한다.
         *
         * @param contractId 조회할 계약 행 식별자
         * @param trackedId 수정할 추적 엔티티 식별자
         * @param newValue 수정할 값
         */
        void readPathsThenMutateTracked(String contractId, String trackedId, String newValue);
    }

    /**
     * 실제 트랜잭션 안에서 어댑터와 공유 EntityManager를 사용하는 파사드다.
     *
     * <p>모든 메서드는 선언적 {@code @Transactional}로 실행되며, 예외 발생 시 기본 롤백 규칙을
     * 따른다. 파사드와 어댑터가 같은 공유 EntityManager 프록시를 사용하므로 하나의 트랜잭션에
     * 바인딩된 동일 영속성 컨텍스트를 공유한다.</p>
     */
    private static final class ContractFacade implements ContractWriter {

        private final EntityManager entityManager;
        private final ContractAdapter contractAdapter;

        /**
         * 테스트 파사드를 만든다.
         *
         * @param entityManager 트랜잭션 바인딩 공유 EntityManager
         * @param contractAdapter 실제 배치 등록을 수행할 어댑터
         */
        private ContractFacade(EntityManager entityManager, ContractAdapter contractAdapter) {
            this.entityManager = entityManager;
            this.contractAdapter = contractAdapter;
        }

        @Override
        @Transactional
        public void seedTracked(String id, String value) {
            entityManager.persist(new TrackedRow(id, value));
        }

        @Override
        @Transactional
        public void addAllAndMutateTracked(List<ContractDto> dtos, String trackedId, String newValue) {
            TrackedRow trackedRow = entityManager.find(TrackedRow.class, trackedId);
            contractAdapter.addAll(dtos);
            // addAll이 clear()를 호출하면 이 변경은 분리된 엔티티에 적용되어 커밋에 반영되지 않는다.
            trackedRow.setValue(newValue);
        }

        @Override
        @Transactional
        public void addAllRows(List<ContractDto> dtos) {
            contractAdapter.addAll(dtos);
        }

        @Override
        @Transactional
        public void mutateTrackedThenAddAllWithFailure(List<ContractDto> dtos, String trackedId, String newValue) {
            TrackedRow trackedRow = entityManager.find(TrackedRow.class, trackedId);
            trackedRow.setValue(newValue);
            // 100건 경계 flush 뒤 101번째에서 예외가 발생해 배치 행과 이 변경이 함께 롤백된다.
            contractAdapter.addAll(dtos);
        }

        @Override
        @Transactional
        public void seedContract(String id, String value) {
            entityManager.persist(new ContractRow(id, value));
        }

        @Override
        @Transactional
        public int mutateTrackedThenNativeConcat(String trackedId, String suffix) {
            TrackedRow trackedRow = entityManager.find(TrackedRow.class, trackedId);
            trackedRow.setValue("pending");
            // updateNativeQuery의 선행 flush가 없으면 네이티브 문장은 DB의 이전 값을 읽는다.
            return contractAdapter.runNativeUpdate(
                    "update jpa_contract_tracked_row set stored_value = stored_value || :suffix where id = :id",
                    Map.of("suffix", suffix, "id", trackedId));
        }

        @Override
        @Transactional
        public int nativeUpdateThenMutateTracked(String contractId, String trackedId, String newValue) {
            // 네이티브 쓰기 전에 조회해 관리 상태로 만든다.
            TrackedRow trackedRow = entityManager.find(TrackedRow.class, trackedId);
            int updated = contractAdapter.runNativeUpdate(
                    "update jpa_contract_row set stored_value = :value where id = :id",
                    Map.of("value", "native", "id", contractId));
            // updateNativeQuery가 clear()를 호출하면 이 변경은 분리된 엔티티에 적용되어 사라진다.
            trackedRow.setValue(newValue);
            return updated;
        }

        @Override
        @Transactional
        public StaleReadResult nativeUpdateThenRead(String contractId, String newValue) {
            // 1차 캐시에 갱신 전 값을 올린 뒤 DB만 네이티브로 갱신한다.
            ContractRow row = entityManager.find(ContractRow.class, contractId);
            int updated = contractAdapter.runNativeUpdate(
                    "update jpa_contract_row set stored_value = :value where id = :id",
                    Map.of("value", newValue, "id", contractId));
            String afterNativeFind =
                    entityManager.find(ContractRow.class, contractId).getValue();
            entityManager.refresh(row);
            return new StaleReadResult(updated, afterNativeFind, row.getValue());
        }

        @Override
        @Transactional
        public void readPathsThenMutateTracked(String contractId, String trackedId, String newValue) {
            TrackedRow trackedRow = entityManager.find(TrackedRow.class, trackedId);
            if (contractAdapter.get(contractId) == null) {
                throw new AssertionError("단건 조회가 계약 행을 반환해야 한다");
            }
            if (contractAdapter.list(new SearchParam()).isEmpty()) {
                throw new AssertionError("목록 조회가 계약 행을 반환해야 한다");
            }
            if (contractAdapter.getFirst(new SearchParam()) == null) {
                throw new AssertionError("getFirst가 계약 행을 반환해야 한다");
            }
            // 읽기 경로 중 하나라도 clear()를 호출하면 이 변경이 사라진다.
            trackedRow.setValue(newValue);
        }
    }

    /**
     * 실제 배치 등록을 수행하는 테스트 전용 어댑터다.
     *
     * <p>{@code addAll}이 단건 {@code add}에 위임한다는 계약을 유지하기 위해 {@code add}만
     * 재정의하고, 실패 식별자에서 예외를 던진다. 저장소는 사용하지 않으므로 접근 시 실패한다.</p>
     */
    private static final class ContractAdapter extends AbstractJPAAdapter<ContractDto, ContractRow, String> {

        private SearchableJpaRepository<ContractRow, String> contractRepository;

        /**
         * 테스트 어댑터를 만든다.
         *
         * @param entityManager 트랜잭션 바인딩 공유 EntityManager
         */
        private ContractAdapter(EntityManager entityManager) {
            super(ContractDto.class, ContractRow.class, entityManager, new ModelMapper(), mock(IdGenerator.class));
        }

        @Override
        public ContractDto add(ContractDto dto) {
            if (FAIL_ID.equals(dto.id())) {
                throw new IllegalStateException(FAILURE_MESSAGE);
            }
            return super.add(dto);
        }

        @Override
        public ContractDto remove(ContractDto dto) {
            throw new AssertionError("addAll must not remove DTOs");
        }

        @Override
        protected SearchableJpaRepository<ContractRow, String> getJPARepository() {
            if (contractRepository == null) {
                // 읽기 경로 테스트에서 실제 Spring Data 저장소가 필요하므로 트랜잭션 안에서 지연 생성한다.
                contractRepository = new JpaRepositoryFactory(entityManager).getRepository(ContractRepository.class);
            }
            return contractRepository;
        }

        /**
         * 테스트에서만 {@code protected updateNativeQuery}를 노출한다.
         *
         * <p>운영 코드의 시그니처는 바꾸지 않는다.</p>
         *
         * @param query 네이티브 SQL
         * @param params 바인딩 파라미터
         * @return 영향 행 수
         */
        private int runNativeUpdate(String query, Map<String, Object> params) {
            return updateNativeQuery(query, params);
        }

        @Override
        protected ContractRow convertToEntity(ContractDto dto) {
            return new ContractRow(dto.id(), dto.value());
        }

        @Override
        protected ContractDto convertToDTO(ContractRow entity) {
            return new ContractDto(entity.getId(), entity.getValue());
        }

        @Override
        protected ContractDto convertToDTO(ContractRow entity, boolean isOrigin) {
            return new ContractDto(entity.getId(), entity.getValue());
        }
    }

    /** 읽기 경로가 사용할 이 테스트 전용 Spring Data 저장소다. */
    private interface ContractRepository extends SearchableJpaRepository<ContractRow, String> {}

    /** 배치 등록 검증에 사용하는 DTO다. */
    private record ContractDto(String id, String value) {}

    /**
     * 네이티브 벌크 UPDATE 직후 재조회 결과를 담는다.
     *
     * @param updated 네이티브 UPDATE 영향 행 수
     * @param afterNativeFind 네이티브 UPDATE 후 일반 재조회 값
     * @param afterRefresh {@code refresh} 후 값
     */
    private record StaleReadResult(int updated, String afterNativeFind, String afterRefresh) {}

    /** 배치 등록 대상 행 엔티티다. */
    @Entity(name = "JpaContractRow")
    @Table(name = "jpa_contract_row")
    public static class ContractRow {

        @Id
        private String id;

        @Column(name = "stored_value")
        private String value;

        protected ContractRow() {}

        private ContractRow(String id, String value) {
            this.id = id;
            this.value = value;
        }

        /**
         * 식별자를 반환한다.
         *
         * @return 식별자
         */
        public String getId() {
            return id;
        }

        /**
         * 값을 반환한다.
         *
         * @return 값
         */
        public String getValue() {
            return value;
        }
    }

    /** 배치와 무관하게 관리 상태를 유지해야 하는 엔티티다. */
    @Entity(name = "JpaContractTrackedRow")
    @Table(name = "jpa_contract_tracked_row")
    public static class TrackedRow {

        @Id
        private String id;

        @Column(name = "stored_value")
        private String value;

        protected TrackedRow() {}

        private TrackedRow(String id, String value) {
            this.id = id;
            this.value = value;
        }

        /**
         * 값을 반환한다.
         *
         * @return 값
         */
        public String getValue() {
            return value;
        }

        /**
         * 값을 변경한다. 관리 상태라면 커밋 시 변경 감지로 반영된다.
         *
         * @param value 새 값
         */
        public void setValue(String value) {
            this.value = value;
        }
    }
}
