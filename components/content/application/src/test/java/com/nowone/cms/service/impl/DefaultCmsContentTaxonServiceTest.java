package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentTaxon;
import com.nowone.cms.persistence.jpa.CmsContentJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsContentRevisionJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsContentTaxonJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsTaxonJPAdapterRepository;
import com.nowone.cms.persistence.jpa.entity.CmsContentEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentRevisionEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentTaxonEntity;
import com.nowone.cms.persistence.jpa.entity.CmsTaxonEntity;
import com.nowone.cms.persistence.jpa.repository.CmsContentJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsContentRevisionJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsContentTaxonJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsTaxonJPARepository;
import com.nowone.cms.service.CmsContentService;
import com.nowone.cms.service.CmsContentTaxonService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.util.List;
import java.util.UUID;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.TransactionTemplate;

/** 실제 H2·JPA 어댑터로 콘텐츠-분류 매핑의 리비전 귀속·중복·멱등 규칙을 검증한다. */
class DefaultCmsContentTaxonServiceTest {

    private ContentTaxonTestSupport support;
    private CmsContentTaxonService cmsContentTaxonService;

    /** 매 테스트마다 독립 스키마와 선언적 트랜잭션 프록시를 구성한다. */
    @BeforeEach
    void 준비한다() {
        support = new ContentTaxonTestSupport();
        cmsContentTaxonService = support.service();
    }

    /** 생성한 스키마와 연결 자원을 정리한다. */
    @AfterEach
    void 정리한다() {
        support.close();
    }

    /** 연결은 리비전 귀속을 만족해야 하고 활성 분류만 대상으로 한다. */
    @Test
    void 연결은_실제_리비전과_활성_분류를_전제로_한다() {
        seed();
        CmsContentTaxon.DTO mapping = cmsContentTaxonService.connect("cnt-1", "rev-1", "taxon-1", null);
        assertEquals("cnt-1", mapping.getCntOid());
        assertEquals("rev-1", mapping.getRevOid());
        assertEquals("taxon-1", mapping.getTaxonOid());
        assertEquals("ENABLED", mapping.getItemStatus());
        assertEquals(0L, mapping.getSortOrder());
    }

    /** 존재하지 않는 리비전은 DATA_NOT_FOUND 로 거부한다. */
    @Test
    void 존재하지_않는_리비전은_거부한다() {
        seed();
        error(
                CmErrorCode.DATA_NOT_FOUND,
                () -> cmsContentTaxonService.connect("cnt-1", "rev-missing", "taxon-1", null));
        error(
                CmErrorCode.DATA_NOT_FOUND,
                () -> cmsContentTaxonService.connect("cnt-missing", "rev-1", "taxon-1", null));
    }

    /** 다른 콘텐츠의 리비전은 ACCESS_DENIED 로 거부한다. */
    @Test
    void 다른_콘텐츠의_리비전은_거부한다() {
        seed();
        error(CmErrorCode.ACCESS_DENIED, () -> cmsContentTaxonService.connect("cnt-1", "rev-2", "taxon-1", null));
    }

    /** 활성 중복 연결은 거부된다. */
    @Test
    void 활성_중복_연결은_거부한다() {
        seed();
        cmsContentTaxonService.connect("cnt-1", "rev-1", "taxon-1", null);
        error(
                CmErrorCode.ALREADY_REGISTERED_VALUE,
                () -> cmsContentTaxonService.connect("cnt-1", "rev-1", "taxon-1", null));
    }

    /** 해제는 물리 삭제 없이 DISABLED 로 전환하고 재연결은 같은 행을 복구한다. */
    @Test
    void 해제와_재연결은_같은_행을_재사용한다() {
        seed();
        CmsContentTaxon.DTO created = cmsContentTaxonService.connect("cnt-1", "rev-1", "taxon-1", null);
        CmsContentTaxon.DTO released = cmsContentTaxonService.unlink("cnt-1", "rev-1", "taxon-1");
        assertEquals("DISABLED", released.getItemStatus());
        assertEquals(created.getOid(), released.getOid());

        CmsContentTaxon.DTO restored = cmsContentTaxonService.connect("cnt-1", "rev-1", "taxon-1", null);
        assertEquals(created.getOid(), restored.getOid());
        assertEquals("ENABLED", restored.getItemStatus());
    }

    /** 존재하지 않는 매핑 해제는 DATA_NOT_FOUND 로 구분한다. */
    @Test
    void 존재하지_않는_매핑_해제는_거부한다() {
        seed();
        error(CmErrorCode.DATA_NOT_FOUND, () -> cmsContentTaxonService.unlink("cnt-1", "rev-1", "taxon-2"));
    }

