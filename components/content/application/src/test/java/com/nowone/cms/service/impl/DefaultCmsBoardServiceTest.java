package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.dto.CmsBoard;
import com.nowone.cms.persistence.jpa.CmsBoardJPAdapterRepository;
import com.nowone.cms.persistence.jpa.entity.CmsBoardEntity;
import com.nowone.cms.persistence.jpa.repository.CmsBoardJPARepository;
import com.nowone.cms.service.CmsBoardService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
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

/** 실제 H2·JPA 어댑터로 게시판 서비스의 경로·소유권·상태 규칙을 검증한다. */
class DefaultCmsBoardServiceTest {
    private BoardTestSupport support;
    private CmsBoardService cmsBoardService;

    /** 매 테스트마다 독립 스키마와 선언적 트랜잭션 프록시를 구성한다. */
    @BeforeEach
    void 준비한다() {
        support = new BoardTestSupport();
        cmsBoardService = support.service();
    }

    /** 생성한 스키마와 연결 자원을 정리한다. */
    @AfterEach
    void 정리한다() {
        support.close();
    }

    /** 대상 부서와 작성 허용 설정 없이 이름만 보낸 부서 게시판은 등록되지 않아야 한다. */
    @Test
    void rejectsIncompleteStaffBoard() {
        CmsBoard.DTO invalid =
                CmsBoard.DTO.builder().boardName("개발").boardType("STAFF_DEPT").build();
        assertThrows(CmException.class, () -> cmsBoardService.add(invalid));
    }

    /** 담당자만 범위를 변경하며 다른 게시판과 공개 기본 게시판은 유지되어야 한다. */
    @Test
    void limitsChangesToManagedBoard() {
        add("news", null);
        cmsBoardService.setDefault("news");
        CmsBoard.DTO free = BoardTestSupport.command("all", null).toBuilder()
                .boardType("STAFF")
                .writeYn("N")
                .commentYn("Y")
                .insertUser("editor")
                .ownerUserOid("forged")
                .updateUser("editor")
                .build();
        cmsBoardService.add(free);
        assertEquals("editor", get("all").getOwnerUserOid());
        CmsBoard.DTO dev = free.toBuilder()
                .oid("team")
                .boardType("STAFF_DEPT")
                .deptOid("dev")
                .writeYn("Y")
                .commentYn("N")
                .build();
        cmsBoardService.add(dev);
        assertEquals("dev", get("team").getDeptOid());
        assertThrows(
                CmException.class,
                () -> cmsBoardService.edit(dev.toBuilder().updateUser("other").build()));
        assertThrows(
                CmException.class,
                () -> cmsBoardService.remove(dev.toBuilder().updateUser("other").build()));
        assertThrows(
                CmException.class,
                () -> cmsBoardService.edit(dev.toBuilder().deptOid("foreign").build()));
        assertThrows(
                CmException.class,
                () -> cmsBoardService.edit(dev.toBuilder().boardType("NOTICE").build()));
        assertThrows(
                CmException.class,
                () -> cmsBoardService.edit(dev.toBuilder().oid("news").build()));
        assertThrows(CmException.class, () -> cmsBoardService.setDefault("team"));
        assertThrows(
                CmException.class,
                () -> cmsBoardService.add(
                        free.toBuilder().oid("invalid").writeYn(null).build()));
        assertEquals("dev", get("team").getDeptOid());
        cmsBoardService.edit(free.toBuilder().oid("team").writeYn("Y").build());
        assertNull(get("team").getDeptOid());
        assertEquals("Y", get("team").getWriteYn());
        assertEquals("N", get("all").getWriteYn());
        assertEquals("Y", get("all").getCommentYn());
        assertEquals("Y", get("news").getDefaultYn());
    }

    @Test
    void 루트와_자식의_경로_깊이_형제순서를_계산한다() {
        CmsBoard.DTO root = add("root", null);
        CmsBoard.DTO first = add("first", "root");
        CmsBoard.DTO second = add("second", "root");
        assertEquals("/root", root.getFullPath());
        assertEquals(0, root.getNodeDepth());
        assertEquals("/root/first", first.getFullPath());
        assertEquals(1, first.getNodeDepth());
        assertEquals(0L, first.getSortOrder());
        assertEquals(1L, second.getSortOrder());
        assertEquals("N", root.getDefaultYn());
    }

