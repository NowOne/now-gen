package com.nowone.cms.persistence.jpa;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.UUID;
import java.util.function.Function;
import org.hibernate.cfg.Configuration;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;

/**
 * CMS 영속성 테스트가 사용하는 H2 + Hibernate 테스트 기반.
 *
 * <p>저장소에는 공용 JPA 테스트 헬퍼가 없고 {@code @DataJpaTest} 선례도 없다.
 * 유일한 H2 선례인 {@code CmsMenuAccessTest}와 같은 방식으로 Hibernate {@link Configuration} 으로
 * 인메모리 스키마를 만들고 세션 팩토리를 직접 연다.</p>
 *
 * <p>운영 DB나 운영 스키마에는 연결하지 않는다. H2의 잠금·제약 동작이 운영 DB와 동일하다고
 * 단정하지 않는다.</p>
 */
public final class CmsJpaTestSupport implements AutoCloseable {

    private final String jdbcUrl;

    private final EntityManagerFactory entityManagerFactory;

    private CmsJpaTestSupport(String jdbcUrl, EntityManagerFactory entityManagerFactory) {
        this.jdbcUrl = jdbcUrl;
        this.entityManagerFactory = entityManagerFactory;
    }

    /**
     * 지정한 엔티티 클래스를 포함하는 H2 인메모리 스키마를 만든다.
     *
     * @param entityClasses 스키마에 포함할 엔티티 클래스
     * @return 준비된 테스트 기반
     */
    public static CmsJpaTestSupport create(Class<?>... entityClasses) {
        String jdbcUrl = "jdbc:h2:mem:cms_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";

        Configuration configuration = new Configuration()
                .setProperty("hibernate.connection.url", jdbcUrl)
                .setProperty("hibernate.connection.username", "sa")
                .setProperty("hibernate.connection.password", "")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop");

        for (Class<?> entityClass : entityClasses) {
            configuration.addAnnotatedClass(entityClass);
        }

        return new CmsJpaTestSupport(jdbcUrl, configuration.buildSessionFactory());
    }

    /**
     * 테스트 스키마에 대한 JDBC 연결을 연다.
     *
     * @return 새 JDBC 연결
     * @throws SQLException 연결을 열 수 없는 경우
     */
    public Connection openConnection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl, "sa", "");
    }

    /**
     * 세션 팩토리에서 엔티티 매니저를 새로 연다.
     *
     * @return 새 엔티티 매니저
     */
    public EntityManager openEntityManager() {
        return entityManagerFactory.createEntityManager();
    }

    /**
     * 지정한 엔티티 매니저에 묶인 Spring Data 리포지토리를 만든다.
     *
     * <p>Spring 컨텍스트 없이 리포지토리 인터페이스의 파생 쿼리와 {@code @Lock} 선언을 그대로
     * 실행하기 위해 사용한다. 트랜잭션은 호출자가 엔티티 매니저로 직접 관리한다.</p>
     *
     * @param entityManager 리포지토리에 사용할 엔티티 매니저
     * @param repositoryInterface 리포지토리 인터페이스
     * @param <R> 리포지토리 타입
     * @return 생성된 리포지토리
     */
    public <R> R createRepository(EntityManager entityManager, Class<R> repositoryInterface) {
        JpaRepositoryFactory repositoryFactory = new JpaRepositoryFactory(entityManager);

        return repositoryFactory.getRepository(repositoryInterface);
    }

    /**
     * 트랜잭션 안에서 작업을 수행하고 커밋한다.
     *
     * <p>작업이 예외를 던지면 롤백하고 예외를 그대로 다시 던진다.</p>
     *
     * @param work 트랜잭션 안에서 수행할 작업
     * @param <R> 작업 결과 타입
     * @return 작업 결과
     */
    public <R> R inTransaction(Function<EntityManager, R> work) {
        EntityManager entityManager = openEntityManager();
        try {
            entityManager.getTransaction().begin();
            R result = work.apply(entityManager);
            entityManager.getTransaction().commit();
            return result;
        } catch (RuntimeException e) {
            if (entityManager.getTransaction().isActive()) {
                entityManager.getTransaction().rollback();
            }
            throw e;
        } finally {
            entityManager.close();
        }
    }

    /**
     * 세션 팩토리를 닫고 인메모리 스키마를 정리한다.
     */
    @Override
    public void close() {
        entityManagerFactory.close();
    }
}
