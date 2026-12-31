/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-06 17:45:34
 */

package com.nowone.cms.persistence.jpa;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.DateUtil;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.util.CmsBoardPath;
import com.nowone.cms.persistence.CmsContentRepository;
import com.nowone.cms.persistence.jpa.entity.CmsContentEntity;
import com.nowone.cms.persistence.jpa.repository.CmsContentJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsContentPubEventJPARepository;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
/**
 * {@code CmsContent} 영속성 어댑터.
 *
 * <p>{@code CmsContent.DTO} 의 {@code now_cms_cnt_rev} 대응 9개 필드({@code bodyFormat}
 * {@code cntBody} {@code metaJson} {@code seoTitle} {@code seoDescription} {@code canonicalUrl}
 * {@code robots} {@code ogImageMediaOid} {@code changeNote})는 {@code now_cms_cnt} 테이블에 대응
 * 컬럼이 없다. 이 어댑터는 그 필드를 <strong>쓰지도 읽지도 않는다.</strong> 채움은
 * {@code service-default} 가 리비전에서 가져와 수행한다.</p>
 *
 * <p>또한 이 9개 필드는 {@code now_cms_cnt} 에 대응 컬럼이 없으므로 검색 컬럼으로 쓸 수 없다.
 * 검색은 {@code AbstractJPAAdapter.resolvePath()} 가 엔티티 속성 기준으로 찾기 때문이다.</p>
 */
