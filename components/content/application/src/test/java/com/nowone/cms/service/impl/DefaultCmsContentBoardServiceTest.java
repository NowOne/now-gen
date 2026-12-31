package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.dto.CmsBoard;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentBoard;
import com.nowone.cms.persistence.CmsContentBoardRepository;
import com.nowone.cms.persistence.CmsContentRepository;
import com.nowone.cms.persistence.jpa.CmsBoardJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsContentBoardJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsContentJPAdapterRepository;
import com.nowone.cms.persistence.jpa.entity.CmsBoardEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentBoardEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentEntity;
import com.nowone.cms.persistence.jpa.repository.CmsBoardJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsContentBoardJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsContentJPARepository;
import com.nowone.cms.service.CmsBoardService;
import com.nowone.cms.service.CmsContentBoardService;
import com.nowone.cms.service.CmsContentService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.modelmapper.ModelMapper;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;

/** 실제 H2·세 JPA 어댑터·선언적 트랜잭션으로 매핑 계약을 검증한다. */
class DefaultCmsContentBoardServiceTest {
    private EntityManagerFactory entityManagerFactory;
    private CmsContentBoardService cmsContentBoardService;
    private CmsContentBoardRepository cmsContentBoardRepository;
    private CmsBoardService cmsBoardService;
    private CmsContentService cmsContentService;
    private EventPublisher eventPublisher;

    /** 각 테스트에 독립 스키마와 실제 콘텐츠 row lock을 사용하는 서비스 프록시를 구성한다. */
    @BeforeEach
    void 준비한다() {
        entityManagerFactory = new Configuration()
                .setProperty(
                        "hibernate.connection.url", "jdbc:h2:mem:mapping_" + UUID.randomUUID() + ";LOCK_TIMEOUT=20000")
                .setProperty("hibernate.connection.username", "sa")
                .setProperty("hibernate.connection.password", "")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop")
                .addAnnotatedClass(CmsBoardEntity.class)
                .addAnnotatedClass(CmsContentEntity.class)
                .addAnnotatedClass(CmsContentBoardEntity.class)
                .buildSessionFactory();
        EntityManager entityManager = SharedEntityManagerCreator.createSharedEntityManager(entityManagerFactory);
        JpaRepositoryFactory factory = new JpaRepositoryFactory(entityManager);
        IdGenerator idGenerator = () -> UUID.randomUUID().toString();
        eventPublisher = mock(EventPublisher.class);
        CmsBoardJPAdapterRepository cmsBoardJPAdapterRepository = new CmsBoardJPAdapterRepository(
                factory.getRepository(CmsBoardJPARepository.class),
                entityManager,
                new ModelMapper(),
                idGenerator,
                BoardTestSupport.parentStatusSql(),
                "",
                BoardTestSupport.changeStatusSql(),
                BoardTestSupport.childrenPathSql());
        cmsBoardService = proxy(new DefaultCmsBoardService(idGenerator, cmsBoardJPAdapterRepository, eventPublisher));
        CmsContentRepository cmsContentRepository = proxy(new CmsContentJPAdapterRepository(
                factory.getRepository(CmsContentJPARepository.class), entityManager, new ModelMapper(), idGenerator));
        cmsContentBoardRepository = proxy(new CmsContentBoardJPAdapterRepository(
                factory.getRepository(CmsContentBoardJPARepository.class),
                entityManager,
                new ModelMapper(),
                idGenerator));
        cmsContentService = mock(CmsContentService.class);
        cmsContentBoardService = proxy(new DefaultCmsContentBoardService(
                idGenerator,
                cmsContentBoardRepository,
                cmsContentRepository,
                cmsBoardService,
                cmsContentService,
                eventPublisher));
        content("content", "company");
        board("first", "company");
        board("second", "company");
        clearInvocations(eventPublisher);
    }

    /** 실제 연결·스키마 자원을 닫는다. */
    @AfterEach
    void 정리한다() {
        entityManagerFactory.close();
    }

    @Test
    void 연결과_즉시발행은_같은_트랜잭션에서_처리한다() {
        CmsContentBoard.DTO saved = cmsContentBoardService.connectAndPublish("content", "first", null, "operator-1");

        assertEquals("ENABLED", saved.getItemStatus());
        assertEquals("N", saved.getPrimaryYn());
        assertNotNull(saved.getOid());

        // 연결 후 곧바로 콘텐츠를 live 로 전환한다.
        verify(cmsContentService).publishImmediately("content", "operator-1");
        assertEquals(1L, count());
    }

