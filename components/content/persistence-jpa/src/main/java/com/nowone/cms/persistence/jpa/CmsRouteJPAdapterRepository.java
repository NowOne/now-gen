/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:41
 */

package com.nowone.cms.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.DateUtil;
import com.nowone.cms.cmm.dto.CmsRoute;
import com.nowone.cms.cmm.util.CmsBoardPath;
import com.nowone.cms.persistence.CmsRouteRepository;
import com.nowone.cms.persistence.jpa.entity.CmsRouteEntity;
import com.nowone.cms.persistence.jpa.repository.CmsRouteJPARepository;
import jakarta.persistence.EntityManager;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.modelmapper.ModelMapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.orm.jpa.vendor.HibernateJpaDialect;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("cmsRouteJPAdapterRepository")
public class CmsRouteJPAdapterRepository extends AbstractJPAAdapter<CmsRoute.DTO, CmsRouteEntity, String>
        implements CmsRouteRepository {

    protected final CmsRouteJPARepository cmsRouteJPARepository;

    /**
     * JPA 어댑터 의존성을 구성한다.
     * @param cmsRouteJPARepository 라우트 JPA 저장소
     * @param entityManager 엔티티 매니저
     * @param modelMapper DTO 변환기
     * @param idGenerator 식별자 생성기
     */
    public CmsRouteJPAdapterRepository(
            CmsRouteJPARepository cmsRouteJPARepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(CmsRoute.DTO.class, CmsRouteEntity.class, entityManager, modelMapper, idGenerator);

        this.cmsRouteJPARepository = cmsRouteJPARepository;
    }

    /** @return 라우트 JPA 저장소 */
    @Override
    protected SearchableJpaRepository<CmsRouteEntity, String> getJPARepository() {
        return cmsRouteJPARepository;
    }

    /**
     * DTO를 엔티티로 변환한다.
     * @param dto 원본 DTO
     * @return 변환된 엔티티 또는 null
     */
    @Override
    protected CmsRouteEntity convertToEntity(CmsRoute.DTO dto) {
        if (dto == null) {
            return null;
        }

        CmsRouteEntity entity = new CmsRouteEntity();
        entity.setOid(dto.getOid());
        entity.setCntLocale(dto.getCntLocale());
        entity.setCntPath(dto.getCntPath());
        entity.setCntOid(dto.getCntOid());
        entity.setPrimaryYn(dto.getPrimaryYn());
        entity.setItemStatus(dto.getItemStatus());
        entity.setDeleteUser(dto.getDeleteUser());
        entity.setDeleteTime(dto.getDeleteTime());
        entity.setInsertUser(dto.getInsertUser());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    /**
     * 엔티티를 DTO로 변환한다.
     * @param entity 원본 엔티티
     * @param isOrigin 원본 포함 여부
     * @return 변환된 DTO 또는 null
     */
    @Override
    protected CmsRoute.DTO convertToDTO(CmsRouteEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return CmsRoute.DTO
                .builder()
                .oid(entity.getOid())
                .cntLocale(entity.getCntLocale())
                .cntPath(entity.getCntPath())
                .cntOid(entity.getCntOid())
                .primaryYn(entity.getPrimaryYn())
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
     * @param entity 수정 대상
     * @param dto 수정 명령
     * @return 갱신된 엔티티
     */
    protected CmsRouteEntity updateToEntity(CmsRouteEntity entity, CmsRoute.DTO dto) {

        if (dto.getCntLocale() != null) {
            entity.setCntLocale(dto.getCntLocale());
        }

        if (dto.getCntPath() != null) {
            entity.setCntPath(dto.getCntPath());
        }

        if (dto.getCntOid() != null) {
            entity.setCntOid(dto.getCntOid());
        }

        if (dto.getPrimaryYn() != null) {
            entity.setPrimaryYn(dto.getPrimaryYn());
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

    /**
     * 변경을 즉시 플러시하여 경로 중복을 저장 경로 안에서 변환한다.
     * @param dto 수정 명령
     * @return 저장된 DTO
     * @throws CmException 미존재 또는 경로 중복
     */
    @Override
    @Transactional
    public CmsRoute.DTO edit(CmsRoute.DTO dto) {
        try {
            CmsRouteEntity entity = this.getEntity(dto.getOid());

            if (entity == null) {
                throw new CmException(CmErrorCode.DATA_NOT_FOUND);
            }

            updateToEntity(entity, dto);

            cmsRouteJPARepository.flush();
            return convertToDTO(entity);
        } catch (RuntimeException exception) {
            throw translateRouteConstraint(exception);
        }
    }

    /**
     * 기존 식별자 삭제 경로에 위임한다.
     * @param dto 삭제 명령
     * @return 삭제된 DTO
     */
    @Override
    @Transactional
    public CmsRoute.DTO remove(CmsRoute.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 경로 UNIQUE를 트랜잭션 반환 전에 검증한다.
     * @param dto 저장 명령
     * @return 저장된 라우트
     * @throws CmException 경로 중복
     */
    @Override
    @Transactional
    public CmsRoute.DTO add(CmsRoute.DTO dto) {
        try {
            CmsRoute.DTO saved = super.add(dto);
            cmsRouteJPARepository.flush();
            return saved;
        } catch (RuntimeException exception) {
            throw translateRouteConstraint(exception);
        }
    }

    /** 라우트 경로 UNIQUE만 도메인 중복 오류로 변환하고 다른 무결성 오류는 보존한다. */
    private RuntimeException translateRouteConstraint(RuntimeException exception) {
        RuntimeException translated = exception;
        if (!(exception instanceof DataIntegrityViolationException)) {
            RuntimeException candidate = new HibernateJpaDialect().translateExceptionIfPossible(exception);
            if (candidate != null) {
                translated = candidate;
            }
        }
        if (translated instanceof DataIntegrityViolationException) {
            for (Throwable cause = translated; cause != null; cause = cause.getCause()) {
                if (cause.getMessage() != null
                        && cause.getMessage()
                                .toLowerCase(java.util.Locale.ROOT)
                                .contains("uq_now_cms_route_locale_path")) {
                    return new CmException(CmErrorCode.ALREADY_REGISTERED_VALUE, new String[] {"cntPath"});
                }
            }
        }
        return translated;
    }

    /**
     * 라우트를 행 잠금으로 조회한다.
     * @param oid 식별자
     * @return 라우트 또는 null
     */
    @Override
    @Transactional
    public CmsRoute.DTO findByOidForUpdate(String oid) {
        return cmsRouteJPARepository
                .findByOidForUpdate(oid)
                .map(this::convertToDTO)
                .orElse(null);
    }

    /**
     * 조합의 행을 식별자 오름차순으로 잠근다.
     *
     * @param cntOid 콘텐츠
     * @param cntLocale 로케일
     * @return 잠근 라우트
     */
    @Override
    @Transactional
    public List<CmsRoute.DTO> findByCntOidAndCntLocaleForUpdate(String cntOid, String cntLocale) {
        return cmsRouteJPARepository.findByCntOidAndCntLocaleForUpdate(cntOid, cntLocale).stream()
                .map(this::convertToDTO)
                .toList();
    }

    /**
     * 목록·페이지·검색 건수에 동일 SQL 상태 조건을 적용한다. 후처리나 N+1 조회는 없다.
     * getCountSpecification도 이 확장점을 사용하므로 검색 건수와 페이지가 일치한다.
     * @param searchParam 검색 조건
     * @return 활성 및 비활성 행만 포함하는 검색 명세
     */
    @Override
    protected Specification<CmsRouteEntity> getSpecification(SearchParam searchParam) {
        return super.getSpecification(searchParam)
                .and((root, query, builder) -> root.get("itemStatus").in("ENABLED", "DISABLED"));
    }

    /**
     * 전체 건수에도 목록과 같은 상태 범위를 적용한다.
     * @return 활성 및 비활성 라우트 수
     */
    @Override
    protected long countAllEntity() {
        return cmsRouteJPARepository.count(
                (root, query, builder) -> root.get("itemStatus").in("ENABLED", "DISABLED"));
    }

    /** 사이트 조립에서만 필요한 게시판·이력 조건은 이 조회를 호출할 때 해석한다. */
    static final String LIVE_CONTENT = """
          and c.itemStatus='ENABLED' and c.cntStatus<>'ARCHIVED' and v.itemStatus='ENABLED'
          and not exists (select stop.oid from CmsContentPubEventEntity stop
              where stop.cntOid=c.oid and stop.revOid=v.oid and stop.pubStatus='UNPUBLISHED'
              and not exists (select pub.oid from CmsContentPubEventEntity pub
                  where pub.cntOid=c.oid and pub.revOid=v.oid and pub.pubStatus='PUBLISHED'
                    and (coalesce(pub.publishedTime,pub.insertTime,0),pub.insertTime,pub.oid)
                      > (coalesce(stop.publishedTime,stop.insertTime,0),stop.insertTime,stop.oid)))
            """;

    // 사내 연결은 해제되었거나 게시판이 중단되어도 공개 전환의 근거가 되지 않는다.
    private static final String STAFF_LINK = """
        select s.oid from CmsContentBoardEntity s
        where s.cmsBoard.boardType in :staffTypes and s.cntOid =
        """;

    @Override
    public boolean hasStaffBoard(String cntOid) {
        return !entityManager
                .createQuery(STAFF_LINK + ":cntOid", String.class)
                .setParameter("cntOid", cntOid)
                .setParameter("staffTypes", CmsBoardPath.STAFF_TYPES)
                .setMaxResults(1)
                .getResultList()
                .isEmpty();
    }

    private static final String SITE = """
         from CmsRouteEntity r
        join CmsContentEntity c on c.oid = r.cntOid
        join CmsContentRevisionEntity v on v.oid = c.liveRevOid and v.cntOid = c.oid
        where r.itemStatus='ENABLED' and r.cntLocale=:locale
        """ + LIVE_CONTENT + " and not exists (" + STAFF_LINK + "c.oid)" + """
          and ((:pages=true and c.cntType='PAGE') or
              (c.cntType='POST' and exists (select m.oid from CmsContentBoardEntity m
                 where m.cntOid=c.oid and m.itemStatus='ENABLED' and m.boardOid in :boards
                   and m.cmsBoard.itemStatus='ENABLED')))
          and not exists (select x.oid from CmsContentBoardEntity x where x.cntOid=c.oid
              and x.itemStatus='ENABLED' and (c.cntType='PAGE' or x.boardOid not in :allowed))
        """;

    private static final String ORDER = """
         order by (select max(e.publishedTime) from CmsContentPubEventEntity e
              where e.cntOid=c.oid and e.revOid=v.oid and e.pubStatus='PUBLISHED') desc nulls last, r.oid desc
        """;

    private <T> jakarta.persistence.TypedQuery<T> siteQuery(
            CmsRoute.Site site, boolean search, String query, Class<T> type) {
        List<String> boards = search ? site.allowedBoards() : site.board() == null ? List.of() : List.of(site.board());
        return entityManager
                .createQuery(query, type)
                .setParameter("locale", site.locale())
                .setParameter("pages", search || site.board() == null)
                .setParameter("boards", boards)
                .setParameter("staffTypes", CmsBoardPath.STAFF_TYPES)
                .setParameter("allowed", site.allowedBoards());
    }

    @Override
    public List<CmsRoute.DTO> siteRoutes(CmsRoute.Site site, String path, int offset, int size) {
        String filter = path == null ? " and r.primaryYn='Y' " : """
          and r.cntPath=:path and exists (
              select p.oid from CmsRouteEntity p where p.cntOid=r.cntOid and p.cntLocale=r.cntLocale
                and p.primaryYn='Y' and p.itemStatus='ENABLED')
        """;
        jakarta.persistence.TypedQuery<CmsRouteEntity> query =
                siteQuery(site, false, "select r " + SITE + filter + ORDER, CmsRouteEntity.class);
        if (path != null) query.setParameter("path", path);
        return query.setFirstResult(offset).setMaxResults(size).getResultList().stream()
                .map(this::convertToDTO)
                .toList();
    }

    @Override
    public CmsRoute.Results search(CmsRoute.Site site, String keyword, int offset, int size) {
        // 게시판을 여러 개 연결해도 대표 주소당 한 건이다. LIKE 와일드카드도 글자 그대로 찾는다.
        String where = SITE + """
          and r.primaryYn='Y'
          and (locate(lower(:term),lower(v.cntTitle))>0 or locate(lower(:term),lower(v.cntSummary))>0)
        """;
        long total = siteQuery(site, true, "select count(r) " + where, Long.class)
                .setParameter("term", keyword)
                .getSingleResult();
        if (offset >= total) return new CmsRoute.Results(total, List.of());
        List<Match> rows = siteQuery(
                        site, true, "select r.cntPath,c.oid,v.cntTitle,v.cntSummary " + where + ORDER, Match.class)
                .setParameter("term", keyword)
                .setFirstResult(offset)
                .setMaxResults(size)
                .getResultList();
        Map<String, String> boards =
                preferredBoards(site, rows.stream().map(Match::oid).toList());
        return new CmsRoute.Results(
                total,
                rows.stream()
                        .map(row -> new CmsRoute.Hit(row.path(), boards.get(row.oid()), row.title(), row.summary()))
                        .toList());
    }

    private record Match(String path, String oid, String title, String summary) {}

    /** 화면에 나오는 글만 한 번에 조회하고 사이트 설정 순서로 대표 게시판을 고른다. */
    @Override
    public Map<String, String> preferredBoards(CmsRoute.Site site, List<String> ids) {
        Map<String, String> selected = new HashMap<>();
        List<String> order = site.allowedBoards();
        if (ids.isEmpty() || order.isEmpty()) return selected;
        for (Object[] row : entityManager
                .createQuery("""
                select m.cntOid,m.boardOid from CmsContentBoardEntity m
                where m.cntOid in :ids and m.boardOid in :boards
                  and m.itemStatus='ENABLED' and m.cmsBoard.itemStatus='ENABLED'
                and not exists (
                """ + STAFF_LINK + "m.cntOid)", Object[].class)
                .setParameter("staffTypes", CmsBoardPath.STAFF_TYPES)
                .setParameter("ids", ids)
                .setParameter("boards", order)
                .getResultList()) {
            selected.merge((String) row[0], (String) row[1], (a, b) -> order.indexOf(a) < order.indexOf(b) ? a : b);
        }
        return selected;
    }
}
