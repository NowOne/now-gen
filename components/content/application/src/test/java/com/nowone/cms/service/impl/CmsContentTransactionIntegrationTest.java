package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsRoute;
import com.nowone.cms.persistence.CmsContentPubEventRepository;
import com.nowone.cms.persistence.jpa.CmsCommentJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsContentJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsContentReviewJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsContentRevisionJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsContentTaxonJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsRouteJPAdapterRepository;
import com.nowone.cms.persistence.jpa.entity.CmsBoardEntity;
import com.nowone.cms.persistence.jpa.entity.CmsCommentEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentBoardEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentPubEventEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentReviewEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentRevisionEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentTaxonEntity;
import com.nowone.cms.persistence.jpa.entity.CmsRouteEntity;
import com.nowone.cms.persistence.jpa.entity.CmsTaxonEntity;
import com.nowone.cms.persistence.jpa.repository.CmsContentJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsContentReviewJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsContentRevisionJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsContentTaxonJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsRouteJPARepository;
import com.nowone.cms.service.CmsStaffAccess;
import com.nowone.cms.service.CmsStaffComments;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;

/**
 * 콘텐츠 저장 경로의 트랜잭션 원자성 검증.
 *
 * <p>실제 H2 인메모리 DB 와 실제 JPA 어댑터를 사용해, 저장 도중 실패했을 때 리비전과 포인터가
 * 함께 롤백되는지, 실패한 저장이 버전 번호를 소비하지 않는지 확인한다.</p>
 *
 * <p>저장소에는 공용 JPA 테스트 헬퍼가 없어 이 테스트가 H2 세션 팩토리를 직접 구성한다.
 * 운영 DB 와 동일한 트랜잭션·잠금 동작이라고 단정하지 않는다.</p>
 */
class CmsContentTransactionIntegrationTest {

    private static final String COMP_OID = "company-1";

    private static final String USER_OID = "user-1";

    private EntityManagerFactory entityManagerFactory;

    private AtomicInteger oidSequence;

    @BeforeEach
    void setUp() {
        String jdbcUrl = "jdbc:h2:mem:cms_svc_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";

        Configuration configuration = new Configuration()
                .setProperty("hibernate.connection.url", jdbcUrl)
                .setProperty("hibernate.connection.username", "sa")
                .setProperty("hibernate.connection.password", "")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop");

        configuration.addAnnotatedClass(CmsContentEntity.class);
        configuration.addAnnotatedClass(CmsCommentEntity.class);
        configuration.addAnnotatedClass(CmsContentRevisionEntity.class);
        configuration.addAnnotatedClass(CmsContentReviewEntity.class);
        configuration.addAnnotatedClass(CmsContentTaxonEntity.class);
        configuration.addAnnotatedClass(CmsTaxonEntity.class);
        configuration.addAnnotatedClass(CmsRouteEntity.class);
        configuration.addAnnotatedClass(CmsBoardEntity.class);
        configuration.addAnnotatedClass(CmsContentPubEventEntity.class);
        configuration.addAnnotatedClass(CmsContentBoardEntity.class);

        entityManagerFactory = configuration.buildSessionFactory();
        oidSequence = new AtomicInteger();
    }

    @AfterEach
    void tearDown() {
        entityManagerFactory.close();
    }