    @Test
    void 신규연결은_기본값과_ADD이벤트를_사용한다() {
        CmsContentBoard.DTO saved = connect("first", null);
        assertEquals("ENABLED", saved.getItemStatus());
        assertEquals("N", saved.getPrimaryYn());
        assertEquals(0L, saved.getSortOrder());
        assertNotNull(saved.getOid());
        verify(eventPublisher).publish(any(CmsContentBoard.Event.class));
    }

    @Test
    void 활성중복은_사전검사와_DB_UNIQUE가_같은_코드다() {
        CmsContentBoard.DTO first = connect("first", null);
        // 확정 계약: 활성 중복은 멱등 성공이 아니라 ALREADY_REGISTERED_VALUE이다.
        error(CmErrorCode.ALREADY_REGISTERED_VALUE, () -> connect("first", "Y"));
        // 서비스를 우회해 사전 검사가 없는 DB 경로에서도 같은 코드로 수렴한다.
        error(
                CmErrorCode.ALREADY_REGISTERED_VALUE,
                () -> cmsContentBoardRepository.add(
                        first.toBuilder().oid("duplicate").build()));
        assertEquals(1L, count());
        assertEquals("N", mapping("first").getPrimaryYn());
    }

    @Test
    void 해제는_물리삭제가_아니고_복구는_같은행과_정렬을_유지한다() {
        CmsContentBoard.DTO first = connect("first", "Y");
        cmsContentBoardService.reorder("content", "first", 17L);
        CmsContentBoard.DTO disabled = cmsContentBoardService.unlink("content", "first");
        assertEquals("DISABLED", disabled.getItemStatus());
        assertEquals("N", disabled.getPrimaryYn());
        assertEquals(1L, count());
        // 확정 계약: DISABLED만 기존 PK로 복구하며 sortOrder 없는 connect는 기존 값을 유지한다.
        CmsContentBoard.DTO restored = connect("first", null);
        assertEquals(first.getOid(), restored.getOid());
        assertEquals("ENABLED", restored.getItemStatus());
        assertEquals(17L, restored.getSortOrder());
        assertEquals(1L, count());
    }

    @Test
    void 생성기본_add로_정렬을_명시한_복구는_기존행을_갱신한다() {
        CmsContentBoard.DTO first = connect("first", null);
        cmsContentBoardService.unlink("content", "first");
        CmsContentBoard.DTO restored = cmsContentBoardService.add(first.toBuilder()
                .oid("ignored-new-oid")
                .sortOrder(9L)
                .primaryYn("Y")
                .build());
        assertEquals(first.getOid(), restored.getOid());
        assertEquals(9L, restored.getSortOrder());
        assertEquals("Y", restored.getPrimaryYn());
        assertEquals(1L, count());
    }

    @Test
    void 연결과_대표지정과_복구는_콘텐츠당_대표한건을_유지한다() {
        connect("first", "Y");
        connect("second", "Y");
        assertEquals("N", mapping("first").getPrimaryYn());
        assertEquals("Y", mapping("second").getPrimaryYn());
        cmsContentBoardService.setPrimary("content", "first");
        assertEquals("Y", mapping("first").getPrimaryYn());
        assertEquals("N", mapping("second").getPrimaryYn());
        cmsContentBoardService.unlink("content", "second");
        error(CmErrorCode.INVALID_STATUS, () -> cmsContentBoardService.setPrimary("content", "second"));
        connect("second", "Y");
        assertEquals("N", mapping("first").getPrimaryYn());
        assertEquals(1, primaries("content").size());
    }

    @Test
    void 다른콘텐츠의_대표는_영향받지_않는다() {
        content("other-content", "company");
        cmsContentBoardService.connect("other-content", "first", "Y");
        connect("first", "Y");
        connect("second", "Y");
        assertEquals(1, primaries("other-content").size());
    }

