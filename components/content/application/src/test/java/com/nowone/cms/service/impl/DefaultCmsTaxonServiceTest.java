package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.dto.CmsTaxon;
import com.nowone.cms.persistence.jpa.CmsContentTaxonJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsTaxonJPAdapterRepository;
import com.nowone.cms.persistence.jpa.entity.CmsContentEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentRevisionEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentTaxonEntity;
import com.nowone.cms.persistence.jpa.entity.CmsTaxonEntity;
import com.nowone.cms.persistence.jpa.repository.CmsContentTaxonJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsTaxonJPARepository;
import com.nowone.cms.service.CmsTaxonService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.util.List;
import java.util.UUID;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.modelmapper.ModelMapper;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;

/** 실제 H2·JPA 어댑터로 분류 트리의 경로·깊이·순환·유일성 규칙을 검증한다. */
class DefaultCmsTaxonServiceTest {

    private TaxonTestSupport support;
    private CmsTaxonService cmsTaxonService;

    /** 매 테스트마다 독립 스키마와 선언적 트랜잭션 프록시를 구성한다. */
    @BeforeEach
    void 준비한다() {
        support = new TaxonTestSupport();
        cmsTaxonService = support.service();
    }

    /** 생성한 스키마와 연결 자원을 정리한다. */
    @AfterEach
    void 정리한다() {
        support.close();
    }

    @Test
    void 루트와_자식의_경로_깊이_형제순서를_계산한다() {
        CmsTaxon.DTO root = add("root", null);
        CmsTaxon.DTO first = add("first", "root");
        CmsTaxon.DTO second = add("second", "root");
        assertEquals("/root", root.getFullPath());
        assertEquals(0, root.getNodeDepth());
        assertEquals("/root/first", first.getFullPath());
        assertEquals(1, first.getNodeDepth());
        assertEquals(0L, first.getSortOrder());
        assertEquals(1L, second.getSortOrder());
    }

    /** 자기 참조와 자손 지정 순환은 모두 거부되고 DB 상태는 바뀌지 않는다. */
    @Test
    void 자기참조와_자손_순환을_거부한다() {
        add("root", null);
        add("child", "root");
        error(CmErrorCode.INVALID_STATUS, () -> cmsTaxonService.changeParentOrder("root", "root", null));
        error(CmErrorCode.INVALID_STATUS, () -> cmsTaxonService.changeParentOrder("root", "child", null));
        assertEquals("/root/child", get("child").getFullPath());
        assertEquals("/root", get("root").getFullPath());
    }

    /** 이동은 자손 경로와 깊이를 재계산하고 대상 정렬 값은 유지한다. */
    @Test
    void 이동은_자손경로와_깊이를_재계산하고_정렬값을_유지한다() {
        add("root", null);
        add("target", "root");
        add("child", "target");
        add("grand", "child");
        add("other", null);
        add("parent", "other");
        Long order = get("target").getSortOrder();

        cmsTaxonService.changeParentOrder("target", "parent", null);

        assertEquals("/other/parent/target", get("target").getFullPath());
        assertEquals(2, get("target").getNodeDepth());
        assertEquals("/other/parent/target/child/grand", get("grand").getFullPath());
        assertEquals(4, get("grand").getNodeDepth());
        assertEquals(order, get("target").getSortOrder());
    }

    /** 동일 부모 이동은 경로·깊이·정렬을 바꾸지 않는다. */
    @Test
    void 동일_부모_이동은_멱등하다() {
        add("root", null);
        add("child", "root");
        CmsTaxon.DTO before = get("child");
        cmsTaxonService.changeParentOrder("child", "root", null);
        CmsTaxon.DTO after = get("child");
        assertEquals(before.getFullPath(), after.getFullPath());
        assertEquals(before.getNodeDepth(), after.getNodeDepth());
    }

    /** 자손 깊이 초과 이동은 전체를 롤백한다. */
    @Test
    void 자손_깊이_초과_이동은_전체를_롤백한다() {
        add("target", null);
        add("child", "target");
        // 깊이 15 까지 이어 붙여 자손이 최대 깊이를 넘도록 만든다.
        String deepestOid = buildChain(15);
        error(CmErrorCode.DATA_VALIDATE_ERROR, () -> cmsTaxonService.changeParentOrder("target", deepestOid, null));
        assertEquals("/target", get("target").getFullPath());
        assertEquals("/target/child", get("child").getFullPath());
    }