    /** 서로 다른 글과 두 단계 답글을 시도해 부모 경계를 확인하고 삭제 후 답글만 보존되는지 검증한다. */
    @Test
    void staffComments() {
        inTransaction(em -> {
            DefaultCmsContentService service = service(em);
            String oid = service.add(command(null)).getOid();
            service.publishImmediately(oid, USER_OID);
            linkBoard(em, oid, "team", "STAFF_DEPT");
            CmsContentJPAdapterRepository posts = new CmsContentJPAdapterRepository(
                    createRepository(em, CmsContentJPARepository.class), em, new ModelMapper(), () -> "unused");
            CmsCommentJPAdapterRepository comments =
                    new CmsCommentJPAdapterRepository(em, () -> "c-" + oidSequence.incrementAndGet());
            CmsStaffAccess access = mock(CmsStaffAccess.class);
            when(access.rights("team")).thenReturn(new CmsStaffAccess.Rights(true, false, true));
            when(access.requireCreate(eq("team"), any())).thenReturn(USER_OID);
            when(access.requireOwner(eq("team"), any(), eq(USER_OID))).thenReturn(USER_OID);
            CmsStaffComments chat =
                    new DefaultCmsStaffComments(access, posts, comments, Optional.empty(), Optional.empty());
            for (String blank : List.of("   ", "\u00a0\u3000", "x".repeat(2001))) {
                assertThrows(CmException.class, () -> chat.save("team", oid, null, null, blank));
            }
            String parent = chat.save("team", oid, null, null, "처음");
            assertNull(comments.find("other", parent));
            String reply = chat.save("team", oid, null, parent, "답글");
            assertThrows(CmException.class, () -> chat.save("team", oid, null, reply, "두 단계"));
            assertThrows(CmException.class, () -> chat.save("team", oid, reply, parent, "부모 변경"));
            chat.save("team", oid, reply, null, "수정");
            chat.remove("team", oid, parent);
            em.flush();
            em.clear();
            assertThrows(CmException.class, () -> chat.save("team", oid, null, parent, "삭제 후"));
            List<CmsStaffComments.Comment> rows = chat.list("team", oid);
            assertEquals(2, rows.size());
            CmsStaffComments.Comment hidden = rows.stream()
                    .filter(row -> row.id().equals(parent))
                    .findFirst()
                    .orElseThrow();
            assertTrue(hidden.deleted());
            assertNull(hidden.author());
            assertNull(hidden.body());
            assertEquals(
                    "수정",
                    rows.stream()
                            .filter(row -> parent.equals(row.parentId()))
                            .findFirst()
                            .orElseThrow()
                            .body());
            chat.remove("team", oid, reply);
            assertTrue(chat.list("team", oid).isEmpty());
            when(access.rights("team")).thenReturn(new CmsStaffAccess.Rights(false, false, false));
            assertThrows(CmException.class, () -> chat.list("team", oid));
            return null;
        });
    }

    /** 사내 글 검색과 건수·상세는 모두 현재 게시본만 읽고 혼합 연결을 제외한다. */
    @Test
    void staffPosts() {
        inTransaction(em -> {
            DefaultCmsContentService service = service(em);
            CmsContent.DTO saved =
                    service.add(command(null).toBuilder().cntTitle("개발 100%").build());
            String oid = saved.getOid();
            service.publishImmediately(oid, USER_OID);
            CmsContentJPAdapterRepository adapter = new CmsContentJPAdapterRepository(
                    createRepository(em, CmsContentJPARepository.class), em, new ModelMapper(), () -> "unused");
            linkBoard(em, oid, "team", "STAFF_DEPT");
            assertEquals(1L, adapter.staffPosts("team", "", 0, 15).total());
            assertEquals(
                    "개발 100%",
                    adapter.staffPosts("team", "%", 0, 15).rows().getFirst().title());
            assertEquals(0L, adapter.staffPosts("team", "_", 0, 15).total());
            assertEquals("본문", adapter.staffPost("team", oid).body());
            assertNull(adapter.staffPost("all", oid));
            linkBoard(em, oid, "notice", "NOTICE");
            assertEquals(0L, adapter.staffPosts("team", "", 0, 15).total());
            assertNull(adapter.staffPost("team", oid));
            assertNull(adapter.staffPost("notice", oid));
            return null;
        });
    }

    /** 기존 데이터에 혼합 연결이 존재하는 상황도 재현할 수 있도록 매핑을 직접 추가한다. */
    private void linkBoard(EntityManager em, String oid, String boardOid, String type) {
        CmsBoardEntity board = new CmsBoardEntity();
        board.setOid(boardOid);
        board.setBoardName(boardOid);
        board.setBoardType(type);
        board.setItemStatus("ENABLED");
        em.persist(board);
        CmsContentBoardEntity mapping = new CmsContentBoardEntity();
        mapping.setOid("link-" + boardOid);
        mapping.setCntOid(oid);
        mapping.setBoardOid(boardOid);
        mapping.setPrimaryYn("N");
        mapping.setItemStatus("ENABLED");
        mapping.setSortOrder(1L);
        em.persist(mapping);
    }

    /** 파일 모듈 없는 실제 CMS와 H2에서 첨부 요청만 거부하고 정상 작성은 유지한다. */
    @Test
    void savesWithoutAttachmentModule() {
        assertThrows(ClassNotFoundException.class, () -> Class.forName("com.nowone.flm.service.FlmAttachService"));
        assertThrows(
                CmException.class,
                () -> inTransaction(em -> service(em)
                        .add(command(null).toBuilder().attachmentOid("group").build())));
        CmsContent.DTO saved = inTransaction(em -> service(em).add(command(null)));
        assertEquals("본문", inTransaction(em -> service(em).get(saved.getOid())).getCntBody());
        long count = inTransaction(em -> em.createQuery("select count(c) from CmsContentEntity c", Long.class)
                .getSingleResult());
        assertEquals(1L, count);
    }