    @Test
    void 깊이_8까지_허용하고_초과를_거부한다() {
        String parentOid = null;
        for (int depth = 0; depth <= 8; depth++) {
            String oid = "d" + depth;
            assertEquals(depth, add(oid, parentOid).getNodeDepth());
            parentOid = oid;
        }
        error(CmErrorCode.DATA_VALIDATE_ERROR, () -> add("d9", "d8"));
    }

    @Test
    void 자기참조와_자손_순환을_거부한다() {
        // 신규 자기 부모는 아직 존재하지 않는다. 이동 순환 판정은 base validateTreeMove가 담당한다.
        error(CmErrorCode.DATA_NOT_FOUND, () -> add("self", "self"));
        add("root", null);
        add("child", "root");
        error(CmErrorCode.INVALID_STATUS, () -> cmsBoardService.move("root", "root"));
        error(CmErrorCode.INVALID_STATUS, () -> cmsBoardService.move("root", "child"));
        assertEquals("/root/child", get("child").getFullPath());
    }

    @Test
    void 이동은_자손경로와_깊이를_재계산하고_정렬값을_유지한다() {
        add("root", null);
        add("target", "root");
        add("child", "target");
        add("grand", "child");
        add("other", null);
        add("parent", "other");
        Long order = get("target").getSortOrder();
        cmsBoardService.move("target", "parent");
        assertEquals("/other/parent/target", get("target").getFullPath());
        assertEquals(2, get("target").getNodeDepth());
        assertEquals("/other/parent/target/child/grand", get("grand").getFullPath());
        assertEquals(4, get("grand").getNodeDepth());
        assertEquals(order, get("target").getSortOrder());
        // null 부모가 JPA 부분 수정에서 무시되지 않고 실제 루트로 저장되는지도 확인한다.
        cmsBoardService.move("target", " ");
        assertNull(get("target").getParentOid());
        assertEquals("/target/child/grand", get("grand").getFullPath());
        assertEquals(2, get("grand").getNodeDepth());
        assertEquals(order, get("target").getSortOrder());
    }

    @Test
    void 자손_깊이_초과_이동은_전체를_롤백한다() {
        add("target", null);
        add("child", "target");
        String parentOid = null;
        for (int depth = 0; depth <= 7; depth++) {
            String oid = "d" + depth;
            add(oid, parentOid);
            parentOid = oid;
        }
        error(CmErrorCode.DATA_VALIDATE_ERROR, () -> cmsBoardService.move("target", "d7"));
        assertEquals("/target", get("target").getFullPath());
        assertEquals("/target/child", get("child").getFullPath());
        assertEquals(0, get("target").getNodeDepth());
        assertEquals(1, get("child").getNodeDepth());
    }

    /** 0 이외의 순서도 새 부모 이동과 루트 이동에서 보존되는지 확인한다. */
    @Test
    void 이동은_0이_아닌_대상_정렬값도_보존한다() {
        add("root", null);
        add("first", "root");
        add("target", "root");
        add("other", null);
        assertEquals(1L, get("target").getSortOrder());
        assertEquals(1L, cmsBoardService.move("target", "other").getSortOrder());
        assertEquals(1L, cmsBoardService.move("target", null).getSortOrder());
    }

    /** 회사 속성은 slug 중복 검사 범위를 나누지 않는다. DBML 제약 자체는 유지한다. */
    @Test
    void 슬러그_사전검사는_회사속성과_무관하게_적용한다() {
        cmsBoardService.add(BoardTestSupport.command("first", null).toBuilder()
                .boardType("NOTICE")
                .boardSlug("news")
                .build());
        error(
                CmErrorCode.ALREADY_REGISTERED_VALUE,
                () -> cmsBoardService.add(BoardTestSupport.command("second", null).toBuilder()
                        .compOid("other")
                        .boardType("NOTICE")
                        .boardSlug("news")
                        .build()));
    }

    @Test
    void 부모_비활성화는_자손도_비활성화하고_부모가_비활성이면_자식활성화는_무효다() {
        add("root", null);
        add("child", "root");
        add("grand", "child");
        cmsBoardService.setDefault("root");
        CmsBoard.DTO disabled = cmsBoardService.disable("root");
        assertEquals("DISABLED", disabled.getItemStatus());
        assertEquals("N", disabled.getDefaultYn());
        assertEquals("DISABLED", get("child").getItemStatus());
        assertEquals("DISABLED", get("grand").getItemStatus());
        // base는 비활성 부모가 있으면 예외 대신 기존 DTO를 반환하여 상태 변경을 무효화한다.
        assertEquals("DISABLED", cmsBoardService.enable("child").getItemStatus());
        assertEquals("DISABLED", get("child").getItemStatus());
        assertEquals("ENABLED", cmsBoardService.enable("root").getItemStatus());
        assertEquals("DISABLED", get("child").getItemStatus());
        assertEquals("ENABLED", cmsBoardService.enable("child").getItemStatus());
    }

