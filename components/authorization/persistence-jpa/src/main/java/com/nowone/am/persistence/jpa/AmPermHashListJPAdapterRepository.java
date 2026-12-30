/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-21 13:50:00
 */

package com.nowone.am.persistence.jpa;

import com.nowone.am.cmm.dto.AmPermHashList;
import com.nowone.am.persistence.AmPermHashListRepository;
import com.nowone.am.persistence.jpa.entity.AmPermHashListEntity;
import com.nowone.am.persistence.jpa.repository.AmPermHashListJPARepository;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.data.search.SearchParam;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.JoinType;
import java.util.Map;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("amPermHashListJPAdapterRepository")
public class AmPermHashListJPAdapterRepository
        extends AbstractJPAAdapter<AmPermHashList.DTO, AmPermHashListEntity, String>
        implements AmPermHashListRepository {

    // @Autowired
    protected final AmPermHashListJPARepository jpaRepository;

    public AmPermHashListJPAdapterRepository(
            AmPermHashListJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(AmPermHashList.DTO.class, AmPermHashListEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<AmPermHashListEntity, String> getJPARepository() {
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
    protected AmPermHashListEntity convertToEntity(AmPermHashList.DTO dto) {
        if (dto == null) {
            return null;
        }

        AmPermHashListEntity entity = new AmPermHashListEntity();
        entity.setOid(dto.getOid());
        entity.setHashOid(dto.getHashOid());
        entity.setPermOid(dto.getPermOid());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        return entity;
    }

    @Override
    protected AmPermHashList.DTO convertToDTO(AmPermHashListEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        String permName = null;
        String permCode = null;

        if (entity.getAmPerm() != null) {
            permName = entity.getAmPerm().getPermName();
            permCode = entity.getAmPerm().getPermCode();
        }

        return AmPermHashList.DTO
                .builder()
                .oid(entity.getOid())
                .hashOid(entity.getHashOid())
                .permOid(entity.getPermOid())
                .permName(permName)
                .permCode(permCode)
                .insertUser(entity.getInsertUser())
                .insertTime(entity.getInsertTime())
                .build();
    }

    /**
     * 수정시 입력값 검사하여 변경한다.
     * @param entity
     * @param dto
     * @return
     */
    protected AmPermHashListEntity updateToEntity(AmPermHashListEntity entity, AmPermHashList.DTO dto) {

        if (dto.getHashOid() != null) {
            entity.setHashOid(dto.getHashOid());
        }

        if (dto.getPermOid() != null) {
            entity.setPermOid(dto.getPermOid());
        }

        if (dto.getInsertUser() != null) {
            entity.setInsertUser(dto.getInsertUser());
        }

        return entity;
    }

    @Override
    @Transactional
    public AmPermHashList.DTO edit(AmPermHashList.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public AmPermHashList.DTO remove(AmPermHashList.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

}