    @Test
    void 저장이_성공하면_콘텐츠와_리비전과_포인터가_모두_남는다() {
        CmsContent.DTO saved =
                inTransaction(entityManager -> service(entityManager).add(command(null)));

        assertNotNull(saved);
        assertNotNull(saved.getOid());
        assertNotNull(saved.getDraftRevOid());
        assertNull(saved.getLiveRevOid());
        assertEquals(CmsConst.ContentStatus.DRAFT, saved.getCntStatus());
        assertEquals("본문", saved.getCntBody());

        List<CmsContentRevisionEntity> revisions = inTransaction(entityManager -> entityManager
                .createQuery(
                        "select r from CmsContentRevisionEntity r where r.cntOid = :cntOid order by r.versionNo asc",
                        CmsContentRevisionEntity.class)
                .setParameter("cntOid", saved.getOid())
                .getResultList());

        assertEquals(1, revisions.size());
        assertEquals(1, revisions.get(0).getVersionNo());
        assertEquals(saved.getDraftRevOid(), revisions.get(0).getOid());
    }

    @Test
    void 수정_저장이_성공하면_이전_리비전이_남고_버전번호가_증가한다() {
        CmsContent.DTO created =
                inTransaction(entityManager -> service(entityManager).add(command(null)));

        CmsContent.DTO updated = inTransaction(entityManager -> service(entityManager)
                .edit(command(created.getOid()).toBuilder()
                        .draftRevOid(created.getDraftRevOid())
                        .build()));

        assertNotEquals(created.getDraftRevOid(), updated.getDraftRevOid());

        List<CmsContentRevisionEntity> revisions = inTransaction(entityManager -> entityManager
                .createQuery(
                        "select r from CmsContentRevisionEntity r where r.cntOid = :cntOid order by r.versionNo asc",
                        CmsContentRevisionEntity.class)
                .setParameter("cntOid", created.getOid())
                .getResultList());

        assertEquals(
                List.of(1, 2),
                revisions.stream().map(CmsContentRevisionEntity::getVersionNo).toList());
        assertEquals(updated.getDraftRevOid(), revisions.get(1).getOid());
    }

    @Test
    void 저장_도중_실패하면_리비전_insert까지_롤백된다() {
        // 서비스가 처음 발급할 OID 와 같은 OID 를 가진 콘텐츠를 미리 넣어 콘텐츠 insert 가 PK 충돌하도록 만든다.
        inTransaction(entityManager -> {
            CmsContentEntity entity = new CmsContentEntity();
            entity.setOid("oid-1");
            entity.setCntType("POST");
            entity.setCntStatus(CmsConst.ContentStatus.DRAFT);
            entity.setCntTitle("선점된 제목");
            entity.setOwnerUserOid(USER_OID);
            entityManager.persist(entity);
            entityManager.flush();
            return null;
        });

        assertThrows(
                RuntimeException.class,
                () -> inTransaction(entityManager -> service(entityManager).add(command(null))));

        long revisionCount = inTransaction(entityManager -> {
            CmsContentRevisionJPARepository repository =
                    createRepository(entityManager, CmsContentRevisionJPARepository.class);

            return repository.count();
        });

        long contentCount = inTransaction(entityManager -> {
            CmsContentJPARepository repository = createRepository(entityManager, CmsContentJPARepository.class);

            return repository.count();
        });

        assertEquals(0, revisionCount, "리비전 insert 가 롤백되지 않았다");
        assertEquals(1, contentCount, "미리 넣은 콘텐츠 행만 남아야 한다");
    }

    @Test
    void 실패한_저장은_버전번호를_소비하지_않는다() {
        CmsContent.DTO created =
                inTransaction(entityManager -> service(entityManager).add(command(null)));

        // 두 번째 저장은 예상 draft 불일치로 거부된다.
        assertThrows(
                RuntimeException.class,
                () -> inTransaction(entityManager -> service(entityManager)
                        .edit(command(created.getOid()).toBuilder()
                                .draftRevOid("draft-mismatch")
                                .build())));

        // 거부된 저장이 버전 번호를 소비하지 않았는지 다음 저장으로 확인한다.
        CmsContent.DTO retried = inTransaction(entityManager -> service(entityManager)
                .edit(command(created.getOid()).toBuilder()
                        .draftRevOid(created.getDraftRevOid())
                        .build()));

        List<CmsContentRevisionEntity> revisions = inTransaction(entityManager -> entityManager
                .createQuery(
                        "select r from CmsContentRevisionEntity r where r.cntOid = :cntOid order by r.versionNo asc",
                        CmsContentRevisionEntity.class)
                .setParameter("cntOid", created.getOid())
                .getResultList());

        assertEquals(
                List.of(1, 2),
                revisions.stream().map(CmsContentRevisionEntity::getVersionNo).toList());
        assertEquals(retried.getDraftRevOid(), revisions.get(1).getOid());
    }