    @Test
    void 기본지정은_단일성을_유지하고_비활성대상을_거부한다() {
        // 기본이 없는 회사의 서로 다른 대상 동시 지정은 가시성 한계가 있어 완전 직렬화를 주장하지 않는다.
        add("first", null);
        add("second", null);
        cmsBoardService.add(BoardTestSupport.command("other", null).toBuilder()
                .compOid("other-company")
                .build());
        cmsBoardService.setDefault("other");
        cmsBoardService.setDefault("first");
        cmsBoardService.setDefault("second");
        cmsBoardService.setDefault("second");
        assertEquals("N", get("first").getDefaultYn());
        assertEquals("Y", get("second").getDefaultYn());
        assertEquals("N", cmsBoardService.get("other").getDefaultYn());
        cmsBoardService.disable("first");
        error(CmErrorCode.INVALID_STATUS, () -> cmsBoardService.setDefault("first"));
    }

    @Test
    void 기본중복_자기조정은_등록시각과_oid순으로_한건만_남긴다() {
        add("a", null);
        add("b", null);
        support.transaction(entityManager -> {
            for (String oid : List.of("a", "b")) {
                CmsBoardEntity entity = entityManager.find(CmsBoardEntity.class, oid);
                entity.setDefaultYn("Y");
                entity.setInsertTime(10L);
            }
            return null;
        });
        cmsBoardService.setDefault("a");
        assertEquals("Y", get("a").getDefaultYn());
        assertEquals("N", get("b").getDefaultYn());
    }

    @Test
    void 루트조회와_DFS는_경계와_형제정렬을_보장한다() {
        add("b-root", null);
        add("b-root2", null);
        add("z", "b-root");
        add("a", "b-root");
        add("grand", "z");
        add("outside", "b-root2");
        assertEquals(List.of("b-root", "b-root2"), ids(cmsBoardService.listByParent(" ")));
        assertEquals(List.of("b-root", "z", "grand", "a"), ids(cmsBoardService.listTree("b-root")));
        assertEquals(List.of("b-root", "z", "grand", "a", "b-root2", "outside"), ids(cmsBoardService.listTree(null)));
        support.transaction(entityManager -> {
            entityManager.find(CmsBoardEntity.class, "a").setSortOrder(0L);
            return null;
        });
        assertEquals(List.of("b-root", "a", "z", "grand"), ids(cmsBoardService.listTree("b-root")));
    }

    @Test
    void 회사값이_달라도_조회와_부모지정을_허용한다() {
        add("root", null);
        CmsBoard.DTO child = cmsBoardService.add(BoardTestSupport.command("child", "root").toBuilder()
                .compOid("other")
                .build());
        assertEquals("/root/child", child.getFullPath());
        // 게시판 테이블에는 회사 컬럼이 없으므로 DTO 호환 필드는 비어 있다.
        assertNull(cmsBoardService.get("child").getCompOid());
        assertEquals(List.of("root", "child"), ids(cmsBoardService.listTree("root")));
    }

    @Test
    void 필수값과_미존재와_미지원_entrypoint를_구별한다() {
        error(
                CmErrorCode.REQUIRED_ERROR,
                () -> cmsBoardService.add(BoardTestSupport.command("root", null).toBuilder()
                        .boardName(" ")
                        .build()));
        assertNull(get("missing"));
        error(CmErrorCode.DATA_NOT_FOUND, () -> cmsBoardService.move("missing", null));
    }

    /**
     * changeParentOrder 와 changeUseYn 은 더 이상 미지원이 아니라 실제 동작한다.
     * move · disable · enable 은 이 두 메서드에 위임한다.
     */
    @Test
    void 부모변경과_상태변경은_공통_계약_메서드로_동작한다() {
        add("root", null);
        add("target", "root");
        add("child", "target");
        add("other", null);

        // changeParentOrder 로 이동하고 preOid 는 게시판 계약상 무시된다.
        CmsBoard.DTO moved = cmsBoardService.changeParentOrder("target", "other", "ignored-pre-oid");
        assertEquals("/other/target", moved.getFullPath());
        assertEquals("/other/target/child", get("child").getFullPath());

        // changeUseYn 으로 비활성화하면 자손까지 함께 비활성화된다.
        CmsBoard.DTO disabled = cmsBoardService.changeUseYn("target", "N");
        assertEquals("DISABLED", disabled.getItemStatus());
        assertEquals("DISABLED", get("child").getItemStatus());

        // 잘못된 값은 거부된다.
        error(CmErrorCode.DATA_VALIDATE_ERROR, () -> cmsBoardService.changeUseYn("target", "X"));
    }

