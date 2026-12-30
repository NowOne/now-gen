package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.dto.CmsRoute;
import com.nowone.cms.persistence.jpa.CmsContentJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsRouteJPAdapterRepository;
import com.nowone.cms.persistence.jpa.entity.CmsContentEntity;
import com.nowone.cms.persistence.jpa.entity.CmsRouteEntity;
import com.nowone.cms.persistence.jpa.repository.CmsContentJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsRouteJPARepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;

/**
 * 실제 콘텐츠 잠금 앵커로 빈 라우트 조합의 동시 저장까지 직렬화하는지 검증한다.
 * H2의 잠금·제약 동작이 운영 DB와 동일하다고 단정하지 않는다.
 */
class CmsRouteConcurrencyIntegrationTest {
    private EntityManagerFactory entityManagerFactory;

    @BeforeEach
    void 준비한다() {
        entityManagerFactory = new Configuration()
                .setProperty(
                        "hibernate.connection.url", "jdbc:h2:mem:route_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1")
                .setProperty("hibernate.connection.username", "sa")
                .setProperty("hibernate.connection.password", "")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop")
                .addAnnotatedClass(CmsContentEntity.class)
                .addAnnotatedClass(CmsRouteEntity.class)
                .buildSessionFactory();
        inTransaction(entityManager -> {
            CmsContentEntity content = new CmsContentEntity();
            content.setOid("content");
            content.setCntType("POST");
            content.setCntStatus("DRAFT");
            content.setCntTitle("제목");
            content.setOwnerUserOid("user");
            entityManager.persist(content);
            return null;
        });
    }

    @AfterEach
    void 정리한다() {
        entityManagerFactory.close();
    }

    @Test
    void 빈_조합의_동시_Y_등록은_모두_성공하고_최종_Y는_하나다() throws Exception {
        // 단일성의 근거는 저장 후 재조회가 아니라 항상 존재하는 콘텐츠 행 잠금이다.
        assertEquals(List.of("success", "success"), race(false));
        long primaryCount = inTransaction(entityManager -> entityManager
                .createQuery("select count(r) from CmsRouteEntity r where r.primaryYn = 'Y'", Long.class)
                .getSingleResult());
        assertEquals(1, primaryCount);
        long count = inTransaction(entityManager -> entityManager
                .createQuery("select count(r) from CmsRouteEntity r", Long.class)
                .getSingleResult());
        assertEquals(2, count);
    }

    @Test
    void 동일_경로의_동시_등록은_하나만_성공한다() throws Exception {
        List<String> results = race(true);
        assertEquals(1, results.stream().filter("success"::equals).count());
        assertEquals(
                1,
                results.stream()
                        .filter(CmErrorCode.ALREADY_REGISTERED_VALUE.getErrorId()::equals)
                        .count());
    }

    @Test
    void 콘텐츠가_없으면_등록을_거부한다() {
        CmException exception = assertThrows(
                CmException.class,
                () -> inTransaction(entityManager -> service(entityManager)
                        .add(command("route", "/a").toBuilder()
                                .cntOid("missing")
                                .build())));
        assertEquals(CmErrorCode.DATA_NOT_FOUND.getErrorId(), exception.getErrorId());
    }

    @Test
    void 회사_값이_달라도_등록을_허용한다() {
        // 회사는 스키마로 구분하므로 같은 스키마 안의 콘텐츠는 소유권 오류가 아니다.
        assertDoesNotThrow(() -> inTransaction(entityManager -> service(entityManager)
                .add(command("route", "/a").toBuilder().compOid("other").build())));
    }

    /** 두 독립 트랜잭션의 시작만 맞춘다. 잠금 획득 뒤 장벽을 기다리면 교착된다. */
    private List<String> race(boolean samePath) throws Exception {
        CyclicBarrier barrier = new CyclicBarrier(2);
        ExecutorService executorService = Executors.newFixedThreadPool(2);
        try {
            Future<String> first = executorService.submit(() -> register(barrier, "first", "/a"));
            Future<String> second = executorService.submit(() -> register(barrier, "second", samePath ? "/a" : "/b"));
            return List.of(first.get(30, TimeUnit.SECONDS), second.get(30, TimeUnit.SECONDS));
        } finally {
            executorService.shutdownNow();
        }
    }

    /** 도메인 오류만 결과로 수집한다. 잠금 오류 등 예상 밖 실패는 테스트를 실패시킨다. */
    private String register(CyclicBarrier barrier, String oid, String path) throws Exception {
        barrier.await(30, TimeUnit.SECONDS);
        try {
            inTransaction(entityManager -> service(entityManager).add(command(oid, path)));
            return "success";
        } catch (CmException exception) {
            return exception.getErrorId();
        }
    }

    /** 독립 엔티티 매니저의 커밋까지 성공 범위에 포함한다. */
    private <R> R inTransaction(Function<EntityManager, R> work) {
        EntityManager entityManager = entityManagerFactory.createEntityManager();
        try {
            entityManager.getTransaction().begin();
            R result = work.apply(entityManager);
            entityManager.getTransaction().commit();
            return result;
        } catch (RuntimeException exception) {
            if (entityManager.getTransaction().isActive()) {
                entityManager.getTransaction().rollback();
            }
            throw exception;
        } finally {
            entityManager.close();
        }
    }

    /** Spring Data 잠금 쿼리와 실제 어댑터를 사용하는 서비스를 수동 조립한다. */
    private DefaultCmsRouteService service(EntityManager entityManager) {
        JpaRepositoryFactory factory = new JpaRepositoryFactory(entityManager);
        IdGenerator idGenerator = () -> UUID.randomUUID().toString();
        ModelMapper modelMapper = new ModelMapper();
        CmsRouteJPAdapterRepository cmsRouteJPAdapterRepository = new CmsRouteJPAdapterRepository(
                factory.getRepository(CmsRouteJPARepository.class), entityManager, modelMapper, idGenerator);
        CmsContentJPAdapterRepository cmsContentJPAdapterRepository = new CmsContentJPAdapterRepository(
                factory.getRepository(CmsContentJPARepository.class), entityManager, modelMapper, idGenerator);
        EventPublisher eventPublisher = new EventPublisher() {
            /** @param event 테스트에서 외부 전달하지 않는 이벤트 */
            @Override
            public <E extends com.nowone.cm.event.abst.AbstractEvent<?>> void publish(E event) {}
        };
        return new DefaultCmsRouteService(
                idGenerator,
                cmsRouteJPAdapterRepository,
                cmsContentJPAdapterRepository,
                // 저장 경로는 resolve 전용 콘텐츠 조회를 호출하지 않는다. 호출되면 즉시 실패한다.
                org.mockito.Mockito.mock(com.nowone.cms.service.CmsContentService.class, invocation -> {
                    throw new AssertionError("저장 경로에서 콘텐츠 조회 서비스를 호출하면 안 된다");
                }),
                eventPublisher);
    }

    /** 서로 다른 경로 또는 충돌 경로를 가진 Y 명령을 만든다. */
    private CmsRoute.DTO command(String oid, String path) {
        return CmsRoute.DTO
                .builder()
                .oid(oid)
                .compOid("company")
                .cntOid("content")
                .cntLocale("ko")
                .cntPath(path)
                .primaryYn("Y")
                .itemStatus("ENABLED")
                .build();
    }
}
