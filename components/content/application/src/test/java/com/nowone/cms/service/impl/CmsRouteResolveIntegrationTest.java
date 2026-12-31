package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.dto.CmsRoute;
import com.nowone.cms.persistence.CmsContentPubEventRepository;
import com.nowone.cms.persistence.CmsContentTaxonRepository;
import com.nowone.cms.persistence.jpa.CmsContentJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsContentRevisionJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsRouteJPAdapterRepository;
import com.nowone.cms.persistence.jpa.entity.CmsBoardEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentBoardEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentPubEventEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentRevisionEntity;
import com.nowone.cms.persistence.jpa.entity.CmsRouteEntity;
import com.nowone.cms.persistence.jpa.repository.CmsContentJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsContentRevisionJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsRouteJPARepository;
import com.nowone.cms.service.CmsContentService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;

/** 실제 H2·JPA 어댑터·업무 서비스로 경로 선택과 서비스중 본문 조합을 검증한다. */
class CmsRouteResolveIntegrationTest {
    private EntityManagerFactory entityManagerFactory;

    /** 실제 테이블에 메타와 서로 다른 작업중·서비스중 리비전을 구성한다. */
    @BeforeEach
    void 준비한다() {
        entityManagerFactory = new Configuration()
                .setProperty("hibernate.connection.url", "jdbc:h2:mem:resolve_" + UUID.randomUUID())
                .setProperty("hibernate.connection.username", "sa")
                .setProperty("hibernate.connection.password", "")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop")
                .setProperty("hibernate.generate_statistics", "true")
                .addAnnotatedClass(CmsContentPubEventEntity.class)
                .addAnnotatedClass(CmsContentEntity.class)
                .addAnnotatedClass(CmsContentRevisionEntity.class)
                .addAnnotatedClass(CmsRouteEntity.class)
                .addAnnotatedClass(CmsBoardEntity.class)
                .addAnnotatedClass(CmsContentBoardEntity.class)
                .buildSessionFactory();
        inTransaction(entityManager -> {
            CmsContentEntity content = new CmsContentEntity();
            content.setOid("content");
            content.setCntType("POST");
            content.setCntStatus("PUBLISHED");
            content.setCntTitle("메타 제목");
            content.setOwnerUserOid("user");
            content.setLiveRevOid("live");
            content.setDraftRevOid("draft");
            entityManager.persist(content);
            persistRevision(entityManager, "live", 1, "게시 본문");
            persistRevision(entityManager, "draft", 2, "작업중 본문");
            return null;
        });
    }

    /** 테스트가 생성한 DB 자원을 닫는다. */
    @AfterEach
    void 정리한다() {
        entityManagerFactory.close();
    }

    /** 메타와 초안의 값이 서로 달라도 목록과 상세는 경로·공개본·발행일을 한 쿼리로 조립해야 한다. */
    @Test
    void 공개경로는_행별_재조회없이_발행본만_반환한다() {
        route("primary", "ko", "Y", "ENABLED", 1L);
        CmsRoute.Site site = new CmsRoute.Site("ko", null, List.of());
        inTransaction(entityManager -> {
            entityManager.find(CmsContentEntity.class, "content").setCntType("PAGE");
            CmsContentPubEventEntity event = new CmsContentPubEventEntity();
            event.setOid("published");
            event.setCntOid("content");
            event.setRevOid("live");
            event.setPubStatus("PUBLISHED");
            event.setSchedKey("published");
            event.setPublishedTime(35L);
            entityManager.persist(event);
            return null;
        });
        inTransaction(entityManager -> {
            DefaultCmsRouteService routes = service(entityManager, null);
            org.hibernate.stat.Statistics stats =
                    entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
            stats.clear();
            List<CmsRoute.ResolveResult> rows = routes.site(site, null, 0, 20);
            assertEquals(1, rows.size());
            assertEquals(1, stats.getPrepareStatementCount());
            assertEquals("게시 본문", rows.getFirst().getContent().getCntBody());
            assertEquals("리비전 제목", rows.getFirst().getContent().getCntTitle());
            assertEquals(35L, rows.getFirst().getContent().getPublishedTime());
            assertNull(rows.getFirst().getContent().getDraftRevOid());
            assertEquals("live", rows.getFirst().getContent().getLiveRevOid());
            assertEquals(
                    "게시 본문",
                    routes.site(site, "/a", 0, 1).getFirst().getContent().getCntBody());
            assertEquals(2, stats.getPrepareStatementCount());
            return null;
        });
        inTransaction(entityManager -> {
            entityManager.find(CmsContentPubEventEntity.class, "published").setPubStatus("UNPUBLISHED");
            return null;
        });
        inTransaction(entityManager -> {
            assertTrue(service(entityManager, null).site(site, null, 0, 20).isEmpty());
            return null;
        });
    }