    /** move 와 changeParentOrder 는 동일한 동작을 수행한다. */
    @Test
    void 이동은_부모변경_계약과_동일하게_동작한다() {
        add("root", null);
        add("target", "root");
        add("other", null);

        cmsBoardService.move("target", "other");
        assertEquals("/other/target", get("target").getFullPath());
        assertEquals(1, get("target").getNodeDepth());
    }

    @Test
    void 수정은_부모변경을_거부하고_속성과_슬러그중복을_검사한다() {
        add("root", null);
        add("child", "root");
        error(
                CmErrorCode.INVALID_STATUS,
                () -> cmsBoardService.edit(
                        get("child").toBuilder().parentOid(null).build()));
        CmsBoard.DTO first = cmsBoardService.edit(get("root").toBuilder()
                .boardName("변경")
                .boardType("NOTICE")
                .boardSlug("news")
                .ownerUserOid("owner")
                .build());
        assertEquals("변경", first.getBoardName());
        // 소유자(운영자)는 입력 시 결정되고 이후에는 변경되지 않는다.
        assertNull(first.getOwnerUserOid());
        error(
                CmErrorCode.ALREADY_REGISTERED_VALUE,
                () -> cmsBoardService.edit(get("child").toBuilder()
                        .boardType("NOTICE")
                        .boardSlug("news")
                        .build()));
        error(
                CmErrorCode.DATA_VALIDATE_ERROR,
                () -> cmsBoardService.edit(first.toBuilder().defaultYn("X").build()));
        error(
                CmErrorCode.DATA_VALIDATE_ERROR,
                () -> cmsBoardService.edit(
                        first.toBuilder().boardName("x".repeat(251)).build()));
    }

    @Test
    void 비활성부모는_추가와_이동에서_거부한다() {
        add("root", null);
        add("other", null);
        cmsBoardService.disable("root");
        error(CmErrorCode.INVALID_STATUS, () -> add("child", "root"));
        error(CmErrorCode.INVALID_STATUS, () -> cmsBoardService.move("other", "root"));
    }

    @Test
    void 삭제는_자식존재를_거부하고_리프를_삭제마킹한다() {
        add("root", null);
        add("child", "root");
        error(CmErrorCode.HAS_CHILDREN, () -> cmsBoardService.remove(get("root")));
        assertEquals("DELETED", cmsBoardService.remove(get("child")).getItemStatus());
    }

    /**
     * 삭제(DELETED) 마킹된 게시판은 목록·트리에서 제외된다.
     * 어댑터의 SQL 상태 제한이 실제 적용되는지 실제 H2·JPA 어댑터로 확인한다.
     * 단건 조회는 상태 제한 대상이 아니므로 삭제 이력은 그대로 조회된다.
     */
    @Test
    void 삭제된_게시판은_목록에서_제외된다() {
        add("root", null);
        add("child", "root");
        cmsBoardService.remove(get("child"));

        // 목록(부모 하위)과 트리 모두에서 삭제된 게시판이 빠진다.
        assertEquals(List.of(), ids(cmsBoardService.listByParent("root")));
        assertEquals(List.of("root"), ids(cmsBoardService.listTree("root")));

        // 단건 조회는 상태 제한 대상이 아니므로 삭제 마킹 상태가 조회된다.
        CmsBoard.DTO deleted = get("child");
        assertNotNull(deleted);
        assertEquals("DELETED", deleted.getItemStatus());
    }

    /**
     * 삭제된 게시판은 기본 지정을 함께 잃어야 한다.
     * 목록에서 보이지 않는 행이 기본 슬롯을 차지한 채로 남으면 안 된다.
     */
    @Test
    void 삭제된_게시판의_기본_지정은_해제된다() {
        add("root", null);
        cmsBoardService.setDefault("root");
        assertEquals("Y", get("root").getDefaultYn());

        cmsBoardService.remove(get("root"));

        assertEquals("N", get("root").getDefaultYn());
    }