    /** 지정한 깊이까지 자식 분류를 이어 붙이고 마지막 OID 를 반환한다. */
    private String buildChain(int depth) {
        String parentOid = null;
        String lastOid = null;
        for (int level = 0; level <= depth; level++) {
            String oid = "d" + level;
            add(oid, parentOid);
            parentOid = oid;
            lastOid = oid;
        }
        return lastOid;
    }

    /** 깊이 16 까지만 허용하고 17 은 거부한다. */
    @Test
    void 깊이_16까지_허용하고_초과를_거부한다() {
        String parentOid = null;
        for (int depth = 0; depth <= 16; depth++) {
            String oid = "d" + depth;
            assertEquals(depth, add(oid, parentOid).getNodeDepth());
            parentOid = oid;
        }
        String deepestOid = parentOid;
        error(CmErrorCode.DATA_VALIDATE_ERROR, () -> add("d17", deepestOid));
    }

    /** 타입·슬러그 조합이 같으면 중복으로 거부한다. */
    @Test
    void 타입과_슬러그_조합의_중복을_거부한다() {
        cmsTaxonService.add(command("first", null).toBuilder()
                .taxonType("CATEGORY")
                .taxonSlug("news")
                .build());
        error(
                CmErrorCode.ALREADY_REGISTERED_VALUE,
                () -> cmsTaxonService.add(command("second", null).toBuilder()
                        .taxonType("CATEGORY")
                        .taxonSlug("news")
                        .build()));
    }

    /** 타입이 다르면 같은 슬러그를 사용할 수 있다. */
    @Test
    void 타입이_다르면_같은_슬러그를_허용한다() {
        add("first", null);
        CmsTaxon.DTO second = cmsTaxonService.add(command("second", null).toBuilder()
                .taxonType("TAG")
                .taxonSlug("news")
                .build());
        assertEquals("TAG", second.getTaxonType());
        assertEquals("news", second.getTaxonSlug());
    }

    /** nullable 슬러그는 중복 검사 대상이 아니다. */
    @Test
    void 슬러그가_null이면_중복검사를_건너뛴다() {
        add("first", null);
        CmsTaxon.DTO second = cmsTaxonService.add(command("second", null).toBuilder()
                .taxonType("CATEGORY")
                .taxonSlug(null)
                .build());
        assertNull(second.getTaxonSlug());
    }

    /** 자기 자신을 수정할 때는 자기 자신과 중복으로 보지 않는다. */
    @Test
    void 수정은_자기_슬러그를_중복으로_보지_않는다() {
        CmsTaxon.DTO first = cmsTaxonService.add(command("first", null).toBuilder()
                .taxonType("CATEGORY")
                .taxonSlug("news")
                .build());
        CmsTaxon.DTO edited =
                cmsTaxonService.edit(first.toBuilder().taxonName("변경").build());
        assertEquals("변경", edited.getTaxonName());
        assertEquals("news", edited.getTaxonSlug());
    }

    /** 속성 길이 초과는 거부한다. */
    @Test
    void 속성_길이_초과를_거부한다() {
        error(
                CmErrorCode.DATA_VALIDATE_ERROR,
                () -> cmsTaxonService.add(command("first", null).toBuilder()
                        .taxonType("x".repeat(31))
                        .build()));
        error(
                CmErrorCode.DATA_VALIDATE_ERROR,
                () -> cmsTaxonService.add(command("second", null).toBuilder()
                        .taxonSlug("x".repeat(251))
                        .build()));
    }

    /** 직계 조회와 DFS 전위 순회는 경계와 형제 정렬을 보장한다. */
    @Test
    void 직계조회와_DFS는_경계와_형제정렬을_보장한다() {
        add("b-root", null);
        add("b-root2", null);
        add("z", "b-root");
        add("a", "b-root");
        add("grand", "z");
        add("outside", "b-root2");
        assertEquals(List.of("b-root", "b-root2"), ids(cmsTaxonService.listByParent(" ")));
        assertEquals(List.of("b-root", "z", "grand", "a"), ids(cmsTaxonService.listTree("b-root")));
        assertEquals(List.of("b-root", "z", "grand", "a", "b-root2", "outside"), ids(cmsTaxonService.listTree(null)));
    }

    /** 필수값과 미존재는 구분한다. */
    @Test
    void 필수값과_미존재를_구별한다() {
        assertNull(get("missing"));
        error(CmErrorCode.DATA_NOT_FOUND, () -> cmsTaxonService.listByParent("missing"));
        error(CmErrorCode.DATA_NOT_FOUND, () -> cmsTaxonService.changeParentOrder("missing", null, null));
    }