    /** 직접 경로 역시 공개 리비전이 있는 사내 게시물을 반환하지 않는다. */
    @Test
    void 사내게시판은_공개경로로_해석하지_않는다() {
        route("primary", "ko", "Y", "ENABLED", 1L);
        assertNotNull(resolve("ko", "/a"));
        inTransaction(entityManager -> {
            CmsBoardEntity board = new CmsBoardEntity();
            board.setOid("staff");
            board.setBoardName("사내");
            board.setBoardType("STAFF");
            board.setItemStatus("ENABLED");
            entityManager.persist(board);
            CmsContentBoardEntity link = new CmsContentBoardEntity();
            link.setOid("link");
            link.setBoardOid("staff");
            link.setCntOid("content");
            link.setPrimaryYn("Y");
            link.setSortOrder(1L);
            link.setItemStatus("ENABLED");
            entityManager.persist(link);
            return null;
        });
        assertNull(resolve("ko", "/a"));
    }

    @Test
    void 로케일_exact가_기본보다_우선하고_서비스중_본문을_함께_담는다() {
        route("primary", "en", "Y", "ENABLED", 1L);
        route("exact", "ko-kr", "N", "ENABLED", 2L);
        CmsRoute.ResolveResult result = resolve("KO_KR", " //a/ ");
        assertNotNull(result);
        assertEquals("exact", result.getRoute().getOid());
        assertEquals("content", result.getContent().getOid());
        assertEquals("게시 본문", result.getContent().getCntBody());
        assertNull(result.getContent().getDraftRevOid());
        assertEquals("PUBLISHED", result.getContent().getCntStatus());
        assertEquals("live", result.getContent().getLiveRevOid());
    }

    @Test
    void 로케일이_없으면_기본_라우트가_우선한다() {
        route("earlier", "ko", "N", "ENABLED", 1L);
        route("primary", "en", "Y", "ENABLED", 2L);
        assertEquals("primary", resolve(null, "/a").getRoute().getOid());
    }

    @Test
    void exact가_없으면_다른_로케일의_기본으로_대체한다() {
        route("primary", "en", "Y", "ENABLED", 2L);
        assertEquals("primary", resolve("ja", "/a").getRoute().getOid());
    }

    @Test
    void 기본이_없으면_가장_먼저_등록된_활성_경로를_선택한다() {
        // 삽입 순서가 아니라 저장된 등록 시각으로 결정되어야 한다.
        route("later", "en", "N", "ENABLED", 20L);
        route("first", "ko", "N", "ENABLED", 10L);
        assertEquals("first", resolve("", "/a").getRoute().getOid());
    }

    @Test
    void 등록_시각이_같으면_식별자_오름차순으로_선택한다() {
        route("z", "en", "N", "ENABLED", 10L);
        route("a", "ko", "N", "ENABLED", 10L);
        assertEquals("a", resolve(null, "/a").getRoute().getOid());
    }

    @Test
    void 비활성_exact와_기본은_제외하고_활성_경로를_선택한다() {
        route("disabled", "ko", "Y", "DISABLED", 1L);
        route("enabled", "en", "N", "ENABLED", 2L);
        assertEquals("enabled", resolve("ko", "/a").getRoute().getOid());
    }

    @Test
    void 비활성_경로만_있으면_실패한다() {
        route("disabled", "ko", "Y", "DISABLED", 1L);
        assertNull(resolve("ko", "/a"));
        assertNull(resolve(null, "/a"));
    }

    @Test
    void 삭제와_휴지통_경로도_해석하지_않는다() {
        route("deleted", "ko", "Y", "DELETED", 1L);
        route("trashed", "en", "N", "TRASHED", 2L);
        assertNull(resolve("ko", "/a"));
    }

    @Test
    void 경로가_없으면_null이다() {
        assertNull(resolve(null, "/missing"));
    }

    @Test
    void 콘텐츠가_없으면_null이다() {
        route("route", "ko", "N", "ENABLED", 1L);
        inTransaction(entityManager -> {
            entityManager.remove(entityManager.find(CmsContentEntity.class, "content"));
            return null;
        });
        assertNull(resolve(null, "/a"));
    }