    /**
     * 비활성화된 기본 게시판은 기본 지정을 해제한다.
     * 목록 조회에 SQL 상태 제한이 걸린 뒤에도 이 정리가 계속 동작하는지 확인한다.
     */
    @Test
    void 비활성화된_기본_게시판은_기본_지정이_해제된다() {
        add("root", null);
        add("other", null);
        cmsBoardService.setDefault("root");

        cmsBoardService.disable("root");

        assertEquals("N", get("root").getDefaultYn());
    }

    /** 같은 정렬 값의 형제는 OID 순으로 정렬된다. (SearchParam 정렬 유지 검증) */
    @Test
    void 같은_정렬값의_형제는_OID_순으로_정렬된다() {
        add("root", null);
        add("b", "root");
        add("a", "root");
        add("c", "root");
        support.transaction(entityManager -> {
            entityManager.find(CmsBoardEntity.class, "b").setSortOrder(0L);
            entityManager.find(CmsBoardEntity.class, "a").setSortOrder(0L);
            entityManager.find(CmsBoardEntity.class, "c").setSortOrder(0L);
            return null;
        });
        assertEquals(List.of("a", "b", "c"), ids(cmsBoardService.listByParent("root")));
    }

    /** 루트 조회는 부모가 없는 게시판만 반환한다. */
    @Test
    void 루트_조회는_부모가_없는_게시판만_반환한다() {
        add("root", null);
        add("other", null);
        add("child", "root");
        // 정렬 값 우선이므로 먼저 등록된 root 가 앞선다.
        assertEquals(List.of("root", "other"), ids(cmsBoardService.listByParent(null)));
    }

    /** slug 중복 검사는 타입과 슬러그 조합을 기준으로 한다. */
    @Test
    void slug_중복검사는_타입과_슬러그_조합을_사용한다() {
        cmsBoardService.add(BoardTestSupport.command("first", null).toBuilder()
                .boardType("NOTICE")
                .boardSlug("shared")
                .build());
        cmsBoardService.add(BoardTestSupport.command("second", null).toBuilder()
                .boardType("FAQ")
                .boardSlug("shared")
                .build());
        error(
                CmErrorCode.ALREADY_REGISTERED_VALUE,
                () -> cmsBoardService.add(BoardTestSupport.command("third", null).toBuilder()
                        .boardType("NOTICE")
                        .boardSlug("shared")
                        .build()));
    }

    /** 읽기와 저장 모두 실제 서비스 프록시를 사용한다. */
    private CmsBoard.DTO add(String oid, String parentOid) {
        return cmsBoardService.add(BoardTestSupport.command(oid, parentOid));
    }

    /** 회사 범위 조회로 검증 결과를 다시 읽는다. */
    private CmsBoard.DTO get(String oid) {
        return cmsBoardService.get(oid);
    }

    /** 순회 결과에서 식별자만 추출한다. */
    private List<String> ids(List<CmsBoard.DTO> boards) {
        return boards.stream().map(CmsBoard.DTO::getOid).toList();
    }

    /** 업무 오류 코드까지 검증해 다른 원인의 실패를 통과시키지 않는다. */
    private void error(CmErrorCode expected, Runnable work) {
        CmException exception = assertThrows(CmException.class, work::run);
        assertEquals(expected.getErrorId(), exception.getErrorId());
    }
}

/** 두 게시판 테스트가 공유하는 실제 H2·JPA·Spring 선언적 트랜잭션 구성이다. */
final class BoardTestSupport implements AutoCloseable {
    private final EntityManagerFactory entityManagerFactory;

    /** 단일 스키마 테스트 전용 DB를 생성한다. 운영 DB 잠금과 동일함을 의미하지 않는다. */
    BoardTestSupport() {
        entityManagerFactory = new Configuration()
                .setProperty(
                        "hibernate.connection.url", "jdbc:h2:mem:board_" + UUID.randomUUID() + ";LOCK_TIMEOUT=20000")
                .setProperty("hibernate.connection.username", "sa")
                .setProperty("hibernate.connection.password", "")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop")
                .addAnnotatedClass(CmsBoardEntity.class)
                .buildSessionFactory();
    }

