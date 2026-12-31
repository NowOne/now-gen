package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.dto.CmsContentMediaRef;
import com.nowone.cms.persistence.jpa.CmsContentJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsContentMediaRefJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsContentRevisionJPAdapterRepository;
import com.nowone.cms.persistence.jpa.entity.CmsContentEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentMediaRefEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentRevisionEntity;
import com.nowone.cms.persistence.jpa.repository.CmsContentJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsContentMediaRefJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsContentRevisionJPARepository;
import com.nowone.cms.service.CmsContentMediaRefService;
import com.nowone.cms.service.CmsMediaValidator;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;

/** 실제 H2·JPA 어댑터로 미디어 참조의 리비전 귀속·소유권·중복·비활성화 규칙을 검증한다. */
class DefaultCmsContentMediaRefServiceTest {

    private MediaRefTestSupport support;
    private CmsContentMediaRefService service;

    /** 매 테스트마다 독립 스키마와 선언적 트랜잭션 프록시를 구성한다. */
    @BeforeEach
    void 준비한다() {
        support = new MediaRefTestSupport();
        service = support.service(null);
    }

    /** 생성한 스키마와 연결 자원을 정리한다. */
    @AfterEach
    void 정리한다() {
        support.close();
    }

    /** 연결은 실제 리비전을 전제로 하고 기본 정렬 값은 0 이다. */
    @Test
    void 연결은_실제_리비전을_전제로_한다() {
        seed();
        CmsContentMediaRef.DTO ref = service.connect("cnt-1", "rev-1", "body", "media-1", null);
        assertEquals("cnt-1", ref.getCntOid());
        assertEquals("rev-1", ref.getRevOid());
        assertEquals("body", ref.getFieldKey());
        assertEquals("media-1", ref.getMediaOid());
        assertEquals("ENABLED", ref.getItemStatus());
        assertEquals(0L, ref.getSortOrder());
        // 미디어 참조 테이블에는 회사 컬럼이 없으므로 DTO 호환 필드는 비어 있다.
        assertNull(ref.getCompOid());
    }

    /** 존재하지 않는 리비전과 콘텐츠는 DATA_NOT_FOUND 로 구분한다. */
    @Test
    void 존재하지_않는_리비전과_콘텐츠는_거부한다() {
        seed();
        error(CmErrorCode.DATA_NOT_FOUND, () -> service.connect("cnt-1", "rev-missing", "body", "media-1", null));
        error(CmErrorCode.DATA_NOT_FOUND, () -> service.connect("cnt-missing", "rev-1", "body", "media-1", null));
    }

    /** 다른 콘텐츠의 리비전은 ACCESS_DENIED 로 거부한다. */
    @Test
    void 다른_콘텐츠의_리비전은_거부한다() {
        seed();
        error(CmErrorCode.ACCESS_DENIED, () -> service.connect("cnt-1", "rev-2", "body", "media-1", null));
    }

    /** 활성 중복 조합은 거부되고 정렬 값만 다른 경우는 허용된다. */
    @Test
    void 활성_중복_조합은_거부한다() {
        seed();
        service.connect("cnt-1", "rev-1", "body", "media-1", 1L);
        error(CmErrorCode.ALREADY_REGISTERED_VALUE, () -> service.connect("cnt-1", "rev-1", "body", "media-1", 2L));
        // 같은 미디어라도 다른 필드 키는 별개의 참조다.
        assertNotNull(service.connect("cnt-1", "rev-1", "body.hero", "media-1", null));
    }

    /** 해제는 물리 삭제 없이 DISABLED 로 전환하고 재연결은 같은 행을 복구한다. */
    @Test
    void 해제와_재연결은_같은_행을_재사용한다() {
        seed();
        CmsContentMediaRef.DTO created = service.connect("cnt-1", "rev-1", "body", "media-1", null);
        CmsContentMediaRef.DTO released = service.unlink(created.getOid());
        assertEquals("DISABLED", released.getItemStatus());
        assertEquals(created.getOid(), released.getOid());
        assertEquals(1, support.refCount());

        CmsContentMediaRef.DTO restored = service.connect("cnt-1", "rev-1", "body", "media-1", null);
        assertEquals(created.getOid(), restored.getOid());
        assertEquals("ENABLED", restored.getItemStatus());
        assertEquals(1, support.refCount());
    }

