/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-12 22:36:09
 */

package com.nowone.ct.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.DateUtil;
import com.nowone.ct.cmm.dto.CtClient;
import com.nowone.ct.persistence.CtClientRepository;
import com.nowone.ct.persistence.jpa.entity.CtClientEntity;
import com.nowone.ct.persistence.jpa.repository.CtClientJPARepository;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("ctClientJPAdapterRepository")
public class CtClientJPAdapterRepository extends AbstractJPAAdapter<CtClient.DTO, CtClientEntity, String>
        implements CtClientRepository {

    protected final CtClientJPARepository jpaRepository;

    public CtClientJPAdapterRepository(
            CtClientJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(CtClient.DTO.class, CtClientEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<CtClientEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected CtClientEntity convertToEntity(CtClient.DTO dto) {
        if (dto == null) {
            return null;
        }

        CtClientEntity entity = new CtClientEntity();
        entity.setOid(dto.getOid());
        entity.setCompOid(dto.getCompOid());
        entity.setGroupOid(dto.getGroupOid());
        entity.setClientId(dto.getClientId());
        entity.setClientSecret(dto.getClientSecret());
        entity.setClientName(dto.getClientName());
        entity.setClientApp(dto.getClientApp());
        entity.setClientType(dto.getClientType());
        entity.setGrantTypes(dto.getGrantTypes());
        entity.setCheckUriYn(dto.getCheckUriYn());
        entity.setCheckIpYn(dto.getCheckIpYn());
        entity.setCheckUserYn(dto.getCheckUserYn());
        entity.setTwoFactorYn(dto.getTwoFactorYn());
        entity.setClientValidTime(dto.getClientValidTime());
        entity.setMaxLoginCount(dto.getMaxLoginCount());
        entity.setNextAge(dto.getNextAge());
        entity.setMaxAge(dto.getMaxAge());
        entity.setStartTime(dto.getStartTime());
        entity.setEndTime(dto.getEndTime());
        entity.setSortOrder(dto.getSortOrder());
        entity.setEamYn(dto.getEamYn());
        entity.setHttpLink(dto.getHttpLink());
        entity.setCustomType(dto.getCustomType());
        entity.setFirstStr(dto.getFirstStr());
        entity.setSecondStr(dto.getSecondStr());
        entity.setThirdStr(dto.getThirdStr());
        entity.setFourthStr(dto.getFourthStr());
        entity.setFifthStr(dto.getFifthStr());
        entity.setSixthStr(dto.getSixthStr());
        entity.setItemStatus(dto.getItemStatus());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected CtClient.DTO convertToDTO(CtClientEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return CtClient.DTO
                .builder()
                .oid(entity.getOid())
                .compOid(entity.getCompOid())
                .groupOid(entity.getGroupOid())
                .clientId(entity.getClientId())
                .clientSecret(entity.getClientSecret())
                .clientName(entity.getClientName())
                .clientApp(entity.getClientApp())
                .clientType(entity.getClientType())
                .grantTypes(entity.getGrantTypes())
                .checkUriYn(entity.getCheckUriYn())
                .checkIpYn(entity.getCheckIpYn())
                .checkUserYn(entity.getCheckUserYn())
                .twoFactorYn(entity.getTwoFactorYn())
                .clientValidTime(entity.getClientValidTime())
                .maxLoginCount(entity.getMaxLoginCount())
                .nextAge(entity.getNextAge())
                .maxAge(entity.getMaxAge())
                .startTime(entity.getStartTime())
                .endTime(entity.getEndTime())
                .sortOrder(entity.getSortOrder())
                .eamYn(entity.getEamYn())
                .httpLink(entity.getHttpLink())
                .customType(entity.getCustomType())
                .firstStr(entity.getFirstStr())
                .secondStr(entity.getSecondStr())
                .thirdStr(entity.getThirdStr())
                .fourthStr(entity.getFourthStr())
                .fifthStr(entity.getFifthStr())
                .sixthStr(entity.getSixthStr())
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
    protected CtClientEntity updateToEntity(CtClientEntity entity, CtClient.DTO dto) {

        if (dto.getCompOid() != null) {
            entity.setCompOid(dto.getCompOid());
        }

        if (dto.getGroupOid() != null) {
            entity.setGroupOid(dto.getGroupOid());
        }

        if (dto.getClientId() != null) {
            entity.setClientId(dto.getClientId());
        }

        if (dto.getClientSecret() != null) {
            entity.setClientSecret(dto.getClientSecret());
        }

        if (dto.getClientName() != null) {
            entity.setClientName(dto.getClientName());
        }

        if (dto.getClientApp() != null) {
            entity.setClientApp(dto.getClientApp());
        }

        if (dto.getClientType() != null) {
            entity.setClientType(dto.getClientType());
        }

        if (dto.getGrantTypes() != null) {
            entity.setGrantTypes(dto.getGrantTypes());
        }

        if (dto.getCheckUriYn() != null) {
            entity.setCheckUriYn(dto.getCheckUriYn());
        }

        if (dto.getCheckIpYn() != null) {
            entity.setCheckIpYn(dto.getCheckIpYn());
        }

        if (dto.getCheckUserYn() != null) {
            entity.setCheckUserYn(dto.getCheckUserYn());
        }

        if (dto.getTwoFactorYn() != null) {
            entity.setTwoFactorYn(dto.getTwoFactorYn());
        }

        if (dto.getClientValidTime() != null) {
            entity.setClientValidTime(dto.getClientValidTime());
        }

        if (dto.getMaxLoginCount() != null) {
            entity.setMaxLoginCount(dto.getMaxLoginCount());
        }

        if (dto.getNextAge() != null) {
            entity.setNextAge(dto.getNextAge());
        }

        if (dto.getMaxAge() != null) {
            entity.setMaxAge(dto.getMaxAge());
        }

        if (dto.getStartTime() != null) {
            entity.setStartTime(dto.getStartTime());
        }

        if (dto.getEndTime() != null) {
            entity.setEndTime(dto.getEndTime());
        }

        if (dto.getSortOrder() != null) {
            entity.setSortOrder(dto.getSortOrder());
        }

        if (dto.getEamYn() != null) {
            entity.setEamYn(dto.getEamYn());
        }

        if (dto.getHttpLink() != null) {
            entity.setHttpLink(dto.getHttpLink());
        }

        if (dto.getCustomType() != null) {
            entity.setCustomType(dto.getCustomType());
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

        if (dto.getFourthStr() != null) {
            entity.setFourthStr(dto.getFourthStr());
        }

        if (dto.getFifthStr() != null) {
            entity.setFifthStr(dto.getFifthStr());
        }

        if (dto.getSixthStr() != null) {
            entity.setSixthStr(dto.getSixthStr());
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
    public CtClient.DTO edit(CtClient.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public CtClient.DTO remove(CtClient.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @Override
    public String getOid(String clientId) {
        return jpaRepository.findOidByClientId(clientId).orElse(null);
    }
}
