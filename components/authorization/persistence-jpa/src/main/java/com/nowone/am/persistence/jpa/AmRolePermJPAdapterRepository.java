/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-04 17:09:18
 */

package com.nowone.am.persistence.jpa;

import com.nowone.am.cmm.dto.AmRolePerm;
import com.nowone.am.persistence.AmRolePermRepository;
import com.nowone.am.persistence.jpa.entity.AmRolePermEntity;
import com.nowone.am.persistence.jpa.repository.AmRolePermJPARepository;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.util.DateUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.JoinType;
import java.util.Map;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("amRolePermJPAdapterRepository")
public class AmRolePermJPAdapterRepository extends AbstractJPAAdapter<AmRolePerm.DTO, AmRolePermEntity, String>
        implements AmRolePermRepository {

    // @Autowired
    protected final AmRolePermJPARepository jpaRepository;

    public AmRolePermJPAdapterRepository(
            AmRolePermJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(AmRolePerm.DTO.class, AmRolePermEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<AmRolePermEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected String getJoinName(String column) {
        return AmPermissionJoin.isLabel(column) ? AmPermissionJoin.PATH : super.getJoinName(column);
    }

    @Override
    protected Map<String, JoinType> getFetchJoin(SearchParam searchParam) {
        return AmPermissionJoin.fetchPlan();
    }

    @Override
    protected AmRolePermEntity convertToEntity(AmRolePerm.DTO dto) {
        if (dto == null) {
            return null;
        }

        AmRolePermEntity entity = new AmRolePermEntity();
        entity.setOid(dto.getOid());
        entity.setRoleOid(dto.getRoleOid());
        entity.setPermOid(dto.getPermOid());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected AmRolePerm.DTO convertToDTO(AmRolePermEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        String permName = null;
        String permCode = null;

        if (entity.getAmPerm() != null) {
            permName = entity.getAmPerm().getPermName();
            permCode = entity.getAmPerm().getPermCode();
        }

        return AmRolePerm.DTO
                .builder()
                .oid(entity.getOid())
                .roleOid(entity.getRoleOid())
                .permOid(entity.getPermOid())
                .permName(permName)
                .permCode(permCode)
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
    protected AmRolePermEntity updateToEntity(AmRolePermEntity entity, AmRolePerm.DTO dto) {

        if (dto.getRoleOid() != null) {
            entity.setRoleOid(dto.getRoleOid());
        }

        if (dto.getPermOid() != null) {
            entity.setPermOid(dto.getPermOid());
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
    public AmRolePerm.DTO edit(AmRolePerm.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public AmRolePerm.DTO remove(AmRolePerm.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