@Repository("cmsContentJPAdapterRepository")
public class CmsContentJPAdapterRepository extends AbstractJPAAdapter<CmsContent.DTO, CmsContentEntity, String>
        implements CmsContentRepository {

    protected final CmsContentJPARepository jpaRepository;

    public CmsContentJPAdapterRepository(
            CmsContentJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(CmsContent.DTO.class, CmsContentEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public ListPage posts(String title, String board, String view, String kind, int offset, int size) {
        String filter = switch (view) {
            case "PUBLISHED" ->
                " and exists (select v.oid from CmsContentRevisionEntity v where v.oid=c.liveRevOid and v.cntOid=c.oid "
                        + CmsRouteJPAdapterRepository.LIVE_CONTENT + ")";
            case "SCHEDULED" ->
                " and exists (select e.oid from CmsContentPubEventEntity e where e.cntOid=c.oid and e.itemStatus='ENABLED' and "
                        + CmsContentPubEventJPARepository.ACTIVE + ")";
            case "DRAFT" -> " and c.cntStatus='DRAFT'";
            case "REVIEW" -> " and c.cntStatus='REVIEW'";
            default -> "";
        };
        String from = """
            from CmsContentEntity c where (:kind='' or c.cntType=:kind)
            and lower(c.cntTitle) like lower(:title) escape '!'
            and (:board='' or exists (select m.oid from CmsContentBoardEntity m where m.cntOid=c.oid
              and m.itemStatus='ENABLED' and m.cmsBoard.itemStatus='ENABLED' and m.boardOid=:board))
            """
                + ("TRASH".equals(view) ? " and c.itemStatus in ('DELETED','TRASHED')" : " and c.itemStatus='ENABLED'")
                + filter;
        String pattern = "%" + title.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        long total = entityManager
                .createQuery("select count(c) " + from, Long.class)
                .setParameter("kind", kind)
                .setParameter("board", board)
                .setParameter("title", pattern)
                .getSingleResult();
        List<CmsContent.DTO> rows = entityManager
                .createQuery("select c " + from + " order by c.updateTime desc, c.oid desc", CmsContentEntity.class)
                .setParameter("kind", kind)
                .setParameter("board", board)
                .setParameter("title", pattern)
                .setFirstResult(offset)
                .setMaxResults(size)
                .getResultList()
                .stream()
                .map(this::convertToDTO)
                .toList();
        Map<String, List<String>> boards = new HashMap<>();
        if (!rows.isEmpty()) {
            for (Object[] link : entityManager
                    .createQuery("""
                select m.cntOid, m.cmsBoard.boardName from CmsContentBoardEntity m
                where m.cntOid in :ids and m.itemStatus='ENABLED' and m.cmsBoard.itemStatus='ENABLED'
                order by m.primaryYn desc, m.cmsBoard.boardName
                """, Object[].class)
                    .setParameter(
                            "ids", rows.stream().map(CmsContent.DTO::getOid).toList())
                    .getResultList()) {
                boards.computeIfAbsent((String) link[0], key -> new ArrayList<>())
                        .add((String) link[1]);
            }
        }
        return new ListPage(rows, total, boards);
    }

    @Override
    protected SearchableJpaRepository<CmsContentEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected CmsContentEntity convertToEntity(CmsContent.DTO dto) {
        if (dto == null) {
            return null;
        }

        CmsContentEntity entity = new CmsContentEntity();
        entity.setOid(dto.getOid());
        entity.setDraftRevOid(dto.getDraftRevOid());
        entity.setLiveRevOid(dto.getLiveRevOid());
        entity.setCntType(dto.getCntType());
        entity.setCntStatus(dto.getCntStatus());
        entity.setCntTitle(dto.getCntTitle());
        entity.setCntSummary(dto.getCntSummary());
        entity.setOwnerUserOid(dto.getOwnerUserOid());
        entity.setItemStatus(dto.getItemStatus());
        entity.setDeleteUser(dto.getDeleteUser());
        entity.setDeleteTime(dto.getDeleteTime());
        entity.setInsertUser(dto.getInsertUser());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected CmsContent.DTO convertToDTO(CmsContentEntity entity, boolean isOrigin) {
        return contentDto(entity);
    }

    static CmsContent.DTO contentDto(CmsContentEntity entity) {
        if (entity == null) {
            return null;
        }

        return CmsContent.DTO
                .builder()
                .oid(entity.getOid())
                .draftRevOid(entity.getDraftRevOid())
                .liveRevOid(entity.getLiveRevOid())
                .cntType(entity.getCntType())
                .cntStatus(entity.getCntStatus())
                .cntTitle(entity.getCntTitle())
                .cntSummary(entity.getCntSummary())
                .ownerUserOid(entity.getOwnerUserOid())
                .itemStatus(entity.getItemStatus())
                .deleteUser(entity.getDeleteUser())
                .deleteTime(entity.getDeleteTime())
                .insertUser(entity.getInsertUser())
                .updateUser(entity.getUpdateUser())
                .insertTime(entity.getInsertTime())
                .updateTime(entity.getUpdateTime())
                .build();
    }

    /**
     * 수정시 입력값 검사하여 변경한다.
     * @param entity
     * @param dto
     * @return
     */
    protected CmsContentEntity updateToEntity(CmsContentEntity entity, CmsContent.DTO dto) {

        if (dto.getDraftRevOid() != null) {
            entity.setDraftRevOid(dto.getDraftRevOid());
        }

        if (dto.getLiveRevOid() != null) {
            entity.setLiveRevOid(dto.getLiveRevOid());
        }

        if (dto.getCntType() != null) {
            entity.setCntType(dto.getCntType());
        }

        if (dto.getCntStatus() != null) {
            entity.setCntStatus(dto.getCntStatus());
        }

        if (dto.getCntTitle() != null) {
            entity.setCntTitle(dto.getCntTitle());
        }

        if (dto.getCntSummary() != null || dto.getDraftRevOid() != null && dto.getCntTitle() != null) {
            entity.setCntSummary(dto.getCntSummary());
        }

        if (dto.getOwnerUserOid() != null) {
            entity.setOwnerUserOid(dto.getOwnerUserOid());
        }

        if (dto.getItemStatus() != null) {
            entity.setItemStatus(dto.getItemStatus());
        }

        if (dto.getDeleteUser() != null) {
            entity.setDeleteUser(dto.getDeleteUser());
        }

        if (dto.getDeleteTime() != null) {
            entity.setDeleteTime(dto.getDeleteTime());
        }

        if (dto.getInsertUser() != null) {
            entity.setInsertUser(dto.getInsertUser());
        }

        if (dto.getUpdateUser() != null) {
            entity.setUpdateUser(dto.getUpdateUser());
        }

        long curTime = DateUtil.currentTime();
        entity.setUpdateTime(curTime);

        return entity;
    }

    @Override
    @Transactional
    public CmsContent.DTO edit(CmsContent.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public CmsContent.DTO remove(CmsContent.DTO dto) {
        String oid = dto.getOid();

        return remove(oid, dto.getUpdateUser());
    }

    // 소스 생성후 추가된 메소드  =========================================================

    // 단건·목록·건수 모두 게시판과 게시본의 같은 연결을 요구한다.
    private static final String STAFF_FROM = """
            from CmsContentBoardEntity m join m.cmsContent c join m.cmsBoard b
            join CmsContentRevisionEntity v on v.oid=c.liveRevOid and v.cntOid=c.oid
            where m.boardOid=:board and m.itemStatus='ENABLED'
            and b.boardType in :types and b.itemStatus='ENABLED' and c.cntType='POST'
            and not exists (select x.oid from CmsContentBoardEntity x where x.cntOid=c.oid and x.boardOid<>m.boardOid)
            """ + CmsRouteJPAdapterRepository.LIVE_CONTENT;

    private static final String STAFF_FIELDS = "select c.oid,v.cntTitle,c.ownerUserOid,c.insertTime,v.oid,";

    private <T> jakarta.persistence.TypedQuery<T> staffQuery(String board, String query, Class<T> type) {
        return entityManager
                .createQuery(query, type)
                .setParameter("board", board)
                .setParameter("types", CmsBoardPath.STAFF_TYPES);
    }

    @Override
    public StaffPage staffPosts(String board, String title, int offset, int size) {
        String from = STAFF_FROM + " and locate(lower(:title),lower(v.cntTitle))>0";
        long total = staffQuery(board, "select count(c) " + from, Long.class)
                .setParameter("title", title)
                .getSingleResult();
        List<StaffRow> rows = staffQuery(
                        board, STAFF_FIELDS + "'' " + from + " order by c.insertTime desc,c.oid desc", StaffRow.class)
                .setParameter("title", title)
                .setFirstResult(offset)
                .setMaxResults(size)
                .getResultList();
        return new StaffPage(rows, total);
    }

    @Override
    public StaffRow staffPost(String board, String oid) {
        return staffQuery(board, STAFF_FIELDS + "v.cntBody " + STAFF_FROM + " and c.oid=:oid", StaffRow.class)
                .setParameter("oid", oid)
                .getSingleResultOrNull();
    }

    /**
     * 콘텐츠를 논리 삭제한다.
     *
     * <p>물리 삭제하지 않고 행 수명주기 상태를 {@code DELETED} 로 전환한다. 리비전 이력과 작업중·
     * 서비스중 리비전 포인터는 보존한다.</p>
     *
     * @param oid 삭제할 콘텐츠 OID
     * @return 삭제 처리된 콘텐츠. 대상이 없으면 null
     */
    @Override
    @Transactional
    public CmsContent.DTO remove(String oid) {
        return remove(oid, null);
    }

    /**
     * 콘텐츠를 논리 삭제한다.
     *
     * <p>물리 삭제하지 않고 행 수명주기 상태를 {@code DELETED} 로 전환한다. 리비전 이력과 작업중·
     * 서비스중 리비전 포인터는 보존한다.</p>
     *
     * @param oid 삭제할 콘텐츠 OID
     * @param deleteUser 삭제자 OID
     * @return 삭제 처리된 콘텐츠. 대상이 없으면 null
     */
    @Transactional
    public CmsContent.DTO remove(String oid, String deleteUser) {
        CmsContentEntity entity = this.getEntity(oid);

        if (entity == null) {
            return null;
        }

        long currentTime = DateUtil.currentTime();

        entity.setItemStatus(CmConst.ItemStatus.DELETED);
        entity.setDeleteUser(deleteUser);
        entity.setDeleteTime(currentTime);
        entity.setUpdateUser(deleteUser);
        // 공통 PreUpdate가 정한 실제 시각을 다음 복구 명령의 충돌 검사에 사용한다.
        entityManager.flush();

        return convertToDTO(entity);
    }

    /**
     * 콘텐츠를 행 잠금으로 조회한다.
     *
     * @param oid 조회할 콘텐츠 OID
     * @return 잠금된 콘텐츠. 없으면 null
     */
    @Override
    @Transactional
    public CmsContent.DTO getForUpdate(String oid) {
        if (oid == null) {
            return null;
        }

        return jpaRepository
                .findByOidForUpdate(oid)
                .map(entity -> convertToDTO(entity))
                .orElse(null);
    }

    /**
     * 작업중 리비전 포인터를 이동시킨다.
     *
     * <p>서비스중 리비전 포인터와 콘텐츠 상태는 변경하지 않는다.</p>
     *
     * @param oid 대상 콘텐츠 OID
     * @param draftRevOid 이동시킬 작업중 리비전 OID
     * @return 갱신된 콘텐츠. 대상이 없으면 null
     */
    @Override
    @Transactional
    public CmsContent.DTO updateDraftRevision(String oid, String draftRevOid) {
        CmsContentEntity entity = this.getEntity(oid);

        if (entity == null) {
            return null;
        }

        entity.setDraftRevOid(draftRevOid);
        entity.setUpdateTime(DateUtil.currentTime());

        return convertToDTO(entity);
    }

    @Override
    public boolean recoveryRouteConflict(String oid) {
        return !entityManager
                .createQuery("""
            select r.cntLocale from CmsRouteEntity r
            where r.cntOid=:oid and r.primaryYn='Y'
            group by r.cntLocale
            having count(r)>1 or sum(case when r.itemStatus='ENABLED' then 0 else 1 end)>0
            """, String.class)
                .setParameter("oid", oid)
                .setMaxResults(1)
                .getResultList()
                .isEmpty();
    }

    @Override
    @Transactional
    public CmsContent.DTO recoverDraft(String oid, String operatorOid) {
        CmsContentEntity entity = entityManager.find(CmsContentEntity.class, oid);
        entity.setLiveRevOid(null);
        entity.setCntStatus(CmsConst.ContentStatus.DRAFT);
        entity.setItemStatus(CmConst.ItemStatus.ENABLED);
        entity.setDeleteTime(null);
        entity.setDeleteUser(null);
        entity.setUpdateUser(operatorOid);
        entityManager.flush();
        return convertToDTO(entity);
    }

    @Override
    @Transactional
    public CmsContent.DTO withdraw(String oid) {
        CmsContentEntity entity = getEntity(oid);
        entity.setLiveRevOid(null);
        if (CmsConst.ContentStatus.PUBLISHED.equals(entity.getCntStatus())) {
            entity.setCntStatus(CmsConst.ContentStatus.DRAFT);
        }
        entity.setUpdateTime(DateUtil.currentTime());
        return convertToDTO(entity);
    }

    /**
     * 서비스중 리비전 포인터와 게시 상태를 함께 전환한다.
     *
     * @param oid 대상 콘텐츠 OID
     * @param liveRevOid 서비스중으로 전환할 리비전 OID
     * @return 갱신된 콘텐츠. 대상이 없으면 null
     */
    @Override
    @Transactional
    public CmsContent.DTO publishLiveRevision(String oid, String liveRevOid) {
        CmsContentEntity entity = this.getEntity(oid);

        if (entity == null) {
            return null;
        }

        entity.setLiveRevOid(liveRevOid);
        // 예약 뒤 새로 저장한 초안은 발행 대상으로 바꾸지 않는다.
        if (liveRevOid.equals(entity.getDraftRevOid())) {
            entity.setCntStatus(CmsConst.ContentStatus.PUBLISHED);
        }
        entity.setUpdateTime(DateUtil.currentTime());
        entityManager.flush();
        return convertToDTO(entity);
    }
}
