package com.nowone.cms.persistence.jpa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cms.persistence.jpa.entity.CmsContentEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentRevisionEntity;
import com.nowone.cms.persistence.jpa.repository.CmsContentRevisionJPARepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@code now_cms_cnt_rev} 의 DBML 제약과 조회 계약 검증.
 *
 * <p>DBML 은 {@code (cnt_oid, version_no)} 에 UNIQUE 를 정의하고 {@code version_no} 를
 * {@code not null} 으로 지정한다. Stage 2 에서 엔티티 매핑에 반영했으므로 실제 H2 스키마에서
 * 위반이 거부되는지 확인한다.</p>
 */
class CmsContentRevisionConstraintTest {

    private static final String CONTENT_OID = "content-1";

    private static final String COMP_OID = "company-1";

    private CmsJpaTestSupport testSupport;

    @BeforeEach
    void setUp() {
        testSupport = CmsJpaTestSupport.create(CmsContentEntity.class, CmsContentRevisionEntity.class);
    }

    @AfterEach
    void tearDown() {
        testSupport.close();
    }

    @Test
    void 같은_콘텐츠의_같은_버전번호는_저장할_수_없다() {
        testSupport.inTransaction(entityManager -> {
            persistRevision(entityManager, "revision-1", CONTENT_OID, 1);
            return null;
        });

        assertThrows(
                RuntimeException.class,
                () -> testSupport.inTransaction(entityManager -> {
                    persistRevision(entityManager, "revision-2", CONTENT_OID, 1);
                    return null;
                }));
    }

    @Test
    void 다른_콘텐츠는_같은_버전번호를_쓸_수_있다() {
        testSupport.inTransaction(entityManager -> {
            persistRevision(entityManager, "revision-1", CONTENT_OID, 1);
            persistRevision(entityManager, "revision-2", "content-2", 1);
            return null;
        });

        List<Integer> versions = testSupport.inTransaction(entityManager -> {
            return entityManager
                    .createQuery(
                            "select r from CmsContentRevisionEntity r where r.cntOid = :cntOid order by r.versionNo asc",
                            CmsContentRevisionEntity.class)
                    .setParameter("cntOid", CONTENT_OID)
                    .getResultList()
                    .stream()
                    .map(CmsContentRevisionEntity::getVersionNo)
                    .toList();
        });

        assertEquals(List.of(1), versions);
    }

    @Test
    void 버전번호는_널이_될_수_없다() {
        assertThrows(
                RuntimeException.class,
                () -> testSupport.inTransaction(entityManager -> {
                    persistRevision(entityManager, "revision-1", CONTENT_OID, null);
                    return null;
                }));
    }

    @Test
    void 리비전_이력은_버전_오름차순으로_조회된다() {
        testSupport.inTransaction(entityManager -> {
            persistRevision(entityManager, "revision-3", CONTENT_OID, 3);
            persistRevision(entityManager, "revision-1", CONTENT_OID, 1);
            persistRevision(entityManager, "revision-2", CONTENT_OID, 2);
            return null;
        });

        List<Integer> versions = testSupport.inTransaction(entityManager -> {
            return entityManager
                    .createQuery(
                            "select r from CmsContentRevisionEntity r where r.cntOid = :cntOid order by r.versionNo asc",
                            CmsContentRevisionEntity.class)
                    .setParameter("cntOid", CONTENT_OID)
                    .getResultList()
                    .stream()
                    .map(CmsContentRevisionEntity::getVersionNo)
                    .toList();
        });

        assertEquals(List.of(1, 2, 3), versions);
    }

    @Test
    void 최신_버전번호는_최대값을_반환하고_리비전이_없으면_null이다() {
        testSupport.inTransaction(entityManager -> {
            persistRevision(entityManager, "revision-1", CONTENT_OID, 1);
            persistRevision(entityManager, "revision-2", CONTENT_OID, 2);
            return null;
        });

        Integer maxVersionNo = testSupport.inTransaction(entityManager -> {
            CmsContentRevisionJPARepository repository =
                    testSupport.createRepository(entityManager, CmsContentRevisionJPARepository.class);

            return repository.findMaxVersionNoByCntOid(CONTENT_OID);
        });

        assertEquals(2, maxVersionNo);

        Integer emptyMaxVersionNo = testSupport.inTransaction(entityManager -> {
            CmsContentRevisionJPARepository repository =
                    testSupport.createRepository(entityManager, CmsContentRevisionJPARepository.class);

            return repository.findMaxVersionNoByCntOid("content-empty");
        });

        assertNull(emptyMaxVersionNo);
    }

    @Test
    void 리비전_조회는_다른_콘텐츠의_리비전을_섞지_않는다() {
        testSupport.inTransaction(entityManager -> {
            persistRevision(entityManager, "revision-1", CONTENT_OID, 1);
            persistRevision(entityManager, "revision-other", "content-2", 1);
            return null;
        });

        List<String> oids = testSupport.inTransaction(entityManager -> {
            return entityManager
                    .createQuery(
                            "select r from CmsContentRevisionEntity r where r.cntOid = :cntOid order by r.versionNo asc",
                            CmsContentRevisionEntity.class)
                    .setParameter("cntOid", CONTENT_OID)
                    .getResultList()
                    .stream()
                    .map(CmsContentRevisionEntity::getOid)
                    .toList();
        });

        assertEquals(List.of("revision-1"), oids);
        assertTrue(oids.size() == 1);
        assertNotNull(oids.get(0));
    }

    /**
     * 리비전 한 건을 저장한다.
     *
     * @param entityManager 엔티티 매니저
     * @param oid 리비전 OID
     * @param cntOid 콘텐츠 OID
     * @param versionNo 버전 번호
     */
    private void persistRevision(EntityManager entityManager, String oid, String cntOid, Integer versionNo) {
        CmsContentRevisionEntity entity = new CmsContentRevisionEntity();
        entity.setOid(oid);
        entity.setCntOid(cntOid);
        entity.setVersionNo(versionNo);
        entity.setCntTitle("제목");
        entity.setBodyFormat("HTML");
        entity.setCntBody("본문");

        entityManager.persist(entity);
        entityManager.flush();
    }
}