    /** 존재하지 않는 참조의 해제와 정렬 변경은 DATA_NOT_FOUND 로 구분한다. */
    @Test
    void 존재하지_않는_참조의_해제는_거부한다() {
        seed();
        error(CmErrorCode.DATA_NOT_FOUND, () -> service.unlink("missing"));
        error(CmErrorCode.DATA_NOT_FOUND, () -> service.reorder("missing", 1L));
    }

    /** 정렬 값은 음수와 미지정을 거부한다. */
    @Test
    void 정렬_값_검증을_적용한다() {
        seed();
        CmsContentMediaRef.DTO ref = service.connect("cnt-1", "rev-1", "body", "media-1", null);
        error(CmErrorCode.DATA_VALIDATE_ERROR, () -> service.reorder(ref.getOid(), -1L));
        error(CmErrorCode.REQUIRED_ERROR, () -> service.reorder(ref.getOid(), null));
    }

    /** OG 이미지 참조는 리비전 스냅샷과 일치해야 한다. */
    @Test
    void OG_이미지는_리비전_스냅샷과_일치해야_한다() {
        seed();
        // 스냅샷이 있는 리비전은 og_image_media_oid 를 갖는다.
        CmsContentMediaRef.DTO matched = service.connect("cnt-1", "rev-3", "og_image", "media-9", null);
        assertEquals("media-9", matched.getMediaOid());

        error(CmErrorCode.DATA_VALIDATE_ERROR, () -> service.connect("cnt-1", "rev-3", "og_image", "media-1", null));
        // 스냅샷이 없는 리비전에는 og_image 참조를 만들 수 없다.
        error(CmErrorCode.DATA_VALIDATE_ERROR, () -> service.connect("cnt-1", "rev-1", "og_image", "media-1", null));
    }

    /** 검증 포트가 없으면 외부 참조 검증만 생략되고 나머지 규칙은 그대로 적용된다. */
    @Test
    void 검증_포트가_없으면_외부_검증만_생략한다() {
        seed();
        CmsContentMediaRef.DTO ref = service.connect("cnt-1", "rev-1", "body", "media-1", null);
        assertEquals("media-1", ref.getMediaOid());
        error(CmErrorCode.DATA_NOT_FOUND, () -> service.connect("cnt-1", "rev-missing", "body", "media-2", null));
    }

    /** 수정은 콘텐츠·리비전 식별자를 바꿀 수 없고 필드 키·미디어·정렬 값만 바꿀 수 있다. */
    @Test
    void 수정은_식별자를_바꿀_수_없다() {
        seed();
        CmsContentMediaRef.DTO ref = service.connect("cnt-1", "rev-1", "body", "media-1", null);

        error(
                CmErrorCode.INVALID_STATUS,
                () -> service.edit(ref.toBuilder().cntOid("cnt-2").build()));
        error(
                CmErrorCode.INVALID_STATUS,
                () -> service.edit(ref.toBuilder().revOid("rev-2").build()));

        CmsContentMediaRef.DTO edited = service.edit(ref.toBuilder()
                .fieldKey("body.hero")
                .mediaOid("media-2")
                .sortOrder(3L)
                .build());
        assertEquals("body.hero", edited.getFieldKey());
        assertEquals("media-2", edited.getMediaOid());
        assertEquals(3L, edited.getSortOrder());
        assertEquals(ref.getOid(), edited.getOid());
    }

