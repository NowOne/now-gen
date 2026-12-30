package com.nowone.cms.persistence.jpa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.nowone.cm.constant.CmConst;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.persistence.jpa.entity.CmsContentEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentRevisionEntity;
import com.nowone.cms.persistence.jpa.repository.CmsContentJPARepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;

/**
 * 콘텐츠 영속성 어댑터의 포인터 조작과 논리 삭제 계약 검증.
 *
 * <p>작업중 리비전 포인터는 일반 저장 경로만 움직이고, 서비스중 리비전 포인터와 게시 상태는 발행
 * 전환 전용 operation 만 함께 바꾼다. 콘텐츠 삭제는 물리 삭제가 아니라 논리 삭제다.</p>
 */
class CmsContentAdapterRepositoryTest {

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
    void 작업중_리비전_포인터_이동은_서비스중_포인터를_바꾸지_않는다() {
        testSupport.inTransaction(entityManager -> {
            persistContent(entityManager, CONTENT_OID, "draft-1", "live-1");

            CmsContentJPAdapterRepository adapter = createAdapter(entityManager);
            CmsContent.DTO updated = adapter.updateDraftRevision(CONTENT_OID, "draft-2");

            assertNotNull(updated);
            assertEquals("draft-2", updated.getDraftRevOid());
            assertEquals("live-1", updated.getLiveRevOid());

            return null;
        });
    }

    @Test
    void 발행_전환은_서비스중_포인터와_게시_상태를_함께_바꾼다() {
        testSupport.inTransaction(entityManager -> {
            persistContent(entityManager, CONTENT_OID, "draft-2", "live-1");

            CmsContentJPAdapterRepository adapter = createAdapter(entityManager);
            CmsContent.DTO updated = adapter.publishLiveRevision(CONTENT_OID, "draft-2");

            assertNotNull(updated);
            assertEquals("draft-2", updated.getLiveRevOid());
            assertEquals("draft-2", updated.getDraftRevOid());
            assertEquals(CmsConst.ContentStatus.PUBLISHED, updated.getCntStatus());

            return null;
        });
    }

    @Test
    void 삭제는_물리_삭제가_아니고_포인터와_이력을_보존한다() {
        testSupport.inTransaction(entityManager -> {
            persistContent(entityManager, CONTENT_OID, "draft-1", "live-1");
            persistRevision(entityManager, "revision-1", CONTENT_OID, 1);

            CmsContentJPAdapterRepository adapter = createAdapter(entityManager);
            CmsContent.DTO removed = adapter.remove(CmsContent.DTO
                    .builder()
                    .oid(CONTENT_OID)
                    .updateUser("user-1")
                    .build());

            assertNotNull(removed);
            assertEquals(CmConst.ItemStatus.DELETED, removed.getItemStatus());
            assertEquals("draft-1", removed.getDraftRevOid());
            assertEquals("live-1", removed.getLiveRevOid());

            return null;
        });

        String itemStatus = testSupport.inTransaction(entityManager -> {
            CmsContentJPARepository repository =
                    testSupport.createRepository(entityManager, CmsContentJPARepository.class);

            return repository
                    .findById(CONTENT_OID)
                    .map(CmsContentEntity::getItemStatus)
                    .orElse(null);
        });

        assertEquals(CmConst.ItemStatus.DELETED, itemStatus);
    }

    @Test
    void 없는_콘텐츠의_포인터_조작은_null을_반환한다() {
        testSupport.inTransaction(entityManager -> {
            CmsContentJPAdapterRepository adapter = createAdapter(entityManager);

            assertNull(adapter.getForUpdate("content-missing"));
            assertNull(adapter.updateDraftRevision("content-missing", "draft-2"));
            assertNull(adapter.publishLiveRevision("content-missing", "live-2"));
            assertNull(adapter.remove("content-missing"));

            return null;
        });
    }

    /**
     * 어댑터를 만든다.
     *
     * @param entityManager 엔티티 매니저
     * @return 콘텐츠 어댑터
     */
    private CmsContentJPAdapterRepository createAdapter(EntityManager entityManager) {
        CmsContentJPARepository repository = testSupport.createRepository(entityManager, CmsContentJPARepository.class);

        return new CmsContentJPAdapterRepository(repository, entityManager, new ModelMapper(), () -> "generated-oid");
    }

    /**
     * 콘텐츠 한 건을 저장한다.
     *
     * @param entityManager 엔티티 매니저
     * @param oid 콘텐츠 OID
     * @param draftRevOid 작업중 리비전 OID
     * @param liveRevOid 서비스중 리비전 OID
     */
    private void persistContent(EntityManager entityManager, String oid, String draftRevOid, String liveRevOid) {
        CmsContentEntity entity = new CmsContentEntity();
        entity.setOid(oid);
        entity.setDraftRevOid(draftRevOid);
        entity.setLiveRevOid(liveRevOid);
        entity.setCntType("POST");
        entity.setCntStatus(CmsConst.ContentStatus.DRAFT);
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
}
