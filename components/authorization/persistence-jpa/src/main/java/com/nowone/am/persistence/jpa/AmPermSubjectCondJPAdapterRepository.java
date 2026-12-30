/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-04 19:09:53
 */

package com.nowone.am.persistence.jpa;

import com.nowone.am.cmm.dto.AmPermSubjectCond;
import com.nowone.am.persistence.AmPermSubjectCondRepository;
import com.nowone.am.persistence.jpa.entity.AmPermSubjectCondEntity;
import com.nowone.am.persistence.jpa.entity.AmPermSubjectEntity;
import com.nowone.am.persistence.jpa.repository.AmPermSubjectCondJPARepository;
import com.nowone.am.persistence.jpa.repository.AmPermSubjectJPARepository;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.data.search.SearchParam;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

// @Slf4j
@Repository("amPermSubjectCondJPAdapterRepository")
public class AmPermSubjectCondJPAdapterRepository
        extends AbstractJPAAdapter<AmPermSubjectCond.DTO, AmPermSubjectCondEntity, String>
        implements AmPermSubjectCondRepository {

    protected final AmPermSubjectCondJPARepository jpaRepository;

    protected final AmPermSubjectJPARepository permSubjectJpaRepository;

    public AmPermSubjectCondJPAdapterRepository(
            AmPermSubjectCondJPARepository jpaRepository,
            AmPermSubjectJPARepository permSubjectJpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(AmPermSubjectCond.DTO.class, AmPermSubjectCondEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
        this.permSubjectJpaRepository = permSubjectJpaRepository;
    }

    @Override
    protected SearchableJpaRepository<AmPermSubjectCondEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected AmPermSubjectCondEntity convertToEntity(AmPermSubjectCond.DTO dto) {
        if (dto == null) {
            return null;
        }

        AmPermSubjectCondEntity entity = new AmPermSubjectCondEntity();
        entity.setOid(dto.getOid());
        entity.setPermSubjectOid(dto.getPermSubjectOid());
        entity.setCondType(dto.getCondType());
        entity.setCondOid(dto.getCondOid());
        entity.setCondName(dto.getCondName());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        return entity;
    }

    @Override
    protected AmPermSubjectCond.DTO convertToDTO(AmPermSubjectCondEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return AmPermSubjectCond.DTO
                .builder()
                .oid(entity.getOid())
                .permSubjectOid(entity.getPermSubjectOid())
                .condType(entity.getCondType())
                .condOid(entity.getCondOid())
                .condName(entity.getCondName())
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
    protected AmPermSubjectCondEntity updateToEntity(AmPermSubjectCondEntity entity, AmPermSubjectCond.DTO dto) {

        if (dto.getPermSubjectOid() != null) {
            entity.setPermSubjectOid(dto.getPermSubjectOid());
        }

        if (dto.getCondType() != null) {
            entity.setCondType(dto.getCondType());
        }

        if (dto.getCondOid() != null) {
            entity.setCondOid(dto.getCondOid());
        }

        if (dto.getCondName() != null) {
            entity.setCondName(dto.getCondName());
        }

        if (dto.getInsertUser() != null) {
            entity.setInsertUser(dto.getInsertUser());
        }

        return entity;
    }

    @Override
    @Transactional
    public AmPermSubjectCond.DTO edit(AmPermSubjectCond.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public AmPermSubjectCond.DTO remove(AmPermSubjectCond.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @Override
    @Transactional
    public AmPermSubjectCond.DTO add(AmPermSubjectCond.DTO dto) {
        AmPermSubjectCond.DTO savedDTO = super.add(dto);

        String permSubjectOid = dto.getPermSubjectOid();

        Optional<AmPermSubjectEntity> otpPermSubject = permSubjectJpaRepository.findById(permSubjectOid);

        if (otpPermSubject.isPresent()) {
            AmPermSubjectEntity permSubjectEntity = otpPermSubject.get();

            if ("ATTR".equals(permSubjectEntity.getSubjectType())
                    && "ATTR".equals(permSubjectEntity.getSubjectName())) {
                // subject_type = ATTR 일 경우 이고 이름이 설정 되어 있지 않으면
                permSubjectEntity.setSubjectName(dto.getCondName());

                permSubjectJpaRepository.save(permSubjectEntity);
            }
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public AmPermSubjectCond.DTO remove(String oid) {
        AmPermSubjectCond.DTO savedDTO = super.remove(oid);

        String permSubjectOid = savedDTO.getPermSubjectOid();

        Optional<AmPermSubjectEntity> otpPermSubject = permSubjectJpaRepository.findById(permSubjectOid);

        if (otpPermSubject.isPresent()) {
            AmPermSubjectEntity permSubjectEntity = otpPermSubject.get();

            if ("ATTR".equals(permSubjectEntity.getSubjectType())) {
                // subject_type = ATTR 일 경우
                String removeName = savedDTO.getCondName();

                if (removeName.equals(permSubjectEntity.getSubjectName())) {
                    // 삭제된 이름이 설정 되어 있으면

                    SearchParam sp = SearchParam.builder()
                            .addColumn("permSubjectOid", permSubjectOid)
                            .build();

                    AmPermSubjectCondEntity condEntity = this.getFirstEntity(sp);

                    if (condEntity != null) {
                        permSubjectEntity.setSubjectName(condEntity.getCondName());
                    }
                }
            }
        }

        return savedDTO;
    }
}