    /** 조회 결과는 정렬 값·등록 시각·OID 순으로 결정적이다. */
    @Test
    void 조회는_결정적_순서를_유지한다() {
        seed();
        CmsContentMediaRef.DTO first = service.connect("cnt-1", "rev-1", "body", "media-1", 5L);
        CmsContentMediaRef.DTO second = service.connect("cnt-1", "rev-1", "body", "media-2", 1L);
        service.connect("cnt-1", "rev-1", "body", "media-3", 1L);

        List<String> byRevision = service.listByRevision("cnt-1", "rev-1").stream()
                .map(CmsContentMediaRef.DTO::getOid)
                .toList();
        assertEquals(3, byRevision.size());
        // 정렬 값이 같으면 OID 순으로 결정된다.
        assertTrue(byRevision.indexOf(second.getOid()) < byRevision.indexOf(first.getOid()));

        assertEquals(3, service.listByContent("cnt-1").size());
        assertEquals(1, service.listByMedia("media-1").size());
        assertEquals(3, service.listByField("cnt-1", "rev-1", "body").size());
        assertEquals(0, service.listByField("cnt-1", "rev-1", "other").size());
    }

    /** 두 글의 리비전 집합에 과거 연결과 해제된 연결이 있어도 요청한 쌍의 활성 참조만 반환한다. */
    @Test
    void 목록의_미디어는_글과_버전이_모두_일치해야_한다() {
        seed();
        service.connect("cnt-1", "rev-1", "body", "media-1", 1L);
        service.connect("cnt-2", "rev-2", "body", "media-2", 1L);
        service.connect("cnt-1", "rev-3", "body", "media-3", 1L);
        service.unlink(service.connect("cnt-1", "rev-1", "body", "media-4", 2L).getOid());
        assertEquals(
                2,
                service.listByRevisions(Map.of("cnt-1", "rev-1", "cnt-2", "rev-2"))
                        .size());
        assertTrue(service.listByRevisions(Map.of("cnt-1", "rev-2", "cnt-2", "rev-1"))
                .isEmpty());
        assertTrue(service.listByRevisions(Map.of()).isEmpty());
    }

    /** 필수 식별자는 모두 필수값으로 구분한다. */
    @Test
    void 필수_식별자를_구별한다() {
        seed();
        error(CmErrorCode.REQUIRED_ERROR, () -> service.connect(" ", "rev-1", "body", "media-1", null));
        error(CmErrorCode.REQUIRED_ERROR, () -> service.connect("cnt-1", null, "body", "media-1", null));
        error(CmErrorCode.REQUIRED_ERROR, () -> service.connect("cnt-1", "rev-1", " ", "media-1", null));
        error(CmErrorCode.REQUIRED_ERROR, () -> service.connect("cnt-1", "rev-1", "body", " ", null));
    }

    /** 콘텐츠·리비전 시드 데이터를 만든다. */
    private void seed() {
        support.transaction(entityManager -> {
            CmsContentEntity content = new CmsContentEntity();
            content.setOid("cnt-1");
            content.setCntStatus("DRAFT");
            content.setCntType("ARTICLE");
            content.setCntTitle("제목");
            content.setOwnerUserOid("owner");
            content.setItemStatus("ENABLED");
            entityManager.persist(content);

            CmsContentEntity other = new CmsContentEntity();
            other.setOid("cnt-2");
            other.setCntStatus("DRAFT");
            other.setCntType("ARTICLE");
            other.setCntTitle("제목");
            other.setOwnerUserOid("owner");
            other.setItemStatus("ENABLED");
            entityManager.persist(other);

            CmsContentRevisionEntity revision = new CmsContentRevisionEntity();
            revision.setOid("rev-1");
            revision.setCntOid("cnt-1");
            revision.setVersionNo(1);
            revision.setCntTitle("제목");
            revision.setCntBody("본문");
            revision.setBodyFormat("HTML");
            revision.setItemStatus("ENABLED");
            entityManager.persist(revision);

            CmsContentRevisionEntity otherRevision = new CmsContentRevisionEntity();
            otherRevision.setOid("rev-2");
            otherRevision.setCntOid("cnt-2");
            otherRevision.setVersionNo(1);
            otherRevision.setCntTitle("제목");
            otherRevision.setCntBody("본문");
            otherRevision.setBodyFormat("HTML");
            otherRevision.setItemStatus("ENABLED");
            entityManager.persist(otherRevision);

            CmsContentRevisionEntity snapshotRevision = new CmsContentRevisionEntity();
            snapshotRevision.setOid("rev-3");
            snapshotRevision.setCntOid("cnt-1");
            snapshotRevision.setVersionNo(2);
            snapshotRevision.setCntTitle("제목");
            snapshotRevision.setCntBody("본문");
            snapshotRevision.setBodyFormat("HTML");
            snapshotRevision.setOgImageMediaOid("media-9");
            snapshotRevision.setItemStatus("ENABLED");
            entityManager.persist(snapshotRevision);
            return null;
        });
    }

