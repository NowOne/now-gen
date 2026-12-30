package com.nowone.cms.persistence.jpa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cms.persistence.jpa.entity.CmsContentEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentRevisionEntity;
import com.nowone.cms.persistence.jpa.repository.CmsContentJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsContentRevisionJPARepository;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * 콘텐츠 행 잠금과 동시 저장 시 버전 번호 유일성 검증.
 *
 * <p>리비전 버전 번호 할당은 콘텐츠 행을 비관적 잠금으로 잡은 상태에서 {@code max(version_no) + 1}
 * 로 수행한다. 이 테스트는 두 경합 경로가 같은 버전을 커밋하지 않는지 확인한다.</p>
 *
 * <p>H2 인메모리 DB 의 잠금 동작이 운영 DB 와 동일하다고 단정하지 않는다. 운영 DB 호환 환경에서
 * 추가 검증이 필요하다.</p>
 */
class CmsContentRepositoryLockTest {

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
    void 행_잠금_조회로_콘텐츠를_읽을_수_있다() {
        testSupport.inTransaction(entityManager -> {
            persistContent(entityManager, CONTENT_OID);
            return null;
        });

        CmsContentEntity locked = testSupport.inTransaction(entityManager -> {
            CmsContentJPARepository repository =
                    testSupport.createRepository(entityManager, CmsContentJPARepository.class);

            return repository.findByOidForUpdate(CONTENT_OID).orElse(null);
        });

        assertNotNull(locked);
        assertEquals(CONTENT_OID, locked.getOid());
    }

    @Test
    void 잠금_조회는_없는_콘텐츠에_대해_null을_반환한다() {
        CmsContentEntity locked = testSupport.inTransaction(entityManager -> {
            CmsContentJPARepository repository =
                    testSupport.createRepository(entityManager, CmsContentJPARepository.class);

            return repository.findByOidForUpdate("content-missing").orElse(null);
        });

        assertEquals(null, locked);
    }

    @Test
    void 동시_저장_경합에서_버전_번호_중복이_커밋되지_않는다() throws Exception {
        testSupport.inTransaction(entityManager -> {
            persistContent(entityManager, CONTENT_OID);
            persistRevision(entityManager, "revision-1", CONTENT_OID, 1);
            return null;
        });

        int threadCount = 2;
        CyclicBarrier barrier = new CyclicBarrier(threadCount);
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        List<SaveResult> results = new ArrayList<>();
        try {
            List<Future<SaveResult>> futures = new ArrayList<>();
            for (int i = 0; i < threadCount; i++) {
                futures.add(executor.submit(() -> saveNextRevision(barrier)));
            }

            for (Future<SaveResult> future : futures) {
                results.add(future.get(30, TimeUnit.SECONDS));
            }
        } finally {
            executor.shutdownNow();
        }

        List<Integer> succeededVersions = results.stream()
                .filter(SaveResult::succeeded)
                .map(SaveResult::versionNo)
                .toList();

        assertTrue(succeededVersions.size() >= 1, "성공한 저장이 하나도 없다: " + results);

        Set<Integer> distinctVersions = new HashSet<>(succeededVersions);
        assertEquals(succeededVersions.size(), distinctVersions.size(), "같은 버전 번호가 중복 커밋되었다: " + results);

        List<Integer> committedVersions = testSupport.inTransaction(entityManager -> {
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

        assertEquals(committedVersions.size(), new HashSet<>(committedVersions).size(), "커밋된 버전 번호에 중복이 있다");

        if (succeededVersions.size() == threadCount) {
            // 잠금이 직렬화되었다면 두 저장 모두 성공하고 버전은 2, 3 이 된다.
            assertEquals(List.of(2, 3), succeededVersions.stream().sorted().toList());
            assertEquals(List.of(1, 2, 3), committedVersions);
        } else {
            // 잠금 대기 시간 초과 등으로 한 건이 실패한 경우다. 어떤 경우에도 중복은 없어야 한다.
            assertEquals(1, succeededVersions.size(), "실패한 저장: " + results);
        }
    }

    /**
     * 잠금을 잡고 다음 버전 번호로 리비전을 저장한다.
     *
     * @param barrier 동시 시작을 맞추는 장벽
     * @return 저장 결과
     */
    private SaveResult saveNextRevision(CyclicBarrier barrier) {
        try {
            barrier.await(30, TimeUnit.SECONDS);

            Integer versionNo = testSupport.inTransaction(entityManager -> {
                CmsContentJPARepository contentRepository =
                        testSupport.createRepository(entityManager, CmsContentJPARepository.class);
                CmsContentRevisionJPARepository revisionRepository =
                        testSupport.createRepository(entityManager, CmsContentRevisionJPARepository.class);

                CmsContentEntity locked =
                        contentRepository.findByOidForUpdate(CONTENT_OID).orElse(null);
                if (locked == null) {
                    throw new IllegalStateException("잠금할 콘텐츠를 찾지 못했다");
                }

                Integer maxVersionNo = revisionRepository.findMaxVersionNoByCntOid(CONTENT_OID);
                int nextVersionNo = (maxVersionNo == null ? 0 : maxVersionNo) + 1;

                persistRevision(entityManager, "revision-" + UUID.randomUUID(), CONTENT_OID, nextVersionNo);

                return nextVersionNo;
            });

            return SaveResult.success(versionNo);
        } catch (Exception e) {
            return SaveResult.failure(e);
        }
    }

    /**
     * 콘텐츠 한 건을 저장한다.
     *
     * @param entityManager 엔티티 매니저
     * @param oid 콘텐츠 OID
     */
    private void persistContent(EntityManager entityManager, String oid) {
        CmsContentEntity entity = new CmsContentEntity();
        entity.setOid(oid);
        entity.setCntType("POST");
        entity.setCntStatus("DRAFT");
        entity.setCntTitle("제목");
        entity.setOwnerUserOid("user-1");

        entityManager.persist(entity);
        entityManager.flush();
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

    /**
     * 동시 저장 결과.
     *
     * @param succeeded 저장 성공 여부
     * @param versionNo 저장된 버전 번호
     * @param failureCause 실패 원인
     */
    private record SaveResult(boolean succeeded, Integer versionNo, Throwable failureCause) {

        static SaveResult success(Integer versionNo) {
            return new SaveResult(true, versionNo, null);
        }

        static SaveResult failure(Throwable cause) {
            return new SaveResult(false, null, cause);
        }
    }
}