    /** SearchParam 조회로도 정렬 값이 같은 형제 순서가 유지되는지 확인한다. */
    @Test
    void 같은_정렬값의_형제는_OID_순으로_정렬된다() {
        add("root", null);
        add("b", "root");
        add("a", "root");
        add("c", "root");
        // 모두 같은 정렬 값을 갖도록 직접 맞춘다.
        support.transaction(entityManager -> {
            entityManager.find(CmsTaxonEntity.class, "b").setSortOrder(0L);
            entityManager.find(CmsTaxonEntity.class, "a").setSortOrder(0L);
            entityManager.find(CmsTaxonEntity.class, "c").setSortOrder(0L);
            return null;
        });
        assertEquals(List.of("a", "b", "c"), ids(cmsTaxonService.listByParent("root")));
    }

    /** 루트 조회는 부모가 없는 분류만 반환한다. */
    @Test
    void 루트_조회는_부모가_없는_분류만_반환한다() {
        add("root", null);
        add("other", null);
        add("child", "root");
        // 정렬 값 우선이므로 먼저 등록된 root 가 앞선다.
        assertEquals(List.of("root", "other"), ids(cmsTaxonService.listByParent(null)));
    }

    /** slug 조회는 타입이 같을 때만 중복으로 판정한다. */
    @Test
    void slug_조회는_타입과_슬러그_조합을_사용한다() {
        cmsTaxonService.add(command("first", null).toBuilder()
                .taxonType("CATEGORY")
                .taxonSlug("shared")
                .build());
        cmsTaxonService.add(command("second", null).toBuilder()
                .taxonType("TAG")
                .taxonSlug("shared")
                .build());
        error(
                CmErrorCode.ALREADY_REGISTERED_VALUE,
                () -> cmsTaxonService.add(command("third", null).toBuilder()
                        .taxonType("CATEGORY")
                        .taxonSlug("shared")
                        .build()));
    }

    /** 활성·해제 연결 모두 분류를 참조하므로 삭제 시 외래 키 오류 전에 거절하고 이력과 분류를 보존한다. */
    @ParameterizedTest
    @ValueSource(strings = {"ENABLED", "DISABLED"})
    void 콘텐츠_연결_이력이_있는_분류는_삭제할_수_없다(String status) {
        CmsTaxon.DTO taxon = add("category", null);
        support.transaction(entityManager -> {
            CmsContentEntity content = new CmsContentEntity();
            content.setOid("content");
            content.setCntType("PAGE");
            content.setCntStatus("DRAFT");
            content.setCntTitle("초안");
            content.setOwnerUserOid("author");
            entityManager.persist(content);

            CmsContentRevisionEntity revision = new CmsContentRevisionEntity();
            revision.setOid("revision");
            revision.setCntOid(content.getOid());
            revision.setVersionNo(1);
            revision.setCntTitle(content.getCntTitle());
            revision.setBodyFormat("HTML");
            revision.setCntBody("본문");
            entityManager.persist(revision);

            CmsContentTaxonEntity link = new CmsContentTaxonEntity();
            link.setOid("link");
            link.setCntOid(content.getOid());
            link.setRevOid(revision.getOid());
            link.setTaxonOid(taxon.getOid());
            link.setItemStatus(status);
            entityManager.persist(link);
            return null;
        });
        clearInvocations(support.eventPublisher);
        error(CmErrorCode.HAS_CHILDREN, () -> cmsTaxonService.remove(taxon));
        verifyNoInteractions(support.eventPublisher);
        assertEquals("ENABLED", get(taxon.getOid()).getItemStatus());
        support.transaction(entityManager -> {
            assertEquals(
                    status,
                    entityManager.find(CmsContentTaxonEntity.class, "link").getItemStatus());
            return null;
        });

        CmsTaxon.DTO free = add("free", null);
        cmsTaxonService.remove(free);
        assertNull(get(free.getOid()));
    }

    /** 읽기와 저장 모두 실제 서비스 프록시를 사용한다. */
    private CmsTaxon.DTO add(String oid, String parentOid) {
        return cmsTaxonService.add(command(oid, parentOid));
    }

    /** 저장 결과를 다시 읽는다. */
    private CmsTaxon.DTO get(String oid) {
        return cmsTaxonService.get(oid);
    }

    /** 순회 결과에서 식별자만 추출한다. */
    private List<String> ids(List<CmsTaxon.DTO> taxa) {
        return taxa.stream().map(CmsTaxon.DTO::getOid).toList();
    }

