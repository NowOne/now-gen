package com.nowone.web.mvc.spring.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.CmConst.ItemStatus;
import com.nowone.cm.data.id.impl.DefaultIdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractTreeJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.UUID;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.AvailableSettings;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;

class TreeSelfChildrenCountQueryTest {

    private static final String QUERY_RESOURCE = "/dbquery/db.query.common.xml";
    private static final String QUERY_KEY = "query.cmm.tree.self.children.useyn.count";
    private static final String FIXTURE_TABLE = "tree_count_fixture";
    private static final String ROOT_OID = "root";
    private static final String CHILD_OID = "child";
    private static final String GRANDCHILD_OID = "grandchild";
    private static final String DISABLED_BRANCH_OID = "disabled-branch";
    private static final String OTHER_ROOT_OID = "other-root";
    private static final String MISSING_OID = "missing";

    /** 관리자 서버가 배포하는 XML에서 어댑터가 사용하는 조회 키와 자리표시자를 검증한다. */
    @Test
    void commonXmlDefinesSelfAndChildrenCountQuery() throws IOException {
        // 테이블 토큰은 어댑터가 치환하고 OID와 상태는 쿼리 매개변수로 바인딩한다.
        assertThat(readCountQuery()).as(QUERY_KEY).isNotBlank().contains("[tree_table_name]", ":oid", ":itemStatus");
    }

    /** 실제 어댑터에서 상태 바인딩과 재귀 순회가 독립적으로 동작하는지 검증한다. */
    @Test
    void adapterCountsSelfAndDescendantsByUseYn() throws IOException {
        Configuration configuration = new Configuration()
                .addAnnotatedClass(TreeNode.class)
                .setProperty(AvailableSettings.JAKARTA_JDBC_URL, "jdbc:h2:mem:tree_count_" + UUID.randomUUID())
                .setProperty(AvailableSettings.JAKARTA_JDBC_USER, "sa")
                .setProperty(AvailableSettings.HBM2DDL_AUTO, "create-drop");

        // Hibernate가 이 테스트 전용 H2 메모리 DB의 기본 스키마에만 테이블을 만든다.
        try (SessionFactory sessionFactory = configuration.buildSessionFactory()) {
            writeFixture(sessionFactory);
            try (EntityManager entityManager = sessionFactory.createEntityManager()) {
                TreeCountAdapter adapter = new TreeCountAdapter(entityManager, readCountQuery());

                assertThat(adapter.countSelfAndChildrenUseYn(ROOT_OID, CmConst.YES))
                        .as("본인·직계 자식·손자 포함, 다른 트리 제외")
                        .isEqualTo(4L);
                assertThat(adapter.countSelfAndChildrenUseYn(CHILD_OID, CmConst.YES))
                        .as("직계 자식부터 시작하면 해당 자식과 손자만 포함")
                        .isEqualTo(2L);
                assertThat(adapter.countSelfAndChildrenUseYn(GRANDCHILD_OID, CmConst.YES))
                        .as("잎 노드만 지정해도 본인 포함")
                        .isEqualTo(1L);
                assertThat(adapter.countSelfAndChildrenUseYn(DISABLED_BRANCH_OID, CmConst.YES))
                        .as("상태가 다른 중간 노드를 건너 그 아래의 활성 손자를 집계")
                        .isEqualTo(1L);
                assertThat(adapter.countSelfAndChildrenUseYn(ROOT_OID, CmConst.NO))
                        .as("비활성 노드만 포함하고 휴지통·삭제 상태는 제외")
                        .isEqualTo(2L);
                assertThat(adapter.countSelfAndChildrenUseYn(OTHER_ROOT_OID, CmConst.YES))
                        .as("다른 트리의 활성 노드는 자신의 트리에서만 집계")
                        .isEqualTo(1L);
                assertThat(adapter.countSelfAndChildrenUseYn(MISSING_OID, CmConst.YES))
                        .isZero();
                assertThat(adapter.countSelfAndChildrenUseYn(MISSING_OID, CmConst.NO))
                        .isZero();
            }
        }
    }

