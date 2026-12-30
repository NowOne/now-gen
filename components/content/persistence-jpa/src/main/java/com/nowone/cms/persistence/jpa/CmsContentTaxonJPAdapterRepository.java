/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:17
 */

package com.nowone.cms.persistence.jpa;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.util.DateUtil;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import com.nowone.cms.cmm.dto.CmsContentTaxon;
import com.nowone.cms.persistence.CmsContentTaxonRepository;
import com.nowone.cms.persistence.jpa.entity.CmsContentEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentRevisionEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentTaxonEntity;
import com.nowone.cms.persistence.jpa.repository.CmsContentTaxonJPARepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.JoinType;
import java.util.HashMap;
import java.util.Map;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("cmsContentTaxonJPAdapterRepository")
public class CmsContentTaxonJPAdapterRepository
        extends AbstractJPAAdapter<CmsContentTaxon.DTO, CmsContentTaxonEntity, String>
        implements CmsContentTaxonRepository {

    protected final CmsContentTaxonJPARepository jpaRepository;

    public CmsContentTaxonJPAdapterRepository(
            CmsContentTaxonJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(CmsContentTaxon.DTO.class, CmsContentTaxonEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<CmsContentTaxonEntity, String> getJPARepository() {
        return jpaRepository;
    }

    /**
     * 페이지 조회에서도 cmsContent 를 fetch join 한다.
     *
     * <p>매핑→콘텐츠는 ManyToOne(to-one) 관계라 fetch join 해도 행이 늘지 않는다. 페이징과 함께
     * fetch 해도 안전하므로 허용한다. 허용하지 않으면 목록 쿼리가 콘텐츠를 JOIN 으로만 가져오고
     * 연관 초기화는 행마다 별도 SELECT 로 일어나 N+1 이 된다(페이지 10건 → SQL 12개).</p>
     *
     * @param searchParam 검색 조건
     * @param query 쿼리
     * @return 항상 true
     */
    @Override
    protected boolean allowFetchJoin(SearchParam searchParam, CriteriaQuery<?> query) {
        return true;
    }

    /**
     * onetoone onetomany 연관 메핑 이름 가져옴
     * 연관 메핑이 없으면 root 되돌려줌
     * @param column
     */
    @Override
    protected String getJoinName(String column) {

        // 리비전 소유 필드는 ManyToOne(cmsContentRevision) 조인 경로에서 찾는다.
        // 관리자 화면의 분류별 목록은 "지금 수정하는 리비전" 의 내용을 보여줘야 하므로
        // 제목·요약·본문 등 콘텐츠 저장은 리비전에 있다.
        if ("cntTitle".equals(column)
                || "cntSummary".equals(column)
                || "bodyFormat".equals(column)
                || "cntBody".equals(column)
                || "metaJson".equals(column)
                || "seoTitle".equals(column)
                || "seoDescription".equals(column)
                || "canonicalUrl".equals(column)
                || "robots".equals(column)
                || "ogImageMediaOid".equals(column)
                || "changeNote".equals(column)) {
            return "cmsContentRevision";
        }

        // 콘텐츠 상태·유형·작성자 필드는 ManyToOne(cmsContent) 조인 경로에서 찾는다.
        // 매핑 전용 컬럼(cntOid·revOid·taxonOid·sortOrder·itemStatus·감사필드)은 root 를 유지한다.
        if ("cntType".equals(column)
                || "cntStatus".equals(column)
                || "ownerUserOid".equals(column)
                || "draftRevOid".equals(column)
                || "liveRevOid".equals(column)) {
            return "cmsContent";
        }

        return super.getJoinName(column);
    }

    /**
     * fetch시 join할 테이블 이름
     * String: JoinType
     *
     * <p>검색 컬럼이 연관 경로를 포함하는 경우(예: {@code cmsContentRevision.cntTitle})에는
     * {@link AbstractJPAAdapter#getJoinName(String)} 가 association 경로를 해석하고,
     * {@code JpaCriteriaSupport.extractPredicateJoinPaths} 가 그 경로를 INNER JOIN 으로
     * 등록한다. 따라서 연관을 어느 쪽으로 볼지는 요청의 컬럼명이 결정한다.</p>
     *
     * <p>여기서는 목록 DTO 변환에 항상 필요한 {@code cmsContent} 와
     * {@code cmsContentRevision} 을 fetch 한다. 리비전 연관은 ManyToOne(to-one) 이라
     * fetch join 해도 행이 늘지 않는다. 관리자 목록의 제목·요약·본문은 리비전 값이므로
     * 리비전을 fetch 하지 않으면 행마다 별도 SELECT 가 발생한다(N+1).</p>
     */
    @Override
    protected Map<String, JoinType> getFetchJoin(SearchParam searchParam) {
        Map<String, JoinType> fetchJoinMap = new HashMap<>();

        fetchJoinMap.put("cmsContent", JoinType.INNER);
        fetchJoinMap.put("cmsContentRevision", JoinType.INNER);

        return fetchJoinMap;
    }

    @Override
    protected CmsContentTaxonEntity convertToEntity(CmsContentTaxon.DTO dto) {
        if (dto == null) {
            return null;
        }

        CmsContentTaxonEntity entity = new CmsContentTaxonEntity();
        entity.setOid(dto.getOid());
        entity.setCntOid(dto.getCntOid());
        entity.setRevOid(dto.getRevOid());
        entity.setTaxonOid(dto.getTaxonOid());
        entity.setSortOrder(dto.getSortOrder());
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
    protected CmsContentTaxon.DTO convertToDTO(CmsContentTaxonEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        CmsContent.DTO cmsContent = null;
        CmsContentRevision.DTO cmsContentRevision = null;

        CmsContentEntity cmsContentEntity = entity.getCmsContent();
        CmsContentRevisionEntity cmsContentRevisionEntity = entity.getCmsContentRevision();

        if (cmsContentRevisionEntity != null) {
            cmsContentRevision = CmsContentRevision.DTO
                    .builder()
                    .oid(cmsContentRevisionEntity.getOid())
                    .cntOid(cmsContentRevisionEntity.getCntOid())
                    .versionNo(cmsContentRevisionEntity.getVersionNo())
                    .cntTitle(cmsContentRevisionEntity.getCntTitle())
                    .cntSummary(cmsContentRevisionEntity.getCntSummary())
                    .bodyFormat(cmsContentRevisionEntity.getBodyFormat())
                    .cntBody(cmsContentRevisionEntity.getCntBody())
                    .metaJson(cmsContentRevisionEntity.getMetaJson())
                    .seoTitle(cmsContentRevisionEntity.getSeoTitle())
                    .seoDescription(cmsContentRevisionEntity.getSeoDescription())
                    .canonicalUrl(cmsContentRevisionEntity.getCanonicalUrl())
                    .robots(cmsContentRevisionEntity.getRobots())
                    .ogImageMediaOid(cmsContentRevisionEntity.getOgImageMediaOid())
                    .changeNote(cmsContentRevisionEntity.getChangeNote())
                    .itemStatus(cmsContentRevisionEntity.getItemStatus())
                    .insertUser(cmsContentRevisionEntity.getInsertUser())
                    .updateUser(cmsContentRevisionEntity.getUpdateUser())
                    .insertTime(cmsContentRevisionEntity.getInsertTime())
                    .updateTime(cmsContentRevisionEntity.getUpdateTime())
                    .build();
        }

        if (cmsContentEntity != null) {
            cmsContent = CmsContent.DTO
                    .builder()
                    .oid(cmsContentEntity.getOid())
                    .draftRevOid(cmsContentEntity.getDraftRevOid())
                    .liveRevOid(cmsContentEntity.getLiveRevOid())
                    .cntType(cmsContentEntity.getCntType())
                    .cntStatus(cmsContentEntity.getCntStatus())
                    // 제목·요약은 지금 수정하는 리비전의 값을 우선한다(리비전이 없으면 콘텐츠 값).
                    .cntTitle(
                            cmsContentRevision != null
                                    ? cmsContentRevision.getCntTitle()
                                    : cmsContentEntity.getCntTitle())
                    .cntSummary(
                            cmsContentRevision != null
                                    ? cmsContentRevision.getCntSummary()
                                    : cmsContentEntity.getCntSummary())
                    .ownerUserOid(cmsContentEntity.getOwnerUserOid())
                    .itemStatus(cmsContentEntity.getItemStatus())
                    .deleteUser(cmsContentEntity.getDeleteUser())
                    .deleteTime(cmsContentEntity.getDeleteTime())
                    .insertUser(cmsContentEntity.getInsertUser())
                    .updateUser(cmsContentEntity.getUpdateUser())
                    .insertTime(cmsContentEntity.getInsertTime())
                    .updateTime(cmsContentEntity.getUpdateTime())
                    .build();
        }

        return CmsContentTaxon.DTO
                .builder()
                .oid(entity.getOid())
                .cntOid(entity.getCntOid())
                .revOid(entity.getRevOid())
                .taxonOid(entity.getTaxonOid())
                .sortOrder(entity.getSortOrder())
                .itemStatus(entity.getItemStatus())
                .deleteUser(entity.getDeleteUser())
                .deleteTime(entity.getDeleteTime())
                .insertUser(entity.getInsertUser())
                .updateUser(entity.getUpdateUser())
                .insertTime(entity.getInsertTime())
                .updateTime(entity.getUpdateTime())
                .cmsContent(cmsContent)
                .cmsContentRevision(cmsContentRevision)
                .build();
    }

    /**
     * 특정 콘텐츠의 활성 매핑이 가리키는 리비전을 일괄 갱신한다.
     *
     * <p>콘텐츠가 수정되어 작업중 리비전이 이동하면 매핑의 {@code rev_oid} 도 따라간다.
     * 관리자 화면의 분류별 목록이 "지금 수정하는 리비전" 을 보여줘야 하기 때문이다.</p>
     *
     * @param cntOid 콘텐츠 OID
     * @param revOid 새 작업중 리비전 OID
     * @param updateTime 갱신 시각
     * @return 갱신된 행 수
     */
    @Override
    @Transactional
    public int updateRevOidByCntOid(String cntOid, String revOid, Long updateTime) {

        if (cntOid == null || revOid == null) {
            return 0;
        }

        return jpaRepository.updateRevOidByCntOid(cntOid, revOid, updateTime, CmConst.ItemStatus.ENABLED);
    }

    /**
     * 수정시 입력값 검사하여 변경한다.
     * @param entity
     * @param dto
     * @return
     */
    protected CmsContentTaxonEntity updateToEntity(CmsContentTaxonEntity entity, CmsContentTaxon.DTO dto) {

        if (dto.getCntOid() != null) {
            entity.setCntOid(dto.getCntOid());
        }

        if (dto.getRevOid() != null) {
            entity.setRevOid(dto.getRevOid());
        }

        if (dto.getTaxonOid() != null) {
            entity.setTaxonOid(dto.getTaxonOid());
        }

        if (dto.getSortOrder() != null) {
            entity.setSortOrder(dto.getSortOrder());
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
    public CmsContentTaxon.DTO edit(CmsContentTaxon.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public CmsContentTaxon.DTO remove(CmsContentTaxon.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================
}