    @Test
    void 목록은_활성만_정렬값_등록시각_oid순으로_반환한다() {
        for (String oid : List.of("a", "b", "c", "d", "hidden")) {
            content(oid, "company");
            cmsContentBoardService.add(CmsContentBoard.DTO
                    .builder()
                    .oid(oid)
                    .compOid("company")
                    .cntOid(oid)
                    .boardOid("first")
                    .sortOrder(1L)
                    .build());
        }
        cmsContentBoardService.unlink("hidden", "first");
        transaction(entityManager -> {
            for (String oid : List.of("a", "b", "c", "d")) {
                CmsContentBoardEntity entity = entityManager.find(CmsContentBoardEntity.class, oid);
                entity.setInsertTime("c".equals(oid) ? 5L : 10L);
                entity.setSortOrder("d".equals(oid) ? 0L : 1L);
            }
            return null;
        });
        assertEquals(
                List.of("d", "c", "a", "b"),
                cmsContentBoardService.listByBoard("first").stream()
                        .map(CmsContentBoard.DTO::getOid)
                        .toList());
        assertTrue(cmsContentBoardService.listByBoard("second").isEmpty());
    }

    @Test
    void 회사값이_달라도_콘텐츠와_게시판을_연결한다() {
        board("foreign", "other");
        content("foreign-content", "other");
        assertEquals(
                "ENABLED",
                cmsContentBoardService.connect("content", "foreign", null).getItemStatus());
        // 연결 테이블에는 회사 컬럼이 없으므로 DTO 호환 필드는 비어 있다.
        assertNull(
                cmsContentBoardService.connect("foreign-content", "first", null).getCompOid());
        assertEquals(1, cmsContentBoardService.listByBoard("foreign").size());
    }

    @Test
    void 콘텐츠와_게시판은_필수로_요구한다() {
        error(CmErrorCode.REQUIRED_ERROR, () -> cmsContentBoardService.connect(" ", "first", null));
        error(CmErrorCode.REQUIRED_ERROR, () -> cmsContentBoardService.unlink(null, "first"));
        error(CmErrorCode.REQUIRED_ERROR, () -> cmsContentBoardService.setPrimary("", "first"));
        error(CmErrorCode.REQUIRED_ERROR, () -> cmsContentBoardService.reorder(null, "first", 1L));
        error(CmErrorCode.REQUIRED_ERROR, () -> cmsContentBoardService.listByBoard(null));
    }

    @Test
    void 비활성게시판과_대상부재와_입력오류를_구별한다() {
        cmsBoardService.disable("second");
        error(CmErrorCode.INVALID_STATUS, () -> connect("second", null));
        error(CmErrorCode.DATA_NOT_FOUND, () -> cmsContentBoardService.connect("missing", "first", null));
        error(CmErrorCode.DATA_NOT_FOUND, () -> connect("missing", null));
        error(CmErrorCode.DATA_NOT_FOUND, () -> cmsContentBoardService.unlink("content", "first"));
        error(CmErrorCode.DATA_NOT_FOUND, () -> cmsContentBoardService.setPrimary("content", "first"));
        error(CmErrorCode.DATA_VALIDATE_ERROR, () -> connect("first", "X"));
        connect("first", null);
        error(CmErrorCode.DATA_VALIDATE_ERROR, () -> cmsContentBoardService.reorder("content", "first", -1L));
        error(CmErrorCode.REQUIRED_ERROR, () -> cmsContentBoardService.reorder("content", "first", null));
        assertEquals(0L, mapping("first").getSortOrder());
    }