    @Test
    void 발행_전환은_서비스중_포인터와_게시_상태를_한_번에_바꾼다() {
        CmsContent.DTO created =
                inTransaction(entityManager -> service(entityManager).add(command(null)));

        inTransaction(entityManager -> {
            CmsContentJPARepository repository = createRepository(entityManager, CmsContentJPARepository.class);
            CmsContentEntity entity = repository.findById(created.getOid()).orElseThrow();
            entity.setCntStatus(CmsConst.ContentStatus.REVIEW);
            entityManager.flush();
            return null;
        });

        CmsContent.DTO published = inTransaction(
                entityManager -> service(entityManager).publishRevision(created.getOid(), created.getDraftRevOid()));

        assertEquals(created.getDraftRevOid(), published.getLiveRevOid());
        assertEquals(CmsConst.ContentStatus.PUBLISHED, published.getCntStatus());
    }

    // SCENE 발행·버전 고정·라우트 실행(Stage 3) ==========================================

    /** 실행 가능한 최소 정상 Scene JSON. */
    private static final String RUNNABLE_SCENE = """
            {
              "schemaVersion": "1.0", "id": "virtual-shop", "name": "가상 쇼핑몰",
              "scene": {
                "world": {"width": 30, "height": 20},
                "viewport": {"width": 1920, "height": 1080},
                "projection": {"type": "isometric"}
              },
              "assets": [{"id": "bg", "type": "image", "url": "/assets/bg.webp"}],
              "objects": [{"id": "background", "visual": {"type": "image", "asset": "bg"}}]
            }
            """;

    /** 불완전 초안 Scene JSON. 작성용 검증은 통과하지만 실행용 기준으로는 실행 불가이다. */
    private static final String INCOMPLETE_SCENE = """
            {"schemaVersion": "1.0", "id": "draft", "objects": [{"id": "only-object"}]}
            """;

    /** SCENE 발행은 실행용 검증 통과본을 고정하고 라우트가 그 본문을 서비스한다. */
    @Test
    void SCENE_발행은_통과본을_고정하고_라우트가_서비스한다() {
        CmsContent.DTO created =
                inTransaction(entityManager -> service(entityManager).add(sceneCommand(null, RUNNABLE_SCENE, null)));
        라우트_행을_연결한다(created.getOid());
        리뷰_상태로_바꾼다(created.getOid());

        CmsContent.DTO published = inTransaction(
                entityManager -> service(entityManager).publishRevision(created.getOid(), created.getDraftRevOid()));

        assertEquals(created.getDraftRevOid(), published.getLiveRevOid());
        assertEquals(CmsConst.ContentStatus.PUBLISHED, published.getCntStatus());

        // 라우트 해석은 서비스중 리비전의 고정 본문을 그대로 반환한다(버전 고정·바이트 안정).
        CmsRoute.ResolveResult resolved = inTransaction(entityManager ->
                routeService(entityManager, service(entityManager)).resolve("ko-kr", "/scene/live"));

        assertEquals(created.getOid(), resolved.getContent().getOid());
        assertEquals(RUNNABLE_SCENE, resolved.getContent().getCntBody());
    }

    /** SCENE 실행 불가 정의는 발행에서 거부되고 기존 서비스중 리비전·본문은 유지된다. */
    @Test
    void SCENE_실행_불가_정의는_발행에서_거부되고_기존_서비스본을_유지한다() {
        CmsContent.DTO first =
                inTransaction(entityManager -> service(entityManager).add(sceneCommand(null, RUNNABLE_SCENE, null)));
        라우트_행을_연결한다(first.getOid());
        리뷰_상태로_바꾼다(first.getOid());

        CmsContent.DTO published = inTransaction(
                entityManager -> service(entityManager).publishRevision(first.getOid(), first.getDraftRevOid()));

        // 새 작업: 실행 불가 초안(작성용 검증만 통과)을 다음 리비전으로 저장한다.
        CmsContent.DTO second = inTransaction(entityManager ->
                service(entityManager).edit(sceneCommand(first.getOid(), INCOMPLETE_SCENE, first.getDraftRevOid())));
        리뷰_상태로_바꾼다(first.getOid());

        CmException exception = assertThrows(
                CmException.class,
                () -> inTransaction(entityManager ->
                        service(entityManager).publishRevision(first.getOid(), second.getDraftRevOid())));

        assertEquals(CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(), exception.getErrorId());

        // 기존 서비스중 리비전 포인터와 고정 본문은 그대로 유지된다.
        CmsContent.DTO live =
                inTransaction(entityManager -> service(entityManager).getLiveContent(first.getOid()));

        assertEquals(published.getLiveRevOid(), live.getLiveRevOid());
        assertEquals(RUNNABLE_SCENE, live.getCntBody());

        CmsRoute.ResolveResult resolved = inTransaction(entityManager ->
                routeService(entityManager, service(entityManager)).resolve("ko-kr", "/scene/live"));

        assertEquals(RUNNABLE_SCENE, resolved.getContent().getCntBody());
    }

