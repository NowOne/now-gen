/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-05 13:53:51
 */

package com.nowone.am.persistence.jpa;

import com.nowone.am.cmm.dto.AmPerm;
import com.nowone.am.persistence.AmPermRepository;
import com.nowone.am.persistence.jpa.entity.AmPermEntity;
import com.nowone.am.persistence.jpa.repository.AmPermJPARepository;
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
@Repository("amPermJPAdapterRepository")
public class AmPermJPAdapterRepository extends AbstractJPAAdapter<AmPerm.DTO, AmPermEntity, String>
        implements AmPermRepository {

    protected final AmPermJPARepository jpaRepository;

    protected final String permListQuery;

    /** 모든 사용자 퍼미션 목록 */
    protected final String permListAllQuery;

    /** 사용자 퍼미션 목록 */
    protected final String permListUserQuery;

    public AmPermJPAdapterRepository(
            AmPermJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator,
            @Value("${query.am.perm.cond.with.user.all:}") String permListQuery) {
        super(AmPerm.DTO.class, AmPermEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
        this.permListQuery = permListQuery;

        //  /*[ ...  ]*/   문자열을 공백으로 치환
        this.permListAllQuery = permListQuery.replaceAll("/\\*\\[.*?\\]\\*/", " ");
        this.permListUserQuery = permListQuery.replace("/*[", " ").replace("]*/", " ");
    }

    @Override
    protected SearchableJpaRepository<AmPermEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected AmPermEntity convertToEntity(AmPerm.DTO dto) {
        if (dto == null) {
            return null;
        }

        AmPermEntity entity = new AmPermEntity();
        entity.setOid(dto.getOid());
        entity.setGroupOid(dto.getGroupOid());
        entity.setClientOid(dto.getClientOid());
        entity.setResType(dto.getResType());
        entity.setPermAction(dto.getPermAction());
        entity.setPermScope(dto.getPermScope());
        entity.setPermName(dto.getPermName());
        entity.setPermCode(dto.getPermCode());
        entity.setPermNote(dto.getPermNote());
        entity.setExtId(dto.getExtId());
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
    protected AmPerm.DTO convertToDTO(AmPermEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return AmPerm.DTO
                .builder()
                .oid(entity.getOid())
                .groupOid(entity.getGroupOid())
                .clientOid(entity.getClientOid())
                .resType(entity.getResType())
                .permAction(entity.getPermAction())
                .permScope(entity.getPermScope())
                .permName(entity.getPermName())
                .permCode(entity.getPermCode())
                .permNote(entity.getPermNote())
                .extId(entity.getExtId())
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
    protected AmPermEntity updateToEntity(AmPermEntity entity, AmPerm.DTO dto) {

        if (dto.getGroupOid() != null) {
            entity.setGroupOid(dto.getGroupOid());
        }

        if (dto.getClientOid() != null) {
            entity.setClientOid(dto.getClientOid());
        }

        if (dto.getResType() != null) {
            entity.setResType(dto.getResType());
        }

        if (dto.getPermAction() != null) {
            entity.setPermAction(dto.getPermAction());
        }

        if (dto.getPermScope() != null) {
            entity.setPermScope(dto.getPermScope());
        }

        if (dto.getPermName() != null) {
            entity.setPermName(dto.getPermName());
        }

        if (dto.getPermCode() != null) {
            entity.setPermCode(dto.getPermCode());
        }

        if (dto.getPermNote() != null) {
            entity.setPermNote(dto.getPermNote());
        }

        if (dto.getExtId() != null) {
            entity.setExtId(dto.getExtId());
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
    public AmPerm.DTO edit(AmPerm.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public AmPerm.DTO remove(AmPerm.DTO dto) {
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
    public Map<String, List<String>> listPermAll() {

        @SuppressWarnings("unchecked")
        List<Object[]> rows = entityManager.createNativeQuery(permListAllQuery).getResultList();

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
     * @param compOid
     * @param userOid
     */
    @Override
    @Transactional(readOnly = true)
    public List<String> listPermByUser(String userOid) {

        @SuppressWarnings("unchecked")
        List<Object[]> rows = entityManager
                .createNativeQuery(permListUserQuery)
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
