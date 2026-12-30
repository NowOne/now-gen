/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-01 13:05:07
 */

package com.nowone.am.persistence.jpa;

import com.nowone.am.cmm.dto.AmRole;
import com.nowone.am.persistence.AmRoleRepository;
import com.nowone.am.persistence.jpa.entity.AmRoleEntity;
import com.nowone.am.persistence.jpa.repository.AmRoleJPARepository;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.DateUtil;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("amRoleJPAdapterRepository")
public class AmRoleJPAdapterRepository extends AbstractJPAAdapter<AmRole.DTO, AmRoleEntity, String>
        implements AmRoleRepository {

    protected final AmRoleJPARepository jpaRepository;

    protected final String roleListQuery;

    /** 모든 사용자 퍼미션 목록 */
    protected final String roleListAllQuery;

    /** 사용자 퍼미션 목록 */
    protected final String roleListUserQuery;

    public AmRoleJPAdapterRepository(
            AmRoleJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator,
            @Value("${query.am.role.with.user.all:}") String roleListQuery) {
        super(AmRole.DTO.class, AmRoleEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
        this.roleListQuery = roleListQuery;

        this.roleListAllQuery = roleListQuery.replaceAll("/\\*\\[.*?\\]\\*/", " ");
        this.roleListUserQuery = roleListQuery.replace("/*[", " ").replace("]*/", " ");
    }

    @Override
    protected SearchableJpaRepository<AmRoleEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected AmRoleEntity convertToEntity(AmRole.DTO dto) {
        if (dto == null) {
            return null;
        }

        AmRoleEntity entity = new AmRoleEntity();
        entity.setOid(dto.getOid());
        entity.setGroupOid(dto.getGroupOid());
        entity.setRoleId(dto.getRoleId());
        entity.setRoleName(dto.getRoleName());
        entity.setRoleCate(dto.getRoleCate());
        entity.setDelegateYn(dto.getDelegateYn());
        entity.setRoleNote(dto.getRoleNote());
        entity.setSecurityLevel(dto.getSecurityLevel());
        entity.setItemStatus(dto.getItemStatus());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected AmRole.DTO convertToDTO(AmRoleEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return AmRole.DTO
                .builder()
                .oid(entity.getOid())
                .groupOid(entity.getGroupOid())
                .roleId(entity.getRoleId())
                .roleName(entity.getRoleName())
                .roleCate(entity.getRoleCate())
                .delegateYn(entity.getDelegateYn())
                .roleNote(entity.getRoleNote())
                .securityLevel(entity.getSecurityLevel())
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
    protected AmRoleEntity updateToEntity(AmRoleEntity entity, AmRole.DTO dto) {

        if (dto.getGroupOid() != null) {
            entity.setGroupOid(dto.getGroupOid());
        }

        if (dto.getRoleId() != null) {
            entity.setRoleId(dto.getRoleId());
        }

        if (dto.getRoleName() != null) {
            entity.setRoleName(dto.getRoleName());
        }

        if (dto.getRoleCate() != null) {
            entity.setRoleCate(dto.getRoleCate());
        }

        if (dto.getDelegateYn() != null) {
            entity.setDelegateYn(dto.getDelegateYn());
        }

        if (dto.getRoleNote() != null) {
            entity.setRoleNote(dto.getRoleNote());
        }

        if (dto.getSecurityLevel() != null) {
            entity.setSecurityLevel(dto.getSecurityLevel());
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
    public AmRole.DTO edit(AmRole.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public AmRole.DTO remove(AmRole.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * 모든 사용자 퍼미션을 가진 리소스 목록
     * @param useYn
     */
    @Override
    @Transactional(readOnly = true)
    public Map<String, List<String>> listRoleAll() {

        @SuppressWarnings("unchecked")
        List<Object[]> rows = entityManager.createNativeQuery(roleListUserQuery).getResultList();

        Map<String, List<String>> resultMap = new HashMap<>();

        for (Object[] row : rows) {
            String userOid = (String) row[0];
            String permOid = (String) row[1];

            resultMap.computeIfAbsent(userOid, _ -> new ArrayList<>()).add(permOid);
        }

        return resultMap;
    }

    /**
     * 사용자별 퍼미션을 가진 리소스 목록
     * @param oid
     * @param useYn
     */
    @Override
    @Transactional(readOnly = true)
    public List<String> listRoleByUser(String userOid) {

        @SuppressWarnings("unchecked")
        List<Object[]> rows = entityManager
                .createNativeQuery(roleListUserQuery)
                .setParameter("userOid", userOid)
                .getResultList();

        List<String> list = new ArrayList<>();

        for (Object[] row : rows) {
            String permOid = (String) row[1];

            list.add(permOid);
        }

        return list;
    }
}