    /** 업무 오류 코드까지 검증해 다른 원인의 실패를 통과시키지 않는다. */
    private void error(CmErrorCode expected, Runnable work) {
        CmException exception = assertThrows(CmException.class, work::run);
        assertEquals(expected.getErrorId(), exception.getErrorId());
    }

    /** 분류 추가 명령을 구성한다. */
    private static CmsTaxon.DTO command(String oid, String parentOid) {
        return CmsTaxon.DTO
                .builder()
                .oid(oid)
                .compOid("company")
                .taxonType("CATEGORY")
                .taxonName(oid)
                .taxonSlug(oid)
                .parentOid(parentOid)
                .build();
    }
}

/** 분류 테스트가 공유하는 실제 H2·JPA·Spring 선언적 트랜잭션 구성이다. */
final class TaxonTestSupport implements AutoCloseable {

    private final EntityManagerFactory entityManagerFactory;
    final EventPublisher eventPublisher = mock(EventPublisher.class);

    /** 단일 스키마 테스트 전용 DB를 생성한다. 운영 DB 잠금과 동일함을 의미하지 않는다. */
    TaxonTestSupport() {
        entityManagerFactory = new Configuration()
                .setProperty(
                        "hibernate.connection.url", "jdbc:h2:mem:taxon_" + UUID.randomUUID() + ";LOCK_TIMEOUT=20000")
                .setProperty("hibernate.connection.username", "sa")
                .setProperty("hibernate.connection.password", "")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop")
                .addAnnotatedClass(CmsTaxonEntity.class)
                .addAnnotatedClass(CmsContentEntity.class)
                .addAnnotatedClass(CmsContentRevisionEntity.class)
                .addAnnotatedClass(CmsContentTaxonEntity.class)
                .buildSessionFactory();
    }

    /** 실제 저장소·서비스를 선언적 트랜잭션 프록시로 조립한다. */
    CmsTaxonService service() {
        EntityManager entityManager = SharedEntityManagerCreator.createSharedEntityManager(entityManagerFactory);
        JpaRepositoryFactory factory = new JpaRepositoryFactory(entityManager);
        IdGenerator idGenerator = () -> UUID.randomUUID().toString();
        CmsTaxonJPAdapterRepository adapter = new CmsTaxonJPAdapterRepository(
                factory.getRepository(CmsTaxonJPARepository.class),
                entityManager,
                new ModelMapper(),
                idGenerator,
                parentStatusSql(),
                "",
                changeStatusSql(),
                childrenPathSql());
        CmsContentTaxonJPAdapterRepository links = new CmsContentTaxonJPAdapterRepository(
                factory.getRepository(CmsContentTaxonJPARepository.class),
                entityManager,
                new ModelMapper(),
                idGenerator);
        DefaultCmsTaxonService target = new DefaultCmsTaxonService(idGenerator, adapter, links, eventPublisher);
        ProxyFactory proxyFactory = new ProxyFactory(target);
        TransactionInterceptor transactionInterceptor = new TransactionInterceptor();
        transactionInterceptor.setTransactionManager(new JpaTransactionManager(entityManagerFactory));
        transactionInterceptor.setTransactionAttributeSource(new AnnotationTransactionAttributeSource());
        proxyFactory.addAdvice(transactionInterceptor);
        return (CmsTaxonService) proxyFactory.getProxy();
    }

    @Override
    public void close() {
        entityManagerFactory.close();
    }

    /** 트랜잭션 안에서 작업을 수행하고 커밋한다. */
    void transaction(java.util.function.Function<EntityManager, ?> work) {
        EntityManager entityManager = entityManagerFactory.createEntityManager();
        try {
            entityManager.getTransaction().begin();
            work.apply(entityManager);
            entityManager.getTransaction().commit();
        } catch (RuntimeException e) {
            if (entityManager.getTransaction().isActive()) {
                entityManager.getTransaction().rollback();
            }
            throw e;
        } finally {
            entityManager.close();
        }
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

    /** 자손 경로·깊이를 일괄 갱신하는 표준 UPDATE·재귀 서브쿼리다. */
    static String childrenPathSql() {
        return """
                UPDATE [tree_table_name] t
                SET full_path = (
                    WITH RECURSIVE tree_info(oid, parent_oid, full_path) AS (
                        SELECT oid, parent_oid, CAST(full_path AS VARCHAR(500))
                        FROM [tree_table_name] WHERE oid = :parentOid
                        UNION ALL
                        SELECT c.oid, c.parent_oid, CAST(CONCAT(h.full_path, '/', c.oid) AS VARCHAR(500))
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
}