    /**
     * 라우트 행을 콘텐츠에 연결한다.
     *
     * @param cntOid 대상 콘텐츠 OID
     */
    private void 라우트_행을_연결한다(String cntOid) {
        inTransaction(entityManager -> {
            CmsRouteEntity route = new CmsRouteEntity();
            route.setOid("route-scene-1");
            route.setCntOid(cntOid);
            route.setCntLocale("ko-kr");
            route.setCntPath("/scene/live");
            route.setPrimaryYn("Y");
            route.setItemStatus("ENABLED");
            entityManager.persist(route);
            return null;
        });
    }

    /**
     * 콘텐츠 상태를 리뷰중으로 바꾼다. 발행 전환(REVIEW → PUBLISHED) 전 상태를 맞추기 위해서다.
     *
     * @param cntOid 대상 콘텐츠 OID
     */
    private void 리뷰_상태로_바꾼다(String cntOid) {
        inTransaction(entityManager -> {
            CmsContentJPARepository repository = createRepository(entityManager, CmsContentJPARepository.class);
            CmsContentEntity entity = repository.findById(cntOid).orElseThrow();
            entity.setCntStatus(CmsConst.ContentStatus.REVIEW);
            entityManager.flush();
            return null;
        });
    }

    /**
     * 실제 어댑터로 구성한 라우트 서비스를 만든다.
     *
     * @param entityManager 엔티티 매니저
     * @param contentService 실제 콘텐츠 서비스(서비스중 본문 조회에 사용)
     * @return 라우트 서비스
     */
    private DefaultCmsRouteService routeService(EntityManager entityManager, DefaultCmsContentService contentService) {
        CmsRouteJPARepository routeRepository = createRepository(entityManager, CmsRouteJPARepository.class);
        CmsContentJPARepository contentRepository = createRepository(entityManager, CmsContentJPARepository.class);

        IdGenerator idGenerator = () -> "oid-" + oidSequence.incrementAndGet();
        ModelMapper modelMapper = new ModelMapper();
        EventPublisher eventPublisher = new EventPublisher() {
            @Override
            public <E extends com.nowone.cm.event.abst.AbstractEvent<?>> void publish(E event) {
                // 테스트에서는 발행만 기록한다.
            }
        };

        CmsRouteJPAdapterRepository routeAdapter =
                new CmsRouteJPAdapterRepository(routeRepository, entityManager, modelMapper, idGenerator);
        CmsContentJPAdapterRepository contentAdapter =
                new CmsContentJPAdapterRepository(contentRepository, entityManager, modelMapper, idGenerator);

        return new DefaultCmsRouteService(idGenerator, routeAdapter, contentAdapter, contentService, eventPublisher);
    }

    /**
     * SCENE 저장 명령을 만든다.
     *
     * @param contentOid 콘텐츠 OID. 최초 저장이면 null
     * @param sceneBody Scene JSON 본문
     * @param draftRevOid 편집 시작 시점의 작업중 리비전 OID. 최초 저장이면 null
     * @return 저장 명령
     */
    private CmsContent.DTO sceneCommand(String contentOid, String sceneBody, String draftRevOid) {
        return CmsContent.DTO
                .builder()
                .oid(contentOid)
                .compOid(COMP_OID)
                .ownerUserOid(USER_OID)
                .cntType(CmsConst.ContentType.SCENE)
                .cntTitle("씬 제목")
                .cntBody(sceneBody)
                .draftRevOid(draftRevOid)
                .build();
    }

