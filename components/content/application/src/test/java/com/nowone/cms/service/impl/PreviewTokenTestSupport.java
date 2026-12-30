package com.nowone.cms.service.impl;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cms.persistence.jpa.CmsContentJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsContentRevisionJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsPreviewTokenJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsRouteJPAdapterRepository;
import com.nowone.cms.persistence.jpa.entity.CmsContentEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentRevisionEntity;
import com.nowone.cms.persistence.jpa.entity.CmsPreviewTokenEntity;
import com.nowone.cms.persistence.jpa.entity.CmsRouteEntity;
import com.nowone.cms.persistence.jpa.repository.CmsContentJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsContentRevisionJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsPreviewTokenJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsRouteJPARepository;
import com.nowone.cms.service.CmsContentService;
import com.nowone.cms.service.CmsPreviewTokenService;
import com.nowone.cms.service.CmsRouteService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.util.UUID;
import org.hibernate.cfg.Configuration;
import org.modelmapper.ModelMapper;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;

/**
 * 미리보기 토큰 통합 테스트가 공유하는 실제 H2·JPA·Spring 선언적 트랜잭션 구성이다.
 *
 * <p>단일 스키마의 인메모리 DB다. 운영 DB 의 잠금·격리 동작과 동일함을 의미하지 않는다.</p>
 */
final class PreviewTokenTestSupport implements AutoCloseable {

    private final EntityManagerFactory entityManagerFactory;

    /** 단일 스키마 테스트 전용 DB를 생성한다. */
    PreviewTokenTestSupport() {
        entityManagerFactory = new Configuration()
                .setProperty(
                        "hibernate.connection.url",
                        "jdbc:h2:mem:preview_token_" + UUID.randomUUID() + ";LOCK_TIMEOUT=20000")
                .setProperty("hibernate.connection.username", "sa")
                .setProperty("hibernate.connection.password", "")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop")
                .addAnnotatedClass(CmsPreviewTokenEntity.class)
                .addAnnotatedClass(CmsRouteEntity.class)
                .addAnnotatedClass(CmsContentEntity.class)
                .addAnnotatedClass(CmsContentRevisionEntity.class)
                .buildSessionFactory();
    }

    /** 실제 저장소·서비스를 선언적 트랜잭션 프록시로 조립한다. */
    CmsPreviewTokenService service() {
        EntityManager entityManager = SharedEntityManagerCreator.createSharedEntityManager(entityManagerFactory);
        JpaRepositoryFactory factory = new JpaRepositoryFactory(entityManager);
        IdGenerator idGenerator = () -> UUID.randomUUID().toString();
        ModelMapper modelMapper = new ModelMapper();

        CmsPreviewTokenJPAdapterRepository tokenRepository = new CmsPreviewTokenJPAdapterRepository(
                factory.getRepository(CmsPreviewTokenJPARepository.class), entityManager, modelMapper, idGenerator);
        CmsRouteJPAdapterRepository routeRepository = new CmsRouteJPAdapterRepository(
                factory.getRepository(CmsRouteJPARepository.class), entityManager, modelMapper, idGenerator);
        CmsContentJPAdapterRepository contentRepository = new CmsContentJPAdapterRepository(
                factory.getRepository(CmsContentJPARepository.class), entityManager, modelMapper, idGenerator);
        CmsContentRevisionJPAdapterRepository contentRevisionRepository = new CmsContentRevisionJPAdapterRepository(
                factory.getRepository(CmsContentRevisionJPARepository.class), entityManager, modelMapper, idGenerator);

        CmsRouteService routeService = new DefaultCmsRouteService(
                idGenerator,
                routeRepository,
                contentRepository,
                mock(CmsContentService.class),
                mock(EventPublisher.class));

        @SuppressWarnings("unchecked")
        ObjectProvider<CmsPreviewTokenWriter> provider = mock(ObjectProvider.class);
        DefaultCmsPreviewTokenService target = new DefaultCmsPreviewTokenService(
                idGenerator,
                tokenRepository,
                mock(EventPublisher.class),
                routeService,
                contentRepository,
                contentRevisionRepository,
                provider);

        ProxyFactory proxyFactory = new ProxyFactory(target);
        // 인터페이스 프록시에서도 저장 트랜잭션이 독립적으로 동작해야 한다.
        proxyFactory.setProxyTargetClass(false);
        TransactionInterceptor transactionInterceptor = new TransactionInterceptor();
        transactionInterceptor.setTransactionManager(new JpaTransactionManager(entityManagerFactory));
        transactionInterceptor.setTransactionAttributeSource(new AnnotationTransactionAttributeSource());
        proxyFactory.addAdvice(transactionInterceptor);
        CmsPreviewTokenService proxy = (CmsPreviewTokenService) proxyFactory.getProxy();

        // 자기 참조는 프록시를 반환해야 저장 트랜잭션이 적용된다.
        when(provider.getObject()).thenReturn(target);
        when(provider.getObject()).thenAnswer(invocation -> proxy);

        return proxy;
    }

    /** 트랜잭션 안에서 작업을 수행하고 커밋한다. */
    void transaction(java.util.function.Function<EntityManager, ?> work) {
        inTransaction(work);
    }

    /** 트랜잭션 안에서 작업을 수행하고 결과를 반환한다. */
    <R> R inTransaction(java.util.function.Function<EntityManager, R> work) {
        EntityManager entityManager = entityManagerFactory.createEntityManager();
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

    /** 만료 시각·상태를 지정해 토큰 행을 직접 저장한다. */
    String insertToken(String token, Long expireTime, String itemStatus) {
        return inTransaction(entityManager -> {
            CmsPreviewTokenEntity entity = new CmsPreviewTokenEntity();
            entity.setOid("token-" + UUID.randomUUID());
            entity.setCntOid("cnt-1");
            entity.setCntLocale("ko-kr");
            entity.setCntPath("/news/private");
            entity.setTokenHash(com.nowone.cms.cmm.util.CmsPreviewTokenHash.hash(token));
            entity.setExpireTime(expireTime);
            entity.setItemStatus(itemStatus);
            entityManager.persist(entity);
            return entity.getOid();
        });
    }

    /** 저장된 토큰 행의 식별자를 첫 행 기준으로 돌려준다. */
    String oid() {
        return inTransaction(entityManager ->
                entityManager
                        .createQuery("select p.oid from CmsPreviewTokenEntity p", String.class)
                        .getResultList()
                        .stream()
                        .findFirst()
                        .orElse(null));
    }

    /** 해시로 토큰 행의 식별자를 찾는다. */
    String oidOf(String tokenHash) {
        return inTransaction(entityManager -> entityManager
                .createQuery("select p.oid from CmsPreviewTokenEntity p where p.tokenHash = :tokenHash", String.class)
                .setParameter("tokenHash", tokenHash)
                .getResultList()
                .stream()
                .findFirst()
                .orElse(null));
    }

    @Override
    public void close() {
        entityManagerFactory.close();
    }
}