    @Test
    void 콘텐츠가_삭제되었으면_null이다() {
        route("route", "ko", "N", "ENABLED", 1L);
        inTransaction(entityManager -> {
            entityManager.find(CmsContentEntity.class, "content").setItemStatus("DELETED");
            return null;
        });
        assertNull(resolve(null, "/a"));
    }

    /** 경로가 남아 있어도 공개 버전이 없으면 제목조차 노출하지 않는다. */
    @Test
    void 서비스중_리비전이_없으면_주소도_해석하지_않는다() {
        route("route", "ko", "N", "ENABLED", 1L);
        inTransaction(entityManager -> {
            entityManager.find(CmsContentEntity.class, "content").setLiveRevOid(null);
            return null;
        });
        assertNull(resolve(null, "/a"));
    }

    @Test
    void 콘텐츠_부재_예외는_null로_변환한다() {
        route("route", "ko", "N", "ENABLED", 1L);
        CmsContentService cmsContentService = mock(CmsContentService.class);
        when(cmsContentService.getLiveContent("content")).thenThrow(new CmException(CmErrorCode.DATA_NOT_FOUND));
        assertNull(inTransaction(
                entityManager -> service(entityManager, cmsContentService).resolve(null, "/a")));
    }

    /** 실제 등록 순서를 고정한 라우트를 저장해 선택 규칙을 독립 검증한다. */
    private void route(String oid, String locale, String primary, String status, Long insertTime) {
        inTransaction(entityManager -> {
            CmsRouteEntity route = new CmsRouteEntity();
            route.setOid(oid);
            route.setCntOid("content");
            route.setCntLocale(locale);
            route.setCntPath("/a");
            route.setPrimaryYn(primary);
            route.setItemStatus(status);
            route.setInsertTime(insertTime);
            entityManager.persist(route);
            return null;
        });
    }

    /** 라이브·작업중 본문을 구별할 수 있는 실제 리비전을 저장한다. */
    private void persistRevision(EntityManager entityManager, String oid, int version, String body) {
        CmsContentRevisionEntity revision = new CmsContentRevisionEntity();
        revision.setOid(oid);
        revision.setCntOid("content");
        revision.setVersionNo(version);
        revision.setCntTitle("리비전 제목");
        revision.setBodyFormat("HTML");
        revision.setCntBody(body);
        entityManager.persist(revision);
    }

    /** 실제 서비스의 읽기 경로를 트랜잭션 안에서 호출한다. */
    private CmsRoute.ResolveResult resolve(String locale, String path) {
        return inTransaction(entityManager -> service(entityManager, null).resolve(locale, path));
    }

    /** 실제 Spring Data 쿼리와 DTO 어댑터로 두 업무 서비스를 조립한다. */
    private DefaultCmsRouteService service(EntityManager entityManager, CmsContentService cmsContentService) {
        JpaRepositoryFactory factory = new JpaRepositoryFactory(entityManager);
        IdGenerator idGenerator = () -> UUID.randomUUID().toString();
        ModelMapper modelMapper = new ModelMapper();
        CmsRouteJPAdapterRepository cmsRouteJPAdapterRepository = new CmsRouteJPAdapterRepository(
                factory.getRepository(CmsRouteJPARepository.class), entityManager, modelMapper, idGenerator);
        CmsContentJPAdapterRepository cmsContentJPAdapterRepository = new CmsContentJPAdapterRepository(
                factory.getRepository(CmsContentJPARepository.class), entityManager, modelMapper, idGenerator);
        CmsContentRevisionJPAdapterRepository cmsContentRevisionJPAdapterRepository =
                new CmsContentRevisionJPAdapterRepository(
                        factory.getRepository(CmsContentRevisionJPARepository.class),
                        entityManager,
                        modelMapper,
                        idGenerator);
        EventPublisher eventPublisher = mock(EventPublisher.class);
        CmsContentService contentService = cmsContentService != null
                ? cmsContentService
                : new DefaultCmsContentService(
                        idGenerator,
                        cmsContentJPAdapterRepository,
                        cmsContentRevisionJPAdapterRepository,
                        null,
                        null,
                        null,
                        eventPublisher,
                        mock(CmsContentTaxonRepository.class),
                        mock(CmsContentPubEventRepository.class));
        return new DefaultCmsRouteService(
                idGenerator,
                cmsRouteJPAdapterRepository,
                cmsContentJPAdapterRepository,
                contentService,
                eventPublisher);
    }

    /** 독립 엔티티 매니저에서 커밋·롤백을 수행하고 항상 자원을 닫는다. */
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
}