    /** 업무 오류 코드까지 검증해 다른 원인의 실패를 통과시키지 않는다. */
    private void error(CmErrorCode expected, Runnable work) {
        CmException exception = assertThrows(CmException.class, work::run);
        assertEquals(expected.getErrorId(), exception.getErrorId());
    }
}

/** 미디어 참조 테스트가 공유하는 실제 H2·JPA·Spring 선언적 트랜잭션 구성이다. */
final class MediaRefTestSupport implements AutoCloseable {

    private final EntityManagerFactory entityManagerFactory;

    /** 단일 스키마 테스트 전용 DB를 생성한다. 운영 DB 잠금과 동일함을 의미하지 않는다. */
    MediaRefTestSupport() {
        entityManagerFactory = new Configuration()
                .setProperty(
                        "hibernate.connection.url",
                        "jdbc:h2:mem:content_media_ref_" + UUID.randomUUID() + ";LOCK_TIMEOUT=20000")
                .setProperty("hibernate.connection.username", "sa")
                .setProperty("hibernate.connection.password", "")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop")
                .addAnnotatedClass(CmsContentEntity.class)
                .addAnnotatedClass(CmsContentRevisionEntity.class)
                .addAnnotatedClass(CmsContentMediaRefEntity.class)
                .buildSessionFactory();
    }

    /** 실제 저장소·서비스를 선언적 트랜잭션 프록시로 조립한다. 검증 포트는 선택적 주입이다. */
    CmsContentMediaRefService service(CmsMediaValidator validator) {
        EntityManager entityManager = SharedEntityManagerCreator.createSharedEntityManager(entityManagerFactory);
        JpaRepositoryFactory factory = new JpaRepositoryFactory(entityManager);
        IdGenerator idGenerator = () -> UUID.randomUUID().toString();
        ModelMapper modelMapper = new ModelMapper();

        CmsContentJPAdapterRepository contentRepository = new CmsContentJPAdapterRepository(
                factory.getRepository(CmsContentJPARepository.class), entityManager, modelMapper, idGenerator);
        CmsContentRevisionJPAdapterRepository revisionRepository = new CmsContentRevisionJPAdapterRepository(
                factory.getRepository(CmsContentRevisionJPARepository.class), entityManager, modelMapper, idGenerator);
        CmsContentMediaRefJPAdapterRepository mediaRefRepository = new CmsContentMediaRefJPAdapterRepository(
                factory.getRepository(CmsContentMediaRefJPARepository.class), entityManager, modelMapper, idGenerator);

        @SuppressWarnings("unchecked")
        ObjectProvider<CmsMediaValidator> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(validator);

        DefaultCmsContentMediaRefService target = new DefaultCmsContentMediaRefService(
                idGenerator,
                mediaRefRepository,
                contentRepository,
                revisionRepository,
                provider,
                mock(EventPublisher.class));
        ProxyFactory proxyFactory = new ProxyFactory(target);
        TransactionInterceptor transactionInterceptor = new TransactionInterceptor();
        transactionInterceptor.setTransactionManager(new JpaTransactionManager(entityManagerFactory));
        transactionInterceptor.setTransactionAttributeSource(new AnnotationTransactionAttributeSource());
        proxyFactory.addAdvice(transactionInterceptor);
        return (CmsContentMediaRefService) proxyFactory.getProxy();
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

    /** 물리적으로 남은 참조 행 수를 센다. */
    long refCount() {
        return inTransaction(entityManager -> entityManager
                .createQuery("SELECT COUNT(r) FROM CmsContentMediaRefEntity r", Long.class)
                .getSingleResult());
    }

    @Override
    public void close() {
        entityManagerFactory.close();
    }
}
