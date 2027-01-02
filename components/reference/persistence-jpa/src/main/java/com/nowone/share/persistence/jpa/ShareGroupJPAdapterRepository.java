/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-30 22:54:00
 */

package com.nowone.share.persistence.jpa;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractTreeJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.share.cmm.dto.ShareGroup;
import com.nowone.share.persistence.ShareGroupRepository;
import com.nowone.share.persistence.jpa.entity.ShareGroupEntity;
import com.nowone.share.persistence.jpa.repository.ShareGroupJPARepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.hibernate.Session;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("shareGroupJPAdapterRepository")
public class ShareGroupJPAdapterRepository extends AbstractTreeJPAAdapter<ShareGroup.DTO, ShareGroupEntity, String>
        implements ShareGroupRepository {

    // @Autowired
    protected final ShareGroupJPARepository jpaRepository;

    public ShareGroupJPAdapterRepository(
            ShareGroupJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator,
            @Value("${query.cmm.tree.parent.status.count:}") String parentUseYnCountQuery,
            @Value("${query.cmm.tree.self.children.useyn.count:}") String selfAndChildrenUseYnCountQuery,
            @Value("${query.cmm.tree.change.self.children.status:}") String changeSelfAndChildrenUseYnQuery,
            @Value("${query.cmm.tree.children.path.update:}") String updateChildrenGroupPath) {

        super(
                ShareGroup.DTO.class,
                ShareGroupEntity.class,
                entityManager,
                modelMapper,
                idGenerator,
                parentUseYnCountQuery,
                selfAndChildrenUseYnCountQuery,
                changeSelfAndChildrenUseYnQuery,
                updateChildrenGroupPath);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<ShareGroupEntity, String> getJPARepository() {
        return jpaRepository;
    }

    /** 활성 그룹만 요청한 경우 페이지를 자르기 전에 비활성 조상이 있는 자손을 제외한다. */
    @Override
    protected Specification<ShareGroupEntity> getSpecification(SearchParam search) {
        Specification<ShareGroupEntity> spec = super.getSpecification(search);
        if (search == null
                || (search.isOr() && search.getColumnList().size() > 1)
                || search.getColumnList().stream()
                        .noneMatch(column -> column != null
                                && "itemStatus".equals(column.getColumn())
                                && column.getOpType() == OpType.EQUAL
                                && CmConst.ItemStatus.ENABLED.equals(column.getKeyword()))) {
            return spec;
        }
        return spec.and((root, query, cb) -> {
            Subquery<Integer> blocked = query.subquery(Integer.class);
            Root<ShareGroupEntity> ancestor = blocked.from(ShareGroupEntity.class);
            blocked.select(cb.literal(1))
                    .where(
                            cb.notEqual(ancestor.get("itemStatus"), CmConst.ItemStatus.ENABLED),
                            cb.equal(cb.locate(root.get("fullPath"), cb.concat(ancestor.get("fullPath"), "/")), 1));
            return cb.not(cb.exists(blocked));
        });
    }

    @Override
    protected ShareGroupEntity convertToEntity(ShareGroup.DTO dto) {
        if (dto == null) {
            return null;
        }

        ShareGroupEntity entity = new ShareGroupEntity();
        entity.setOid(dto.getOid());
        entity.setParentOid(dto.getParentOid());
        entity.setGroupType(dto.getGroupType());
        entity.setGroupName(dto.getGroupName());
        entity.setGroupId(dto.getGroupId());
        entity.setGroupNote(dto.getGroupNote());
        entity.setFullPath(dto.getFullPath());
        entity.setSortOrder(dto.getSortOrder());
        entity.setNodeDepth(dto.getNodeDepth());
        entity.setFirstStr(dto.getFirstStr());
        entity.setSecondStr(dto.getSecondStr());
        entity.setThirdStr(dto.getThirdStr());
        entity.setItemStatus(dto.getItemStatus());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected ShareGroup.DTO convertToDTO(ShareGroupEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return ShareGroup.DTO
                .builder()
                .oid(entity.getOid())
                .parentOid(entity.getParentOid())
                .deletionId(entity.getDeletionId())
                .priorStatus(entity.getPriorStatus())
                .groupType(entity.getGroupType())
                .groupName(entity.getGroupName())
                .groupId(entity.getGroupId())
                .groupNote(entity.getGroupNote())
                .fullPath(entity.getFullPath())
                .sortOrder(entity.getSortOrder())
                .nodeDepth(entity.getNodeDepth())
                .firstStr(entity.getFirstStr())
                .secondStr(entity.getSecondStr())
                .thirdStr(entity.getThirdStr())
                .itemStatus(entity.getItemStatus())
                .insertUser(entity.getInsertUser())
                .insertTime(entity.getInsertTime())
                .updateUser(entity.getUpdateUser())
                .updateTime(entity.getUpdateTime())
                .build();
    }

    /**
     * 수정시 입력값 검사하여 변경한다.
     * @param entity
     * @param dto
     * @return
     */
    protected ShareGroupEntity updateToEntity(ShareGroupEntity entity, ShareGroup.DTO dto) {

        if (dto.getParentOid() != null) {
            if (StringCheck.isEmpty(dto.getParentOid())) {
                // ""빈문자열이 들어오면 최상위로 null 처리
                entity.setParentOid(null);
            } else {
                entity.setParentOid(dto.getParentOid());
            }
        }

        if (dto.getGroupType() != null) {
            entity.setGroupType(dto.getGroupType());
        }

        if (dto.getGroupName() != null) {
            entity.setGroupName(dto.getGroupName());
        }

        if (dto.getGroupId() != null) {
            entity.setGroupId(dto.getGroupId());
        }

        if (dto.getGroupNote() != null) {
            entity.setGroupNote(dto.getGroupNote());
        }

        if (dto.getFullPath() != null) {
            entity.setFullPath(dto.getFullPath());
        }

        if (dto.getSortOrder() != null) {
            entity.setSortOrder(dto.getSortOrder());
        }

        if (dto.getNodeDepth() != null) {
            entity.setNodeDepth(dto.getNodeDepth());
        }

        if (dto.getFirstStr() != null) {
            entity.setFirstStr(dto.getFirstStr());
        }

        if (dto.getSecondStr() != null) {
            entity.setSecondStr(dto.getSecondStr());
        }

        if (dto.getThirdStr() != null) {
            entity.setThirdStr(dto.getThirdStr());
        }

        if (dto.getItemStatus() != null) {
            entity.setDeletionId(dto.getDeletionId());
            entity.setPriorStatus(dto.getPriorStatus());
            entity.setItemStatus(dto.getItemStatus());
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
    public ShareGroup.DTO edit(ShareGroup.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public ShareGroup.DTO remove(ShareGroup.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    @Override
    public void lockRootOrder() {
        ShareTransactionLock.acquireGroupRootOrder((Session) entityManager.getDelegate());
    }

    @Override
    public ShareGroup.DTO lockByOid(String oid) {
        ShareGroupEntity entity =
                jpaRepository.findByOidForUpdate(oid).orElseThrow(() -> new CmException(CmErrorCode.DATA_NOT_FOUND));

        return this.convertToDTO(entity);
    }

    @Override
    @Transactional
    public int plusSiblingSortOrder(String parentOid, long sortOrder, int value) {

        if (StringCheck.isEmpty(parentOid)) {
            // root 변경
            return jpaRepository.incrementRootSortOrder(sortOrder, value);
        } else {
            return jpaRepository.incrementSiblingSortOrder(parentOid, sortOrder, value);
        }
    }

    @Override
    protected String getTableName() {
        return "now_share_group";
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