    private static String readCountQuery() throws IOException {
        Properties queries = new Properties();
        // Spring을 기동하지 않고 실행 클래스패스의 실제 SQL 리소스를 읽는다.
        try (InputStream input = TreeSelfChildrenCountQueryTest.class.getResourceAsStream(QUERY_RESOURCE)) {
            assertThat(input).as("관리자 서버의 공통 쿼리 XML").isNotNull();
            queries.loadFromXML(input);
        }
        return queries.getProperty(QUERY_KEY);
    }

    private static void writeFixture(SessionFactory sessionFactory) {
        // 조회용 EntityManager를 열기 전에 데이터 쓰기 트랜잭션을 끝낸다.
        try (EntityManager entityManager = sessionFactory.createEntityManager()) {
            EntityTransaction transaction = entityManager.getTransaction();
            transaction.begin();
            try {
                entityManager.persist(new TreeNode(ROOT_OID, null, ItemStatus.ENABLED));
                entityManager.persist(new TreeNode(CHILD_OID, ROOT_OID, ItemStatus.ENABLED));
                entityManager.persist(new TreeNode(GRANDCHILD_OID, CHILD_OID, ItemStatus.ENABLED));
                entityManager.persist(new TreeNode(DISABLED_BRANCH_OID, ROOT_OID, ItemStatus.DISABLED));
                entityManager.persist(new TreeNode("enabled-below-disabled", DISABLED_BRANCH_OID, ItemStatus.ENABLED));
                entityManager.persist(new TreeNode("disabled-child", ROOT_OID, ItemStatus.DISABLED));
                entityManager.persist(new TreeNode("trashed-child", ROOT_OID, ItemStatus.TRASHED));
                entityManager.persist(new TreeNode("deleted-child", ROOT_OID, ItemStatus.DELETED));
                entityManager.persist(new TreeNode(OTHER_ROOT_OID, null, ItemStatus.ENABLED));
                entityManager.flush();
                transaction.commit();
            } finally {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
            }
        }
    }

    private static final class TreeCountAdapter extends AbstractTreeJPAAdapter<TreeNode, TreeNode, String> {

        private TreeCountAdapter(EntityManager entityManager, String countQuery) {
            super(
                    TreeNode.class,
                    TreeNode.class,
                    entityManager,
                    new ModelMapper(),
                    new DefaultIdGenerator(),
                    "",
                    countQuery,
                    "",
                    "");
        }

        // 집계 테스트에서 사용하지 않는 저장소 계약은 호출되면 즉시 실패한다.
        @Override
        public TreeNode remove(TreeNode dto) {
            throw new UnsupportedOperationException("트리 집계 테스트는 삭제를 지원하지 않는다.");
        }

        @Override
        public int plusSiblingSortOrder(String parentOid, long sortOrder, int value) {
            throw new UnsupportedOperationException("트리 집계 테스트는 형제 정렬 변경을 지원하지 않는다.");
        }

        @Override
        public TreeNode lockByOid(String oid) {
            throw new UnsupportedOperationException("트리 집계 테스트는 배타 락을 지원하지 않는다.");
        }

        @Override
        protected String getTableName() {
            return FIXTURE_TABLE;
        }

        @Override
        protected SearchableJpaRepository<TreeNode, String> getJPARepository() {
            // 집계는 실제 EntityManager로만 수행되므로 Spring Data 저장소는 생성하지 않는다.
            throw new UnsupportedOperationException("트리 집계 테스트는 Spring Data 저장소를 사용하지 않는다.");
        }
    }

    @Entity
    @Table(name = FIXTURE_TABLE)
    static class TreeNode {

        @Id
        @Column(name = "oid")
        private String oid;

        @Column(name = "parent_oid")
        private String parentOid;

        @Column(name = "item_status", nullable = false)
        private String itemStatus;

        protected TreeNode() {}

        private TreeNode(String oid, String parentOid, String itemStatus) {
            this.oid = oid;
            this.parentOid = parentOid;
            this.itemStatus = itemStatus;
        }
    }
}
