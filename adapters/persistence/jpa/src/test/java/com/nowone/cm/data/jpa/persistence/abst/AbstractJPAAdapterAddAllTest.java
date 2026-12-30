package com.nowone.cm.data.jpa.persistence.abst;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.entity.AbstractEntity;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.hibernate.Session;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.modelmapper.ModelMapper;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.orm.jpa.persistenceunit.PersistenceManagedTypes;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.TransactionManager;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class AbstractJPAAdapterAddAllTest {

    private static final long OLD_INSERT_TIME = 1L;
    private static final long OLD_UPDATE_TIME = 2L;

    private final EntityManager entityManager = mock(EntityManager.class);
    private final RecordingAdapter recordingAdapter = new RecordingAdapter(entityManager);

    @Test
    void delegatesToAddAndInsertOverridesAndOverwritesAuditTimes() {
        TestDto first = new TestDto("first");
        TestDto second = new TestDto("second");

        recordingAdapter.addAll(List.of(first, second));

        assertThat(recordingAdapter.addCalls).containsExactly(first, second);
        assertThat(recordingAdapter.insertCalls)
                .extracting(entity -> entity.id)
                .containsExactly(first.id(), second.id());
        // 모의 EntityManager는 JPA 콜백을 실행하지 않으므로 단건 경로의 감사 처리만 검증한다.
        for (TestEntity entity : recordingAdapter.insertCalls) {
            verify(entityManager).persist(entity);
            assertThat(entity.getInsertTime()).isGreaterThan(OLD_UPDATE_TIME);
            assertThat(entity.getUpdateTime()).isEqualTo(entity.getInsertTime());
        }
    }

    @Test
    void rejectsInvalidDtoUsingAddOverride() {
        TestDto invalid = new TestDto("");

        // 단건 재정의에서 거부한 입력은 저장 및 배치 종료 처리까지 도달하지 않는다.
        assertThatThrownBy(() -> recordingAdapter.addAll(List.of(invalid)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("id must not be blank");
        assertThat(recordingAdapter.addCalls).containsExactly(invalid);
        assertThat(recordingAdapter.insertCalls).isEmpty();
        verifyNoInteractions(entityManager);
    }

    @Test
    void rejectsNullElementUsingSingleAddContract() {
        TestDto first = new TestDto("first");
        TestDto last = new TestDto("last");

        // 목록에 null이 들어 있으면 단건 검사에서 중단하며 뒤 항목은 처리하지 않는다.
        List<TestDto> dtos = Arrays.asList(first, null, last);
        assertThatThrownBy(() -> recordingAdapter.addAll(dtos))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("dto must not be null");
        assertThat(recordingAdapter.addCalls).containsExactly(first, null);
        assertThat(recordingAdapter.insertCalls).hasSize(1);
        verify(entityManager).persist(recordingAdapter.insertCalls.getFirst());
        verifyNoMoreInteractions(entityManager);
    }

    @Test
    void ignoresNullAndEmptyListsWithoutSideEffects() {
        // 기존 호환 동작: 요소가 없는 입력은 변환, 영속화, flush/clear를 모두 건너뛴다.
        recordingAdapter.addAll(null);
        recordingAdapter.addAll(List.of());

        assertThat(recordingAdapter.addCalls).isEmpty();
        assertThat(recordingAdapter.insertCalls).isEmpty();
        verifyNoInteractions(entityManager);
    }

    @ParameterizedTest
    @CsvSource({"99, 1", "100, 2", "101, 2"})
    void preservesFlushCountsAtChunkBoundariesWithoutClearing(int size, int expectedFlushes) {
        List<TestDto> dtos = new ArrayList<>(size);
        for (int index = 0; index < size; index++) {
            dtos.add(new TestDto(Integer.toString(index)));
        }

        recordingAdapter.addAll(dtos);

        // 100건은 경계 호출 외에 기존 마지막 flush도 실행한다. clear()는 주변 트랜잭션의
        // 관리 엔티티를 분리하므로 호출하지 않는다.
        assertThat(recordingAdapter.addCalls).containsExactlyElementsOf(dtos);
        verify(entityManager, times(size)).persist(any(TestEntity.class));
        verify(entityManager, times(expectedFlushes)).flush();
        verify(entityManager, never()).clear();
        verifyNoMoreInteractions(entityManager);
    }

    private record TestDto(String id) {}

    private static final class TestEntity extends AbstractEntity {

        private final String id;

        private TestEntity(String id) {
            this.id = id;
            setInsertTime(OLD_INSERT_TIME);
            setUpdateTime(OLD_UPDATE_TIME);
        }
    }

    /** 단건 호출 경로를 기록하되 영속화는 실제 상위 어댑터 구현에 맡긴다. */
    private static final class RecordingAdapter extends AbstractJPAAdapter<TestDto, TestEntity, String> {

        private final List<TestDto> addCalls = new ArrayList<>();
        private final List<TestEntity> insertCalls = new ArrayList<>();

        private RecordingAdapter(EntityManager entityManager) {
            super(TestDto.class, TestEntity.class, entityManager, new ModelMapper(), mock(IdGenerator.class));
        }

        @Override
        public TestDto add(TestDto dto) {
            addCalls.add(dto);
            if (dto != null && dto.id().isBlank()) {
                throw new IllegalArgumentException("id must not be blank");
            }
            return super.add(dto);
        }

        @Override
        public TestDto remove(TestDto dto) {
            throw new AssertionError("addAll must not remove DTOs");
        }

        @Override
        protected SearchableJpaRepository<TestEntity, String> getJPARepository() {
            throw new AssertionError("addAll must not access the JPA repository");
        }

        @Override
        protected TestEntity insert(TestEntity entity) {
            insertCalls.add(entity);
            return super.insert(entity);
        }

        @Override
        protected TestEntity convertToEntity(TestDto dto) {
            return new TestEntity(dto.id());
        }

        @Override
        protected TestDto convertToDTO(TestEntity entity) {
            return new TestDto(entity.id);
        }
    }

    @Nested
    class TransactionTests {

        private static final String FAIL_ID = "fail-after-flush";
        private static final String FAILURE_MESSAGE = "batch rejected after first flush";

        private LocalContainerEntityManagerFactoryBean factoryBean;
        private EntityManagerFactory entityManagerFactory;
        private TransactionAdapter transactionAdapter;
        private BatchWriter batchWriter;

        @BeforeEach
        void setUp() {
            // 테스트마다 다른 인메모리 DB를 사용하고 이 픽스처의 엔티티만 등록한다.
            String url = "jdbc:h2:mem:add_all_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
            DriverManagerDataSource dataSource = new DriverManagerDataSource(url, "sa", "");
            dataSource.setDriverClassName("org.h2.Driver");
            factoryBean = new LocalContainerEntityManagerFactoryBean();
            factoryBean.setDataSource(dataSource);
            factoryBean.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            factoryBean.setManagedTypes(PersistenceManagedTypes.of(TransactionRow.class.getName()));
            factoryBean.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop"));
            factoryBean.afterPropertiesSet();
            entityManagerFactory = factoryBean.getObject();

            EntityManager entityManager = SharedEntityManagerCreator.createSharedEntityManager(entityManagerFactory);
            transactionAdapter = new TransactionAdapter(entityManager);
            TransactionManager transactionManager = new JpaTransactionManager(entityManagerFactory);
            AnnotationTransactionAttributeSource attributes = new AnnotationTransactionAttributeSource();
            TransactionInterceptor interceptor = new TransactionInterceptor(transactionManager, attributes);
            ProxyFactory proxyFactory = new ProxyFactory(transactionAdapter);
            proxyFactory.setInterfaces(BatchWriter.class);
            proxyFactory.addAdvice(interceptor);
            batchWriter = (BatchWriter) proxyFactory.getProxy();
        }

        @AfterEach
        void tearDown() {
            if (factoryBean != null) {
                factoryBean.destroy();
            }
        }

        @Test
        void commitsRowsVisibleToFreshEntityManager() {
            // 호출자 트랜잭션 없이 프록시를 통과한 뒤 새 EntityManager로 커밋 결과를 조회한다.
            assertThat(TransactionSynchronizationManager.isActualTransactionActive())
                    .isFalse();
            batchWriter.addAll(List.of(new TestDto("second"), new TestDto("first")));

            assertThat(TransactionSynchronizationManager.isActualTransactionActive())
                    .isFalse();
            assertThat(readCommittedIds()).containsExactly("first", "second");
        }

        @Test
        void rollsBackFirstChunkWhenAddFailsAfterFlush() {
            List<TestDto> dtos = firstChunk();
            dtos.add(new TestDto(FAIL_ID));

            assertThatThrownBy(() -> batchWriter.addAll(dtos))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage(FAILURE_MESSAGE);
            assertThat(transactionAdapter.rowsAtFailure).isEqualTo(100);
            assertThat(readCommittedIds()).isEmpty();
        }

        @Test
        void rollsBackFlushedRowsWhenNullElementIsRejected() {
            List<TestDto> dtos = firstChunk();
            dtos.add(null);

            // null은 프록시나 픽스처가 아니라 실제 단건 add의 검사에서 거부된다.
            assertThatThrownBy(() -> batchWriter.addAll(dtos))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("dto must not be null");
            assertThat(transactionAdapter.rowsAtFailure).isEqualTo(100);
            assertThat(readCommittedIds()).isEmpty();
        }

        private List<String> readCommittedIds() {
            try (EntityManager reader = entityManagerFactory.createEntityManager()) {
                String jpql = "select item.id from AddAllTestRow item order by item.id";
                return reader.createQuery(jpql, String.class).getResultList();
            }
        }

        private static List<TestDto> firstChunk() {
            List<TestDto> dtos = new ArrayList<>(101);
            for (int index = 0; index < 100; index++) {
                dtos.add(new TestDto(Integer.toString(index)));
            }
            return dtos;
        }

        private static final class TransactionAdapter extends AbstractJPAAdapter<TestDto, TransactionRow, String>
                implements BatchWriter {

            private int rowsAtFailure = -1;

            private TransactionAdapter(EntityManager entityManager) {
                super(TestDto.class, TransactionRow.class, entityManager, new ModelMapper(), mock(IdGenerator.class));
            }

            @Override
            public TestDto add(TestDto dto) {
                assertThat(TransactionSynchronizationManager.isActualTransactionActive())
                        .isTrue();
                assertThat(entityManager.isJoinedToTransaction()).isTrue();
                if (dto == null || FAIL_ID.equals(dto.id())) {
                    // JPQL 자동 flush 없이 동일 트랜잭션의 JDBC 연결에서 이미 써진 행을 읽는다.
                    Session session = entityManager.unwrap(Session.class);
                    rowsAtFailure = session.doReturningWork(TransactionAdapter::countRowsOnConnection);
                    if (dto != null) {
                        throw new IllegalStateException(FAILURE_MESSAGE);
                    }
                }
                return super.add(dto);
            }

            @Override
            public TestDto remove(TestDto dto) {
                throw new AssertionError("addAll must not remove DTOs");
            }

            @Override
            protected SearchableJpaRepository<TransactionRow, String> getJPARepository() {
                throw new AssertionError("addAll must not access the JPA repository");
            }

            @Override
            protected TransactionRow convertToEntity(TestDto dto) {
                return new TransactionRow(dto.id());
            }

            @Override
            protected TestDto convertToDTO(TransactionRow row) {
                return new TestDto(row.id);
            }

            private static int countRowsOnConnection(Connection connection) throws SQLException {
                String sql = "select count(*) from add_all_test_row";
                try (PreparedStatement statement = connection.prepareStatement(sql);
                        ResultSet rows = statement.executeQuery()) {
                    if (!rows.next()) {
                        throw new AssertionError("COUNT must return a row");
                    }
                    return rows.getInt(1);
                }
            }
        }
    }

    private interface BatchWriter {

        /** Spring 프록시를 통해 실제 어댑터의 공개 일괄 등록 메서드를 호출한다. */
        void addAll(List<TestDto> dtos);
    }

    @Entity(name = "AddAllTestRow")
    @Table(name = "add_all_test_row")
    public static class TransactionRow {

        @Id
        private String id;

        protected TransactionRow() {}

        private TransactionRow(String id) {
            this.id = id;
        }
    }
}