    /** 공유 매니저는 각 스레드의 선언적 트랜잭션에 참여하는 실제 매니저로 위임한다. */
    CmsBoardService service() {
        EntityManager entityManager = SharedEntityManagerCreator.createSharedEntityManager(entityManagerFactory);
        JpaRepositoryFactory factory = new JpaRepositoryFactory(entityManager);
        IdGenerator idGenerator = () -> UUID.randomUUID().toString();
        CmsBoardJPAdapterRepository cmsBoardJPAdapterRepository = new CmsBoardJPAdapterRepository(
                factory.getRepository(CmsBoardJPARepository.class),
                entityManager,
                new ModelMapper(),
                idGenerator,
                parentStatusSql(),
                "",
                changeStatusSql(),
                childrenPathSql());
        com.nowone.cms.service.CmsStaffAccess cmsStaffAccess = mock(com.nowone.cms.service.CmsStaffAccess.class);
        org.mockito.Mockito.when(cmsStaffAccess.isDepartment("dev")).thenReturn(true);
        DefaultCmsBoardService target = new DefaultCmsBoardService(
                idGenerator, cmsBoardJPAdapterRepository, mock(EventPublisher.class), cmsStaffAccess);
        ProxyFactory proxyFactory = new ProxyFactory(target);
        TransactionInterceptor transactionInterceptor = new TransactionInterceptor();
        transactionInterceptor.setTransactionManager(new JpaTransactionManager(entityManagerFactory));
        transactionInterceptor.setTransactionAttributeSource(new AnnotationTransactionAttributeSource());
        proxyFactory.addAdvice(transactionInterceptor);
        return (CmsBoardService) proxyFactory.getProxy();
    }

    /** 부모 비활성 상태의 개수를 읽는 상위 트리 SQL이다. */
    static String parentStatusSql() {
        return """
                WITH RECURSIVE tree_info(oid, parent_oid, item_status) AS (
                    SELECT p.oid, p.parent_oid, p.item_status
                    FROM [tree_table_name] c JOIN [tree_table_name] p ON p.oid = c.parent_oid
                    WHERE c.oid = :oid
                    UNION ALL
                    SELECT p.oid, p.parent_oid, p.item_status
                    FROM [tree_table_name] p JOIN tree_info h ON p.oid = h.parent_oid
                )
                SELECT COUNT(*) FROM tree_info WHERE item_status IN :itemStatus
                """;
    }

    /** 부모와 전체 자손을 같은 SQL로 비활성화한다. */
    static String changeStatusSql() {
        return """
                UPDATE [tree_table_name]
                SET item_status = :itemStatus, update_time = :updateTime
                WHERE oid IN (
                    WITH RECURSIVE tree_info(oid) AS (
                        SELECT oid FROM [tree_table_name] WHERE oid = :oid
                        UNION ALL
                        SELECT c.oid FROM [tree_table_name] c JOIN tree_info h ON c.parent_oid = h.oid
                    )
                    SELECT oid FROM tree_info
                )
                """;
    }

    /** 최소 H2 쿼리로 검증한 표준 UPDATE·재귀 서브쿼리를 수동 와이링에 전달한다. */
    static String childrenPathSql() {
        return """
                UPDATE [tree_table_name] t
                SET full_path = (
                    WITH RECURSIVE tree_info(oid, parent_oid, full_path) AS (
                        SELECT oid, parent_oid, CAST(full_path AS VARCHAR(1000))
                        FROM [tree_table_name] WHERE oid = :parentOid
                        UNION ALL
                        SELECT c.oid, c.parent_oid, CAST(CONCAT(h.full_path, '/', c.oid) AS VARCHAR(1000))
                        FROM [tree_table_name] c JOIN tree_info h ON c.parent_oid = h.oid
                    )
                    SELECT h.full_path FROM tree_info h WHERE h.oid = t.oid
                ), node_depth = t.node_depth + :depthOffset
                WHERE t.oid IN (
                    WITH RECURSIVE descendants(oid) AS (
                        SELECT oid FROM [tree_table_name] WHERE parent_oid = :parentOid
                        UNION ALL
                        SELECT c.oid FROM [tree_table_name] c JOIN descendants h ON c.parent_oid = h.oid
                    )
                    SELECT oid FROM descendants
                )
                """;
    }

    /** 기본 활성 게시판 명령을 구성한다. */
    static CmsBoard.DTO command(String oid, String parentOid) {
        return CmsBoard.DTO
                .builder()
                .oid(oid)
                .compOid("company")
                .boardName(oid)
                .parentOid(parentOid)
                .itemStatus("ENABLED")
                .build();
    }

    /** 특수한 기존 DB 상태를 직접 구성할 때만 사용하는 테스트 전용 트랜잭션이다. */
    <R> R transaction(Function<EntityManager, R> work) {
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

    /** 테스트 세션 팩토리를 닫는다. */
    @Override
    public void close() {
        entityManagerFactory.close();
    }
}
