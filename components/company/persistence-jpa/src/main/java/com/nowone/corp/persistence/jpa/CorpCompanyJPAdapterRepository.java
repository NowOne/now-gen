/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-05-22 11:28:09
 */

package com.nowone.corp.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.DateUtil;
import com.nowone.corp.cmm.dto.CorpCompany;
import com.nowone.corp.persistence.CorpCompanyRepository;
import com.nowone.corp.persistence.jpa.entity.CorpCompanyEntity;
import com.nowone.corp.persistence.jpa.repository.CorpCompanyJPARepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("corpCompanyJPAdapterRepository")
public class CorpCompanyJPAdapterRepository extends AbstractJPAAdapter<CorpCompany.DTO, CorpCompanyEntity, String>
        implements CorpCompanyRepository {

    // @Autowired
    protected final CorpCompanyJPARepository jpaRepository;

    public CorpCompanyJPAdapterRepository(
            CorpCompanyJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(CorpCompany.DTO.class, CorpCompanyEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<CorpCompanyEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected CorpCompanyEntity convertToEntity(CorpCompany.DTO dto) {
        if (dto == null) {
            return null;
        }

        CorpCompanyEntity entity = new CorpCompanyEntity();
        entity.setOid(dto.getOid());
        entity.setCompName(dto.getCompName());
        entity.setCompId(dto.getCompId());
        entity.setGroupOid(dto.getGroupOid());
        entity.setUserCount(dto.getUserCount());
        entity.setCompNote(dto.getCompNote());
        entity.setSubscribeTime(dto.getSubscribeTime());
        entity.setUnsubscribeTime(dto.getUnsubscribeTime());
        entity.setSubscribeYn(dto.getSubscribeYn());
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
    protected CorpCompany.DTO convertToDTO(CorpCompanyEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return CorpCompany.DTO
                .builder()
                .oid(entity.getOid())
                .compName(entity.getCompName())
                .compId(entity.getCompId())
                .groupOid(entity.getGroupOid())
                .userCount(entity.getUserCount())
                .compNote(entity.getCompNote())
                .subscribeTime(entity.getSubscribeTime())
                .unsubscribeTime(entity.getUnsubscribeTime())
                .subscribeYn(entity.getSubscribeYn())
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
    protected CorpCompanyEntity updateToEntity(CorpCompanyEntity entity, CorpCompany.DTO dto) {

        if (dto.getCompName() != null) {
            entity.setCompName(dto.getCompName());
        }

        if (dto.getCompId() != null) {
            entity.setCompId(dto.getCompId());
        }

        if (dto.getGroupOid() != null) {
            entity.setGroupOid(dto.getGroupOid());
        }

        if (dto.getUserCount() != null) {
            entity.setUserCount(dto.getUserCount());
        }

        if (dto.getCompNote() != null) {
            entity.setCompNote(dto.getCompNote());
        }

        if (dto.getSubscribeTime() != null) {
            entity.setSubscribeTime(dto.getSubscribeTime());
        }

        if (dto.getUnsubscribeTime() != null) {
            entity.setUnsubscribeTime(dto.getUnsubscribeTime());
        }

        if (dto.getSubscribeYn() != null) {
            entity.setSubscribeYn(dto.getSubscribeYn());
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
    public CorpCompany.DTO edit(CorpCompany.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public CorpCompany.DTO remove(CorpCompany.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

    /**
     * oid의 이름을 Map 으로 돌려준다.
     * @param oids
     * @return
     */
    public Map<String, String> getNames(List<String> oids) {
        return jpaRepository.findOidNames(oids).stream()
                .collect(Collectors.toMap(row -> (String) row[0], row -> (String) row[1]));
    }

    @Override
    public String getOid(String compId) {

        return jpaRepository.findOidByCompId(compId).orElse(null);
    }
}