    /**
     * 트랜잭션 안에서 작업을 수행한다.
     *
     * @param work 트랜잭션 안에서 수행할 작업
     * @param <R> 작업 결과 타입
     * @return 작업 결과
     */
    private <R> R inTransaction(java.util.function.Function<EntityManager, R> work) {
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
     * 실제 어댑터로 구성한 콘텐츠 서비스를 만든다.
     *
     * @param entityManager 엔티티 매니저
     * @return 콘텐츠 서비스
     */
    private DefaultCmsContentService service(EntityManager entityManager) {
        CmsContentJPARepository contentRepository = createRepository(entityManager, CmsContentJPARepository.class);
        CmsContentRevisionJPARepository revisionRepository =
                createRepository(entityManager, CmsContentRevisionJPARepository.class);
        CmsContentReviewJPARepository reviewRepository =
                createRepository(entityManager, CmsContentReviewJPARepository.class);
        CmsContentTaxonJPARepository taxonRepository =
                createRepository(entityManager, CmsContentTaxonJPARepository.class);

        IdGenerator idGenerator = () -> "oid-" + oidSequence.incrementAndGet();
        ModelMapper modelMapper = new ModelMapper();
        EventPublisher eventPublisher = new EventPublisher() {
            @Override
            public <E extends com.nowone.cm.event.abst.AbstractEvent<?>> void publish(E event) {
                // 테스트에서는 발행만 기록한다.
            }
        };

        CmsContentJPAdapterRepository contentAdapter =
                new CmsContentJPAdapterRepository(contentRepository, entityManager, modelMapper, idGenerator);
        CmsContentRevisionJPAdapterRepository revisionAdapter =
                new CmsContentRevisionJPAdapterRepository(revisionRepository, entityManager, modelMapper, idGenerator);
        CmsContentReviewJPAdapterRepository reviewAdapter =
                new CmsContentReviewJPAdapterRepository(reviewRepository, entityManager, modelMapper, idGenerator);
        CmsContentTaxonJPAdapterRepository taxonAdapter =
                new CmsContentTaxonJPAdapterRepository(taxonRepository, entityManager, modelMapper, idGenerator);

        DefaultCmsContentRevisionService revisionService =
                new DefaultCmsContentRevisionService(idGenerator, revisionAdapter, eventPublisher);

        DefaultCmsContentReviewService reviewService =
                new DefaultCmsContentReviewService(idGenerator, reviewAdapter, eventPublisher);

        return new DefaultCmsContentService(
                idGenerator,
                contentAdapter,
                revisionAdapter,
                reviewAdapter,
                revisionService,
                reviewService,
                eventPublisher,
                taxonAdapter,
                org.mockito.Mockito.mock(CmsContentPubEventRepository.class));
    }

    /**
     * Spring Data 리포지토리를 만든다.
     *
     * @param entityManager 엔티티 매니저
     * @param repositoryInterface 리포지토리 인터페이스
     * @param <R> 리포지토리 타입
     * @return 생성된 리포지토리
     */
    private <R> R createRepository(EntityManager entityManager, Class<R> repositoryInterface) {
        JpaRepositoryFactory repositoryFactory = new JpaRepositoryFactory(entityManager);

        return repositoryFactory.getRepository(repositoryInterface);
    }

    /**
     * 저장 명령을 만든다.
     *
     * @param contentOid 콘텐츠 OID. 최초 저장이면 null
     * @return 저장 명령
     */
    private CmsContent.DTO command(String contentOid) {
        return CmsContent.DTO
                .builder()
                .oid(contentOid)
                .compOid(COMP_OID)
                .ownerUserOid(USER_OID)
                .cntType("POST")
                .cntTitle("제목")
                .cntSummary("요약")
                .cntBody("본문")
                // 편집 시에는 편집 시작 시점의 draft 를 전달해야 한다. 최초 저장은 draft 가 없다.
                .draftRevOid(contentOid == null ? null : "draft-1")
                .build();
    }

    @Test
    void 저장은_컴퓨터가_생성한_oid를_사용한다() {
        CmsContent.DTO saved =
                inTransaction(entityManager -> service(entityManager).add(command(null)));

        assertTrue(saved.getOid().startsWith("oid-"));
        assertEquals(CmConst.ItemStatus.ENABLED, saved.getItemStatus());
    }

    @Test
    void 리뷰_제출은_상태와_이력을_한_트랜잭션으로_남긴다() {
        CmsContent.DTO created =
                inTransaction(entityManager -> service(entityManager).add(command(null)));

        CmsContent.DTO submitted =
                inTransaction(entityManager -> service(entityManager).submitReview(created.getOid(), USER_OID));

        assertEquals(CmsConst.ContentStatus.REVIEW, submitted.getCntStatus());
        assertEquals(created.getDraftRevOid(), submitted.getDraftRevOid());
        assertEquals(created.getLiveRevOid(), submitted.getLiveRevOid());

        List<CmsContentReviewEntity> reviews = inTransaction(entityManager -> entityManager
                .createQuery(
                        "select r from CmsContentReviewEntity r where r.cntOid = :cntOid"
                                + " order by r.insertTime asc, r.oid asc",
                        CmsContentReviewEntity.class)
                .setParameter("cntOid", created.getOid())
                .getResultList());

        assertEquals(1, reviews.size());
        assertEquals(CmsConst.ReviewType.SUBMIT, reviews.get(0).getReviewType());
        assertEquals(USER_OID, reviews.get(0).getReviewerOid());
        assertEquals(CmsConst.ContentStatus.DRAFT, reviews.get(0).getFromStatus());
        assertEquals(CmsConst.ContentStatus.REVIEW, reviews.get(0).getToStatus());
    }

    @Test
    void 리뷰_이력_insert_가_실패하면_상태_전환도_롤백된다() {
        CmsContent.DTO created =
                inTransaction(entityManager -> service(entityManager).add(command(null)));

        // 서비스가 다음에 발급할 OID 를 선점해 리뷰 이력 insert 가 PK 충돌하도록 만든다.
        String reservedOid = nextOid();
        inTransaction(entityManager -> {
            CmsContentReviewEntity entity = new CmsContentReviewEntity();
            entity.setOid(reservedOid);
            entity.setCntOid(created.getOid());
            entity.setReviewType(CmsConst.ReviewType.SUBMIT);
            entityManager.persist(entity);
            entityManager.flush();
            return null;
        });

        assertThrows(
                RuntimeException.class,
                () -> inTransaction(entityManager -> service(entityManager).submitReview(created.getOid(), USER_OID)));

        String status = inTransaction(entityManager -> {
            CmsContentJPARepository repository = createRepository(entityManager, CmsContentJPARepository.class);

            return repository.findById(created.getOid()).orElseThrow().getCntStatus();
        });

        assertEquals(CmsConst.ContentStatus.DRAFT, status, "리뷰 이력 insert 실패 시 상태 전환이 롤백되지 않았다");
    }

    @Test
    void 동시_리뷰_제출은_이력을_하나만_남긴다() throws Exception {
        CmsContent.DTO created =
                inTransaction(entityManager -> service(entityManager).add(command(null)));

        int threadCount = 2;
        CyclicBarrier barrier = new CyclicBarrier(threadCount);
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        List<Boolean> succeeded = new ArrayList<>();
        try {
            List<Future<Boolean>> futures = new ArrayList<>();
            for (int i = 0; i < threadCount; i++) {
                futures.add(executor.submit(() -> submitReview(barrier, created.getOid())));
            }

            for (Future<Boolean> future : futures) {
                succeeded.add(future.get(30, TimeUnit.SECONDS));
            }
        } finally {
            executor.shutdownNow();
        }

        long succeededCount = succeeded.stream().filter(Boolean::booleanValue).count();

        assertTrue(succeededCount <= 1, "성공한 제출이 하나를 넘었다: " + succeeded);

        long reviewCount = inTransaction(entityManager -> {
            CmsContentReviewJPARepository repository =
                    createRepository(entityManager, CmsContentReviewJPARepository.class);

            return repository.count();
        });

        assertTrue(reviewCount <= 1, "리뷰 이력이 하나를 넘었다: " + reviewCount);
        assertEquals(succeededCount, reviewCount, "성공한 제출 수와 남은 이력 수가 다르다");
    }

    /**
     * 동시 시작을 맞추고 리뷰를 제출한다.
     *
     * @param barrier 동시 시작을 맞추는 장벽
     * @param contentOid 대상 콘텐츠 OID
     * @return 제출에 성공했으면 true
     */
    private boolean submitReview(CyclicBarrier barrier, String contentOid) {
        try {
            barrier.await(30, TimeUnit.SECONDS);

            inTransaction(entityManager -> service(entityManager).submitReview(contentOid, USER_OID));
            return true;
        } catch (Exception e) {
            // 잠금 대기 시간 초과나 상태 불일치로 실패한 경우다.
            return false;
        }
    }

    /**
     * 다음에 발급될 OID 를 미리 계산한다.
     *
     * @return 다음 OID
     */
    private String nextOid() {
        return "oid-" + (oidSequence.get() + 1);
    }

    /** 동일 공개 주소로 접근해 검토 전후와 이전 버전 복원 결과를 편집용 본문과 비교한다. */
    @Test
    void preservesPublicRouteUntilApprovalAndRestoresAsDraft() {
        CmsContent.DTO first = inTransaction(em -> service(em).add(command(null)));
        String oid = first.getOid();
        라우트_행을_연결한다(oid);
        inTransaction(em -> service(em).submitReview(oid, USER_OID));
        inTransaction(em -> service(em).approveReview(oid, "reviewer", "approved"));
        CmsContent.DTO second = inTransaction(em -> service(em)
                .edit(first.toBuilder().cntTitle("새 제목").cntBody("수정본").build()));
        compareRoute("수정본", "본문");
        inTransaction(em -> service(em).submitReview(oid, USER_OID));
        compareRoute("수정본", "본문");
        inTransaction(em -> service(em).approveReview(oid, "reviewer", "approved"));
        compareRoute("수정본", "수정본");
        assertThrows(
                CmException.class, () -> inTransaction(em -> service(em).approveReview(oid, "reviewer", "duplicate")));
        assertEquals(4, (int) inTransaction(em -> service(em).listReviews(oid).size()));
        assertThrows(
                CmException.class,
                () -> inTransaction(
                        em -> service(em).restore(oid, first.getDraftRevOid(), first.getDraftRevOid(), USER_OID)));
        CmsContent.DTO restored = inTransaction(
                em -> service(em).restore(oid, first.getDraftRevOid(), second.getDraftRevOid(), USER_OID));
        assertEquals(second.getDraftRevOid(), restored.getLiveRevOid());
        assertEquals(CmsConst.ContentStatus.DRAFT, restored.getCntStatus());
        assertNotEquals(first.getDraftRevOid(), restored.getDraftRevOid());
        compareRoute("본문", "수정본");
        inTransaction(em -> service(em).submitReview(oid, USER_OID));
        inTransaction(em -> service(em).approveReview(oid, "reviewer", "restored"));
        compareRoute("본문", "본문");
        assertEquals(
                List.of("본문", "수정본", "본문"),
                inTransaction(em -> service(em).listRevisions(oid).stream()
                        .map(rev -> rev.getCntBody())
                        .toList()));
    }

    /** 발행 후 휴지통에 넣은 글을 두 번 복구해도 공개 포인터나 이전 삭제 요청이 살아나면 안 된다. */
    @Test
    void recoverPrivateDraft() {
        CmsContent.DTO first = inTransaction(em -> service(em).add(command(null)));
        String oid = first.getOid();
        CmsContent.DTO published = inTransaction(em -> service(em).publishImmediately(oid, USER_OID));
        String draft = published.getDraftRevOid();
        assertThrows(
                CmException.class,
                () -> inTransaction(em -> service(em).trash(oid, "wrong", published.getUpdateTime(), USER_OID)));
        CmsContent.DTO deleted =
                inTransaction(em -> service(em).trash(oid, draft, published.getUpdateTime(), USER_OID));
        assertNull(inTransaction(em -> service(em).getLiveContent(oid)));
        CmsContent.DTO recovered =
                inTransaction(em -> service(em).recover(oid, draft, deleted.getUpdateTime(), USER_OID));
        assertNull(recovered.getDeleteTime());
        assertNull(recovered.getLiveRevOid());
        assertEquals("DRAFT", recovered.getCntStatus());
        assertEquals("ENABLED", recovered.getItemStatus());
        assertEquals(draft, recovered.getDraftRevOid());
        CmsContent.DTO again = inTransaction(em -> service(em).trash(oid, draft, recovered.getUpdateTime(), USER_OID));
        assertThrows(
                CmException.class,
                () -> inTransaction(em -> service(em).recover(oid, draft, deleted.getUpdateTime(), USER_OID)));
        라우트_행을_연결한다(oid);
        inTransaction(em -> {
            em.find(CmsRouteEntity.class, "route-scene-1").setItemStatus("DISABLED");
            return null;
        });
        assertThrows(
                CmException.class,
                () -> inTransaction(em -> service(em).recover(oid, draft, again.getUpdateTime(), USER_OID)));
        assertNull(inTransaction(em -> service(em).getLiveContent(oid)));
    }

    private void compareRoute(String editor, String visitor) {
        inTransaction(em -> {
            DefaultCmsContentService content = service(em);
            CmsRoute.ResolveResult route = routeService(em, content).resolve("ko-kr", "/scene/live");
            assertEquals(visitor, route.getContent().getCntBody());
            assertEquals(editor, content.getContent(route.getContent().getOid()).getCntBody());
            return null;
        });
    }
}