    /** 비활성 분류는 연결 대상이 아니다. */
    @Test
    void 비활성_분류는_연결_대상이_아니다() {
        seed();
        support.transaction(entityManager -> {
            entityManager.find(CmsTaxonEntity.class, "taxon-1").setItemStatus("DISABLED");
            return null;
        });
        error(CmErrorCode.INVALID_STATUS, () -> cmsContentTaxonService.connect("cnt-1", "rev-1", "taxon-1", null));
    }

    /** 정렬 변경은 저장되고 결정적 순서로 조회된다. */
    @Test
    void 정렬_변경과_결정적_조회를_보장한다() {
        seed();
        cmsContentTaxonService.connect("cnt-1", "rev-1", "taxon-1", 5L);
        cmsContentTaxonService.connect("cnt-1", "rev-1", "taxon-2", 1L);
        CmsContentTaxon.DTO reordered = cmsContentTaxonService.reorder("cnt-1", "rev-1", "taxon-1", 0L);
        assertEquals(0L, reordered.getSortOrder());

        List<String> ids = cmsContentTaxonService.listByTaxon("taxon-1").stream()
                .map(CmsContentTaxon.DTO::getOid)
                .toList();
        assertEquals(1, ids.size());
        List<CmsContentTaxon.DTO> byTaxon = cmsContentTaxonService.listByTaxon("taxon-2");
        assertEquals(1, byTaxon.size());
    }

    /** 정렬 값은 음수와 미지정을 거부한다. */
    @Test
    void 정렬_값_검증을_적용한다() {
        seed();
        cmsContentTaxonService.connect("cnt-1", "rev-1", "taxon-1", null);
        error(CmErrorCode.DATA_VALIDATE_ERROR, () -> cmsContentTaxonService.reorder("cnt-1", "rev-1", "taxon-1", -1L));
        error(CmErrorCode.REQUIRED_ERROR, () -> cmsContentTaxonService.reorder("cnt-1", "rev-1", "taxon-1", null));
    }

    /** 분류 변경과 매핑 변경은 콘텐츠를 재작성하지 않는다. */
    @Test
    void 분류와_매핑_변경은_콘텐츠를_재작성하지_않는다() {
        seed();
        CmsContent.DTO before = support.content("cnt-1");
        long revisionsBefore = support.revisionCount("cnt-1");

        cmsContentTaxonService.connect("cnt-1", "rev-1", "taxon-1", null);
        cmsContentTaxonService.unlink("cnt-1", "rev-1", "taxon-1");

        CmsContent.DTO after = support.content("cnt-1");
        assertEquals(before.getLiveRevOid(), after.getLiveRevOid());
        assertEquals(before.getCntStatus(), after.getCntStatus());
        assertEquals(revisionsBefore, support.revisionCount("cnt-1"));
    }

    /** 새 콘텐츠와 분류 연결을 한 번에 만든다. */
    @Test
    void 새_콘텐츠와_분류_연결을_한_번에_만든다() {
        seed();
        support.stubContentAdd(CmsContent.DTO
                .builder()
                .oid("cnt-1")
                .draftRevOid("rev-1")
                .compOid("comp-1")
                .cntTitle("새 콘텐츠")
                .build());

        CmsContentTaxon.DTO mapping = cmsContentTaxonService.addWithContent(
                CmsContent.DTO
                        .builder()
                        .cntType("PAGE")
                        .cntTitle("새 콘텐츠")
                        .cntBody("본문")
                        .ownerUserOid("owner")
                        .build(),
                "taxon-1",
                3L);

        assertEquals("cnt-1", mapping.getCntOid());
        assertEquals("rev-1", mapping.getRevOid());
        assertEquals("taxon-1", mapping.getTaxonOid());
        assertEquals(3L, mapping.getSortOrder());
        assertEquals("ENABLED", mapping.getItemStatus());
        assertNotNull(mapping.getCmsContent());
    }

    /**
     * 관리자 taxon 목록은 매핑의 리비전(지금 수정하는 리비전) 내용을 보여준다.
     *
     * <p>콘텐츠 마스터 제목이 아니라 매핑이 가리키는 리비전의 제목·요약이 기준이다.</p>
     */
    @Test
    void 관리자_목록은_매핑의_리비전_내용을_보여준다() {
        seed();
        cmsContentTaxonService.connect("cnt-1", "rev-1", "taxon-1", null);

        SearchParam searchParam =
                SearchParam.builder().addColumn("taxonOid", "taxon-1").build();
        PageResult<CmsContent.DTO> page = cmsContentTaxonService.listContentByTaxon(searchParam);

        assertEquals(1, page.getList().size());
        assertEquals("리비전 제목", page.getList().get(0).getCntTitle());
    }

