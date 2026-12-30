/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-04 19:09:41
 */

package com.nowone.am.persistence.jpa;

import com.nowone.am.cmm.dto.AmPermSubject;
import com.nowone.am.persistence.AmPermSubjectRepository;
import com.nowone.am.persistence.jpa.entity.AmPermSubjectEntity;
import com.nowone.am.persistence.jpa.repository.AmPermSubjectJPARepository;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.util.DateUtil;
import jakarta.persistence.EntityManager;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("amPermSubjectJPAdapterRepository")
public class AmPermSubjectJPAdapterRepository extends AbstractJPAAdapter<AmPermSubject.DTO, AmPermSubjectEntity, String>
        implements AmPermSubjectRepository {

    // @Autowired
    protected final AmPermSubjectJPARepository jpaRepository;

    public AmPermSubjectJPAdapterRepository(
            AmPermSubjectJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(AmPermSubject.DTO.class, AmPermSubjectEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<AmPermSubjectEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected AmPermSubjectEntity convertToEntity(AmPermSubject.DTO dto) {
        if (dto == null) {
            return null;
        }

        AmPermSubjectEntity entity = new AmPermSubjectEntity();
        applyPeriod(entity, dto, true);
        entity.setOid(dto.getOid());
        entity.setPermOid(dto.getPermOid());
        entity.setSubjectType(dto.getSubjectType());
        entity.setEffectType(dto.getEffectType());
        entity.setSubjectOid(dto.getSubjectOid());
        entity.setSubjectName(dto.getSubjectName());
        entity.setCascadeYn(dto.getCascadeYn());
        entity.setCondCount(dto.getCondCount());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected AmPermSubject.DTO convertToDTO(AmPermSubjectEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return AmPermSubject.DTO
                .builder()
                .oid(entity.getOid())
                .permOid(entity.getPermOid())
                .subjectType(entity.getSubjectType())
                .effectType(entity.getEffectType())
                .subjectOid(entity.getSubjectOid())
                .subjectName(entity.getSubjectName())
                .cascadeYn(entity.getCascadeYn())
                .condCount(entity.getCondCount())
                .startTime(entity.getStartTime())
                .endTime(entity.getEndTime())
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
    protected AmPermSubjectEntity updateToEntity(AmPermSubjectEntity entity, AmPermSubject.DTO dto) {

        applyPeriod(entity, dto, false);
        if (dto.getPermOid() != null) {
            entity.setPermOid(dto.getPermOid());
        }

        if (dto.getSubjectType() != null) {
            entity.setSubjectType(dto.getSubjectType());
        }

        if (dto.getEffectType() != null) {
            entity.setEffectType(dto.getEffectType());
        }

        if (dto.getSubjectOid() != null) {
            entity.setSubjectOid(dto.getSubjectOid());
        }

        if (dto.getSubjectName() != null) {
            entity.setSubjectName(dto.getSubjectName());
        }

        if (dto.getCascadeYn() != null) {
            entity.setCascadeYn(dto.getCascadeYn());
        }

        if (dto.getCondCount() != null) {
            entity.setCondCount(dto.getCondCount());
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
    public AmPermSubject.DTO edit(AmPermSubject.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public AmPermSubject.DTO remove(AmPermSubject.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

    // 등록은 역할 부여와 같은 기본 기간을 사용하고 부분 수정은 생략한 경계를 유지한다.
    private void applyPeriod(AmPermSubjectEntity entity, AmPermSubject.DTO dto, boolean creating) {
        Long start = dto.getStartTime();
        Long end = dto.getEndTime();
        if (!creating && start == null && end == null) {
            return;
        }
        if (start == null) {
            start = creating ? Long.valueOf(CmConst.Date.START_TIME) : entity.getStartTime();
        }
        if (end == null) {
            end = creating ? Long.valueOf(CmConst.Date.END_TIME) : entity.getEndTime();
        } else if (end.equals(CmConst.Date.START_TIME)) {
            end = CmConst.Date.END_TIME;
        }
        if (start != null && end != null && start > end) {
            throw new IllegalArgumentException("startTime cannot be greater than endTime");
        }
        entity.setStartTime(start);
        entity.setEndTime(end);
    }
}
