/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-21 13:45:55
 */

package com.nowone.am.persistence.jpa;

import com.nowone.am.cmm.dto.AmResource;
import com.nowone.am.persistence.AmResourceRepository;
import com.nowone.am.persistence.jpa.entity.AmResourceEntity;
import com.nowone.am.persistence.jpa.repository.AmResourceJPARepository;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractTreeJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringCheck;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;
import java.util.List;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("amResourceJPAdapterRepository")
public class AmResourceJPAdapterRepository extends AbstractTreeJPAAdapter<AmResource.DTO, AmResourceEntity, String>
        implements AmResourceRepository {

    protected final AmResourceJPARepository jpaRepository;

    /** 모든 공개 메뉴 */
    protected final String menuListPublicQuery;

    /** Client별 공개 메뉴 목록 */
    protected final String menuListPublicClientQuery;

    /** 모든 메뉴 목록 */
    protected final String menuListByPermsQuery;

    /** Client별 메뉴 목록 */
    protected final String menuListByPermsClientQuery;

    public AmResourceJPAdapterRepository(
            AmResourceJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator,
            @Value("${query.cmm.tree.parent.status.count:}") String parentUseYnCountQuery,
            @Value("${query.cmm.tree.self.children.useyn.count:}") String selfAndChildrenUseYnCountQuery,
            @Value("${query.cmm.tree.change.self.children.status:}") String changeSelfAndChildrenUseYnQuery,
            @Value("${query.cmm.tree.children.path.update:}") String updateChildrenGroupPath,
            @Value("${query.am.menu.public:}") String menuListPublicQueryStr,
            @Value("${query.am.menu.with.perm.list.public:}") String menuListWithPermListPublicQueryStr) {
        super(
                AmResource.DTO.class,
                AmResourceEntity.class,
                entityManager,
                modelMapper,
                idGenerator,
                parentUseYnCountQuery,
                selfAndChildrenUseYnCountQuery,
                changeSelfAndChildrenUseYnQuery,
                updateChildrenGroupPath);

        this.jpaRepository = jpaRepository;

        this.menuListPublicQuery = menuListPublicQueryStr.replaceAll("/\\*\\[.*?\\]\\*/", " ");
        this.menuListPublicClientQuery =
                menuListPublicQueryStr.replace("/*[", " ").replace("]*/", " ");

        this.menuListByPermsQuery = menuListWithPermListPublicQueryStr.replaceAll("/\\*\\[.*?\\]\\*/", " ");
        this.menuListByPermsClientQuery =
                menuListWithPermListPublicQueryStr.replace("/*[", " ").replace("]*/", " ");
    }

    @Override
    protected SearchableJpaRepository<AmResourceEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected AmResourceEntity convertToEntity(AmResource.DTO dto) {
        if (dto == null) {
            return null;
        }

        AmResourceEntity entity = new AmResourceEntity();
        entity.setOid(dto.getOid());
        entity.setParentOid(dto.getParentOid());
        entity.setClientOid(dto.getClientOid());
        entity.setResType(dto.getResType());
        entity.setResId(dto.getResId());
        entity.setOwnerUserOid(dto.getOwnerUserOid());
        entity.setOwnerGroupOid(dto.getOwnerGroupOid());
        entity.setPermHashOid(dto.getPermHashOid());
        entity.setResName(dto.getResName());
        entity.setResUrl(dto.getResUrl());
        entity.setResIcon(dto.getResIcon());
        entity.setResI18n(dto.getResI18n());
        entity.setFullPath(dto.getFullPath());
        entity.setSortOrder(dto.getSortOrder());
        entity.setNodeDepth(dto.getNodeDepth());
        entity.setItemStatus(dto.getItemStatus());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected AmResource.DTO convertToDTO(AmResourceEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return AmResource.DTO
                .builder()
                .oid(entity.getOid())
                .parentOid(entity.getParentOid())
                .clientOid(entity.getClientOid())
                .resType(entity.getResType())
                .resId(entity.getResId())
                .ownerUserOid(entity.getOwnerUserOid())
                .ownerGroupOid(entity.getOwnerGroupOid())
                .permHashOid(entity.getPermHashOid())
                .resName(entity.getResName())
                .resUrl(entity.getResUrl())
                .resIcon(entity.getResIcon())
                .resI18n(entity.getResI18n())
                .fullPath(entity.getFullPath())
                .sortOrder(entity.getSortOrder())
                .nodeDepth(entity.getNodeDepth())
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
    protected AmResourceEntity updateToEntity(AmResourceEntity entity, AmResource.DTO dto) {

        if (dto.getParentOid() != null) {
            entity.setParentOid(dto.getParentOid());
        }

        if (dto.getClientOid() != null) {
            entity.setClientOid(dto.getClientOid());
        }

        if (dto.getResType() != null) {
            entity.setResType(dto.getResType());
        }

        if (dto.getResId() != null) {
            entity.setResId(dto.getResId());
        }

        if (dto.getOwnerUserOid() != null) {
            entity.setOwnerUserOid(dto.getOwnerUserOid());
        }

        if (dto.getOwnerGroupOid() != null) {
            entity.setOwnerGroupOid(dto.getOwnerGroupOid());
        }

        if (dto.getPermHashOid() != null) {
            if (StringCheck.isEmpty(dto.getPermHashOid(), true)) {
                // 빈 문자열이면 null 처리
                entity.setPermHashOid(null);
            } else {
                entity.setPermHashOid(dto.getPermHashOid());
            }
        }

        if (dto.getResName() != null) {
            entity.setResName(dto.getResName());
        }

        if (dto.getResUrl() != null) {
            entity.setResUrl(dto.getResUrl());
        }

        if (dto.getResIcon() != null) {
            entity.setResIcon(dto.getResIcon());
        }

        if (dto.getResI18n() != null) {
            entity.setResI18n(dto.getResI18n());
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

        if (dto.getItemStatus() != null) {
            entity.setItemStatus(dto.getItemStatus());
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
    public AmResource.DTO edit(AmResource.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public AmResource.DTO remove(AmResource.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    @Override
    public AmResource.DTO lockByOid(String oid) {
        AmResourceEntity entity =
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
        return "now_am_resource";
    }

    // 소스 생성후 추가된 메소드  =========================================================

    protected String getQuery(boolean isClient, boolean isEmptyPerms) {
        if (isClient) {
            if (isEmptyPerms) {
                // perms 가 없을 경우
                return menuListPublicClientQuery;
            } else {
                return menuListByPermsClientQuery;
            }

        } else {
            // clientOid 없을 경우
            if (isEmptyPerms) {
                // perms 가 없을 경우
                return menuListPublicQuery;
            } else {
                return menuListByPermsQuery;
            }
        }
    }

    protected AmResource.DTO tupleToDTO(Tuple t) {
        return AmResource.DTO
                .builder()
                .oid(t.get("oid", String.class))
                .parentOid(t.get("parent_oid", String.class))
                .permHashOid(t.get("perm_hash_oid", String.class))
                .resId(t.get("res_id", String.class))
                .resName(t.get("res_name", String.class))
                .resIcon(t.get("res_icon", String.class))
                .resUrl(t.get("res_url", String.class))
                .resI18n(t.get("res_i18n", String.class))
                .build();
    }

    /**
     * client별 퍼미션을 가진 리소스 목록
     * @param compOid
     * @param perms
     */
    @SuppressWarnings("unchecked")
    @Override
    @Transactional(readOnly = true)
    public List<AmResource.DTO> listMenuByPerms(List<String> perms) {

        boolean isEmptyPerms = (perms == null || perms.isEmpty());
        String query = getQuery(false, isEmptyPerms);

        List<Tuple> rows = null;
        if (isEmptyPerms) {
            rows = entityManager.createNativeQuery(query, Tuple.class).getResultList();
        } else {
            rows = entityManager
                    .createNativeQuery(query, Tuple.class)
                    .setParameter("permOidList", perms)
                    .getResultList();
        }

        List<AmResource.DTO> list = rows.stream().map(t -> tupleToDTO(t)).toList();

        return list;
    }

    /**
     * client별 퍼미션을 가진 리소스 목록
     * @param oid
     * @param clientOid
     * @param perms
     */
    @SuppressWarnings("unchecked")
    @Override
    @Transactional(readOnly = true)
    public List<AmResource.DTO> listMenuByPerms(String clientOid, List<String> perms) {

        boolean isEmptyPerms = (perms == null || perms.isEmpty());
        String query = getQuery(true, isEmptyPerms);

        List<Tuple> rows = null;
        if (isEmptyPerms) {
            rows = entityManager
                    .createNativeQuery(query, Tuple.class)
                    .setParameter("clientOid", clientOid)
                    .getResultList();
        } else {
            rows = entityManager
                    .createNativeQuery(query, Tuple.class)
                    .setParameter("clientOid", clientOid)
                    .setParameter("permOidList", perms)
                    .getResultList();
        }

        List<AmResource.DTO> list = rows.stream().map(t -> tupleToDTO(t)).toList();

        return list;
    }
}