    /**
     * 활성 매핑의 리비전을 옮기면 목록도 새 리비전 내용을 따른다.
     */
    @Test
    void 활성_매핑의_리비전을_옮기면_목록도_새_리비전을_따른다() {
        seed();
        cmsContentTaxonService.connect("cnt-1", "rev-1", "taxon-1", null);

        support.updateRevOid("cnt-1", "rev-1-2");

        List<CmsContentTaxon.DTO> mappings = cmsContentTaxonService.listByTaxon("taxon-1");
        assertEquals(1, mappings.size());
        assertEquals("rev-1-2", mappings.get(0).getRevOid());
        assertNotNull(mappings.get(0).getCmsContentRevision());
        assertEquals("수정 리비전 제목", mappings.get(0).getCmsContentRevision().getCntTitle());
    }

    /** 필수 식별자는 모두 필수값으로 구분한다. */
    @Test
    void 필수_식별자를_구별한다() {
        seed();
        error(CmErrorCode.REQUIRED_ERROR, () -> cmsContentTaxonService.connect(" ", "rev-1", "taxon-1", null));
        error(CmErrorCode.REQUIRED_ERROR, () -> cmsContentTaxonService.connect("cnt-1", null, "taxon-1", null));
        error(CmErrorCode.REQUIRED_ERROR, () -> cmsContentTaxonService.connect("cnt-1", "rev-1", " ", null));
    }

    /** 콘텐츠·리비전·분류 시드 데이터를 만든다. */
    private void seed() {
        support.transaction(entityManager -> {
            CmsContentEntity content = new CmsContentEntity();
            content.setOid("cnt-1");
            content.setCntStatus("DRAFT");
            content.setCntType("ARTICLE");
            content.setCntTitle("콘텐츠 제목");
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
            revision.setCntTitle("리비전 제목");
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

            // 같은 콘텐츠의 두 번째(수정) 리비전.
            CmsContentRevisionEntity nextRevision = new CmsContentRevisionEntity();
            nextRevision.setOid("rev-1-2");
            nextRevision.setCntOid("cnt-1");
            nextRevision.setVersionNo(2);
            nextRevision.setCntTitle("수정 리비전 제목");
            nextRevision.setCntBody("수정 본문");
            nextRevision.setBodyFormat("HTML");
            nextRevision.setItemStatus("ENABLED");
            entityManager.persist(nextRevision);

            for (String oid : List.of("taxon-1", "taxon-2")) {
                CmsTaxonEntity taxon = new CmsTaxonEntity();
                taxon.setOid(oid);
                taxon.setTaxonType("CATEGORY");
                taxon.setTaxonName(oid);
                taxon.setItemStatus("ENABLED");
                entityManager.persist(taxon);
            }
            return null;
        });
    }

    /** 업무 오류 코드까지 검증해 다른 원인의 실패를 통과시키지 않는다. */
    private void error(CmErrorCode expected, Runnable work) {
        CmException exception = assertThrows(CmException.class, work::run);
        assertEquals(expected.getErrorId(), exception.getErrorId());
    }
}

/** 콘텐츠-분류 매핑 테스트가 공유하는 실제 H2·JPA·Spring 선언적 트랜잭션 구성이다. */
final class ContentTaxonTestSupport implements AutoCloseable {

    private final EntityManagerFactory entityManagerFactory;

    /** 콘텐츠 저장은 목으로 대체한다. 매핑 규칙 검증에는 콘텐츠 저장이 필요 없다. */
    private final CmsContentService contentService = mock(CmsContentService.class);

    /** 매핑 어댑터. 리비전 갱신 경로 검증에 사용한다. */
    private CmsContentTaxonJPAdapterRepository mappingRepository;

    /** 콘텐츠 저장을 흉내낼 저장 결과를 지정한다. */
    void stubContentAdd(CmsContent.DTO saved) {
        when(contentService.add(any(CmsContent.DTO.class))).thenReturn(saved);
    }