    @Test
    void 동일콘텐츠_동시대표지정은_row_lock으로_직렬화된다() throws Exception {
        connect("first", null);
        connect("second", null);
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            Future<?> first = executor.submit(() -> {
                await(start);
                cmsContentBoardService.setPrimary("content", "first");
            });
            Future<?> second = executor.submit(() -> {
                await(start);
                cmsContentBoardService.setPrimary("content", "second");
            });
            start.countDown();
            first.get(30, TimeUnit.SECONDS);
            second.get(30, TimeUnit.SECONDS);
        }
        // 최종 승자는 스케줄링에 따르지만 대표 개수는 항상 한 건이다. 운영 DB 동일성은 주장하지 않는다.
        assertEquals(1, primaries("content").size());
    }

    @Test
    void 글작성은_콘텐츠를_만들고_즉시공개하고_게시판에_연결한다() {
        content("new-content", "company");

        CmsContent.DTO created = CmsContent.DTO
                .builder()
                .oid("new-content")
                .compOid("company")
                .cntTitle("새 글")
                .cntBody("<p>본문</p>")
                .build();

        when(cmsContentService.add(any(CmsContent.DTO.class))).thenReturn(created);

        CmsContentBoard.DTO saved = cmsContentBoardService.createPost(created, "first", null, "operator-1");

        // 작성과 공개와 연결이 한 트랜잭션에서 처리된다.
        verify(cmsContentService).publishImmediately("new-content", "operator-1");
        assertEquals("ENABLED", saved.getItemStatus());
        assertEquals("N", saved.getPrimaryYn());
        assertEquals(1L, count());

        // 콘텐츠 유형과 본문 포맷은 서버가 고정하고 소유자는 작업자다.
        ArgumentCaptor<CmsContent.DTO> captor = ArgumentCaptor.forClass(CmsContent.DTO.class);
        verify(cmsContentService).add(captor.capture());
        assertEquals(CmsConst.ContentType.POST, captor.getValue().getCntType());
        assertEquals(CmsConst.BodyFormat.HTML, captor.getValue().getBodyFormat());
        assertEquals("operator-1", captor.getValue().getOwnerUserOid());
    }

    @Test
    void 요약이_없으면_본문앞부분에서_서버가_요약을_만든다() {
        content("new-content", "company");

        String body = "<p>" + "가".repeat(250) + "</p>";

        CmsContent.DTO created = CmsContent.DTO
                .builder()
                .oid("new-content")
                .compOid("company")
                .cntTitle("새 글")
                .cntBody(body)
                .build();

        when(cmsContentService.add(any(CmsContent.DTO.class))).thenReturn(created);

        cmsContentBoardService.createPost(created, "first", null, "operator-1");

        ArgumentCaptor<CmsContent.DTO> captor = ArgumentCaptor.forClass(CmsContent.DTO.class);
        verify(cmsContentService).add(captor.capture());

        // 태그를 제거하고 200 자에서 잘리면 말줄임표를 붙인다.
        assertEquals("가".repeat(200) + "…", captor.getValue().getCntSummary());
    }

    @Test
    void 요약이_주어지면_그대로_쓴다() {
        content("new-content", "company");

        CmsContent.DTO created = CmsContent.DTO
                .builder()
                .oid("new-content")
                .compOid("company")
                .cntTitle("새 글")
                .cntSummary("직접 쓴 요약")
                .cntBody("<p>본문</p>")
                .build();

        when(cmsContentService.add(any(CmsContent.DTO.class))).thenReturn(created);

        cmsContentBoardService.createPost(created, "first", null, "operator-1");

        ArgumentCaptor<CmsContent.DTO> captor = ArgumentCaptor.forClass(CmsContent.DTO.class);
        verify(cmsContentService).add(captor.capture());
        assertEquals("직접 쓴 요약", captor.getValue().getCntSummary());
    }

    @Test
    void 글수정은_새리비전을_만들고_제목과_본문만_바꾸고_다시공개한다() {
        connect("first", null);

        CmsContent.DTO live = CmsContent.DTO
                .builder()
                .oid("content")
                .compOid("company")
                .liveRevOid("live-1")
                .cntType(CmsConst.ContentType.POST)
                .cntStatus(CmsConst.ContentStatus.PUBLISHED)
                .cntTitle("이전 제목")
                .cntSummary("이전 요약")
                .bodyFormat(CmsConst.BodyFormat.HTML)
                .cntBody("<p>이전 본문</p>")
                .ownerUserOid("owner")
                .build();

        when(cmsContentService.getLiveContent("content")).thenReturn(live);
        when(cmsContentService.edit(any(CmsContent.DTO.class))).thenReturn(live);

        CmsContent.DTO command = CmsContent.DTO
                .builder()
                .oid("content")
                .compOid("company")
                .cntTitle("새 제목")
                .cntBody("<p>새 본문</p>")
                .build();

        cmsContentBoardService.updatePost(command, "first", "operator-1");

        verify(cmsContentService).publishImmediately("content", "operator-1");

        ArgumentCaptor<CmsContent.DTO> captor = ArgumentCaptor.forClass(CmsContent.DTO.class);
        verify(cmsContentService).edit(captor.capture());

        CmsContent.DTO edited = captor.getValue();
        assertEquals("새 제목", edited.getCntTitle());
        assertEquals("<p>새 본문</p>", edited.getCntBody());
        // 낙관 잠금 기준은 서버가 읽은 현재 작업중 리비전이다.
        assertEquals("draft-1", edited.getDraftRevOid());
        // 요약 입력이 없으면 새 본문에서 서버가 다시 만든다.
        assertEquals("새 본문", edited.getCntSummary());
        // 회사 값은 저장 컬럼이 아니라 호환 필드다. 요청 값을 유지해야 저장 검증을 통과한다.
        assertEquals("company", edited.getCompOid());
    }

    @Test
    void 글수정에서_회사값이_없으면_라이브값을_쓴다() {
        connect("first", null);

        CmsContent.DTO live = CmsContent.DTO
                .builder()
                .oid("content")
                .compOid("company")
                .cntType(CmsConst.ContentType.POST)
                .cntStatus(CmsConst.ContentStatus.PUBLISHED)
                .cntTitle("이전 제목")
                .bodyFormat(CmsConst.BodyFormat.HTML)
                .cntBody("<p>이전 본문</p>")
                .ownerUserOid("owner")
                .build();

        when(cmsContentService.getLiveContent("content")).thenReturn(live);
        when(cmsContentService.edit(any(CmsContent.DTO.class))).thenReturn(live);

        cmsContentBoardService.updatePost(
                CmsContent.DTO
                        .builder()
                        .oid("content")
                        .cntTitle("새 제목")
                        .cntBody("<p>새 본문</p>")
                        .build(),
                "first",
                "operator-1");

        ArgumentCaptor<CmsContent.DTO> captor = ArgumentCaptor.forClass(CmsContent.DTO.class);
        verify(cmsContentService).edit(captor.capture());
        assertEquals("company", captor.getValue().getCompOid());
    }

    @Test
    void 글삭제는_논리삭제하고_이게시판연결만_비활성화한다() {
        connect("first", null);
        connect("second", null);

        CmsContentBoard.DTO deleted = cmsContentBoardService.deletePost("content", "first", "operator-1");

        // 물리 삭제 없이 행 상태만 전환한다.
        ArgumentCaptor<CmsContent.DTO> captor = ArgumentCaptor.forClass(CmsContent.DTO.class);
        verify(cmsContentService).remove(captor.capture());
        assertEquals("content", captor.getValue().getOid());

        assertEquals("DISABLED", deleted.getItemStatus());
        assertEquals("N", deleted.getPrimaryYn());
        assertEquals(2L, count());
        // 다른 게시판 연결은 유지한다.
        assertEquals("ENABLED", mapping("second").getItemStatus());
    }

    @Test
    void 게시판연결은_게시판글_POST만_허용한다() {
        // 공식 콘텐츠는 게시판에 붙이지 않는다. 공개는 라우트 경로가 담당한다.
        content("page-content", "company");
        transaction(entityManager -> {
            CmsContentEntity entity = entityManager.find(CmsContentEntity.class, "page-content");
            entity.setCntType("PAGE");
            return null;
        });

        error(CmErrorCode.DATA_VALIDATE_ERROR, () -> cmsContentBoardService.connect("page-content", "first", null));
        assertEquals(0L, count());
    }

    @Test
    void 글작성과_수정과_삭제는_필수값을_요구한다() {
        error(
                CmErrorCode.REQUIRED_ERROR,
                () -> cmsContentBoardService.createPost(
                        CmsContent.DTO.builder().cntBody("<p>본문</p>").build(), "first", null, "operator-1"));
        error(
                CmErrorCode.REQUIRED_ERROR,
                () -> cmsContentBoardService.createPost(
                        CmsContent.DTO.builder().cntTitle("제목").build(), "first", null, "operator-1"));
        error(
                CmErrorCode.REQUIRED_ERROR,
                () -> cmsContentBoardService.updatePost(
                        CmsContent.DTO
                                .builder()
                                .cntTitle("제목")
                                .cntBody("<p>본문</p>")
                                .build(),
                        "first",
                        "operator-1"));
        error(CmErrorCode.REQUIRED_ERROR, () -> cmsContentBoardService.deletePost(null, "first", "operator-1"));
    }

    /** 동일 스키마에서 모든 실제 의존성이 Spring 선언적 트랜잭션에 참여하도록 감싼다. */
    @SuppressWarnings("unchecked")
    private <T> T proxy(T target) {
        ProxyFactory factory = new ProxyFactory(target);
        TransactionInterceptor interceptor = new TransactionInterceptor();
        interceptor.setTransactionManager(new JpaTransactionManager(entityManagerFactory));
        interceptor.setTransactionAttributeSource(new AnnotationTransactionAttributeSource());
        factory.addAdvice(interceptor);
        return (T) factory.getProxy();
    }

    /** 사내 글의 원래 게시판을 유지하고 다른 게시판으로의 이전과 혼합 연결을 거절한다. */
    @Test
    void 사내글은_원래_게시판에만_속한다() {
        staff("first", "STAFF");
        CmsContentBoard.DTO linked = connect("first", "Y");
        error(CmErrorCode.INVALID_STATUS, () -> connect("second", "Y"));
        error(CmErrorCode.INVALID_STATUS, () -> cmsContentBoardService.unlink("content", "first"));
        error(
                CmErrorCode.INVALID_STATUS,
                () -> cmsContentBoardService.edit(
                        linked.toBuilder().itemStatus("DISABLED").primaryYn("N").build()));
        staff("second", "STAFF_DEPT");
        error(CmErrorCode.INVALID_STATUS, () -> connect("second", "N"));
        assertEquals("ENABLED", mapping("first").getItemStatus());
        assertEquals("Y", mapping("first").getPrimaryYn());
        assertEquals(1, count());
    }

    /** 공개 글에 사내 게시판을 추가할 때도 대표 게시판을 바꾸지 않는다. */
    @Test
    void 공개글에_부서게시판을_연결할_수_없다() {
        staff("second", "STAFF_DEPT");
        connect("first", "Y");
        error(CmErrorCode.INVALID_STATUS, () -> connect("second", "Y"));
        assertEquals("Y", mapping("first").getPrimaryYn());
        assertEquals(1, count());
    }

    /** 권한 설정과 무관한 매핑 제약을 시험하기 위해 저장된 게시판의 유형을 지정한다. */
    private void staff(String oid, String type) {
        transaction(entityManager -> {
            entityManager.find(CmsBoardEntity.class, oid).setBoardType(type);
            return null;
        });
    }

    /** 최소 유효 콘텐츠 행을 DB에 직접 준비한다. */
    private void content(String oid, String compOid) {
        transaction(entityManager -> {
            CmsContentEntity entity = new CmsContentEntity();
            entity.setOid(oid);
            // 게시판에 붙일 수 있는 콘텐츠는 게시판 글(POST) 뿐이다.
            entity.setCntType(CmsConst.ContentType.POST);
            entity.setDraftRevOid("draft-1");
            entity.setCntStatus("DRAFT");
            entity.setCntTitle(oid);
            entity.setOwnerUserOid("owner");
            entity.setItemStatus("ENABLED");
            entityManager.persist(entity);
            return null;
        });
    }

    /** 게시판은 Stage 2 실제 서비스를 통해 생성한다. */
    private void board(String oid, String compOid) {
        cmsBoardService.add(CmsBoard.DTO
                .builder()
                .oid(oid)
                .compOid(compOid)
                .boardName(oid)
                .itemStatus("ENABLED")
                .build());
    }

    /** 기본 회사·콘텐츠의 연결을 요청한다. */
    private CmsContentBoard.DTO connect(String boardOid, String primaryYn) {
        return cmsContentBoardService.connect("content", boardOid, primaryYn);
    }

    /** 상태와 무관하게 실제 저장된 매핑을 읽는다. */
    private CmsContentBoard.DTO mapping(String boardOid) {
        SearchParam searchParam = SearchParam.builder()
                .addColumn("cntOid", "content")
                .addColumn("boardOid", boardOid)
                .build();
        CmsContentBoard.DTO found = cmsContentBoardRepository.getFirst(searchParam);
        assertNotNull(found);
        return found;
    }

    /** 콘텐츠의 대표 매핑을 읽는다. */
    private List<CmsContentBoard.DTO> primaries(String cntOid) {
        SearchParam searchParam = SearchParam.builder()
                .addColumn("cntOid", cntOid)
                .addColumn("primaryYn", "Y")
                .build();
        return cmsContentBoardRepository.list(searchParam);
    }

    /** 논리 해제 및 복구에서 물리 행 수가 불변인지 확인한다. */
    private long count() {
        return transaction(entityManager -> entityManager
                .createQuery("select count(m) from CmsContentBoardEntity m", Long.class)
                .getSingleResult());
    }

    /** DB 준비·관찰에만 사용하며 서비스 업무 경계는 선언적 프록시로 검증한다. */
    private <R> R transaction(Function<EntityManager, R> work) {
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

    /** 업무 예외의 코드까지 검증해 다른 원인의 실패를 통과시키지 않는다. */
    private void error(CmErrorCode code, Runnable operation) {
        CmException exception = assertThrows(CmException.class, operation::run);
        assertEquals(code.getErrorId(), exception.getErrorId());
    }

    /** 동시 요청의 시작을 맞추고 인터럽트 상태를 보존한다. */
    private void await(CountDownLatch latch) {
        try {
            assertTrue(latch.await(10, TimeUnit.SECONDS));
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new AssertionError(exception);
        }
    }
}