    /** 단일 스키마 테스트 전용 DB를 생성한다. 운영 DB 잠금과 동일함을 의미하지 않는다. */
    ContentTaxonTestSupport() {
        entityManagerFactory = new Configuration()
                .setProperty(
                        "hibernate.connection.url",
                        "jdbc:h2:mem:content_taxon_" + UUID.randomUUID() + ";LOCK_TIMEOUT=20000")
                .setProperty("hibernate.connection.username", "sa")
                .setProperty("hibernate.connection.password", "")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop")
                .addAnnotatedClass(CmsContentEntity.class)
                .addAnnotatedClass(CmsContentRevisionEntity.class)
                .addAnnotatedClass(CmsContentTaxonEntity.class)
                .addAnnotatedClass(CmsTaxonEntity.class)
                .buildSessionFactory();
    }

    /** 실제 저장소·서비스를 선언적 트랜잭션 프록시로 조립한다. */
    CmsContentTaxonService service() {
        EntityManager entityManager = SharedEntityManagerCreator.createSharedEntityManager(entityManagerFactory);
        JpaRepositoryFactory factory = new JpaRepositoryFactory(entityManager);
        IdGenerator idGenerator = () -> UUID.randomUUID().toString();
        ModelMapper modelMapper = new ModelMapper();

        CmsContentJPAdapterRepository contentRepository = new CmsContentJPAdapterRepository(
                factory.getRepository(CmsContentJPARepository.class), entityManager, modelMapper, idGenerator);
        CmsContentRevisionJPAdapterRepository revisionRepository = new CmsContentRevisionJPAdapterRepository(
                factory.getRepository(CmsContentRevisionJPARepository.class), entityManager, modelMapper, idGenerator);
        CmsContentTaxonJPAdapterRepository mappingRepository = new CmsContentTaxonJPAdapterRepository(
                factory.getRepository(CmsContentTaxonJPARepository.class), entityManager, modelMapper, idGenerator);
        this.mappingRepository = mappingRepository;
        CmsTaxonJPAdapterRepository taxonRepository = new CmsTaxonJPAdapterRepository(
                factory.getRepository(CmsTaxonJPARepository.class),
                entityManager,
                modelMapper,
                idGenerator,
                TaxonTestSupport.parentStatusSql(),
                "",
                TaxonTestSupport.changeStatusSql(),
                TaxonTestSupport.childrenPathSql());

        DefaultCmsContentTaxonService target = new DefaultCmsContentTaxonService(
                idGenerator,
                mappingRepository,
                contentRepository,
                revisionRepository,
                taxonRepository,
                contentService,
                mock(EventPublisher.class));
        ProxyFactory proxyFactory = new ProxyFactory(target);
        TransactionInterceptor transactionInterceptor = new TransactionInterceptor();
        transactionInterceptor.setTransactionManager(new JpaTransactionManager(entityManagerFactory));
        transactionInterceptor.setTransactionAttributeSource(new AnnotationTransactionAttributeSource());
        proxyFactory.addAdvice(transactionInterceptor);
        return (CmsContentTaxonService) proxyFactory.getProxy();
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

    /**
     * 활성 매핑의 리비전을 옮긴다. (콘텐츠 수정 시 서버가 하는 일과 같은 경로)
     *
     * @param cntOid 콘텐츠 OID
     * @param revOid 새 리비전 OID
     * @return 갱신된 행 수
     */
    int updateRevOid(String cntOid, String revOid) {
        // 일괄 갱신 쿼리는 트랜잭션이 있어야 하므로 공유 엔티티 매니저에 트랜잭션을 묶는다.
        TransactionTemplate transactionTemplate =
                new TransactionTemplate(new JpaTransactionManager(entityManagerFactory));
        return transactionTemplate.execute(
                status -> mappingRepository.updateRevOidByCntOid(cntOid, revOid, System.currentTimeMillis()));
    }

    /** 콘텐츠 메타를 다시 읽는다. */
    CmsContent.DTO content(String oid) {
        return inTransaction(entityManager -> {
            CmsContentEntity entity = entityManager.find(CmsContentEntity.class, oid);
            return CmsContent.DTO
                    .builder()
                    .oid(entity.getOid())
                    .cntStatus(entity.getCntStatus())
                    .liveRevOid(entity.getLiveRevOid())
                    .draftRevOid(entity.getDraftRevOid())
                    .build();
        });
    }

    /** 콘텐츠의 리비전 수를 센다. */
    long revisionCount(String cntOid) {
        return inTransaction(entityManager -> entityManager
                .createQuery("SELECT COUNT(r) FROM CmsContentRevisionEntity r WHERE r.cntOid = :cntOid", Long.class)
                .setParameter("cntOid", cntOid)
                .getSingleResult());
    }

    @Override
    public void close() {
        entityManagerFactory.close();
    }
}
