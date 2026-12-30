/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-01 16:18:10
 */

package com.nowone.am.persistence.jpa;

import com.nowone.am.cmm.dto.AmRoleSubject;
import com.nowone.am.persistence.AmRoleSubjectRepository;
import com.nowone.am.persistence.jpa.entity.AmRoleSubjectEntity;
import com.nowone.am.persistence.jpa.repository.AmRoleSubjectJPARepository;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.data.search.SearchColumn;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.util.DateUtil;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.List;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository("amRoleSubjectJPAdapterRepository")
public class AmRoleSubjectJPAdapterRepository extends AbstractJPAAdapter<AmRoleSubject.DTO, AmRoleSubjectEntity, String>
        implements AmRoleSubjectRepository {

    protected final AmRoleSubjectJPARepository jpaRepository;

    public AmRoleSubjectJPAdapterRepository(
            AmRoleSubjectJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(AmRoleSubject.DTO.class, AmRoleSubjectEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<AmRoleSubjectEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected AmRoleSubjectEntity convertToEntity(AmRoleSubject.DTO dto) {
        if (dto == null) {
            return null;
        }

        AmRoleSubjectEntity entity = new AmRoleSubjectEntity();

        entity.setOid(dto.getOid());
        entity.setRoleOid(dto.getRoleOid());
        entity.setSubjectType(dto.getSubjectType());
        entity.setSubjectOid(dto.getSubjectOid());
        entity.setSubjectName(dto.getSubjectName());
        entity.setStartTime(dto.getStartTime());
        entity.setEndTime(dto.getEndTime());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setUpdateTime(dto.getUpdateTime());
        return entity;
    }

    @Override
    protected AmRoleSubject.DTO convertToDTO(AmRoleSubjectEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return AmRoleSubject.DTO
                .builder()
                .oid(entity.getOid())
                .roleOid(entity.getRoleOid())
                .subjectType(entity.getSubjectType())
                .subjectOid(entity.getSubjectOid())
                .subjectName(entity.getSubjectName())
                .startTime(entity.getStartTime())
                .endTime(entity.getEndTime())
                .insertUser(entity.getInsertUser())
                .insertTime(entity.getInsertTime())
                .updateUser(entity.getUpdateUser())
                .updateTime(entity.getUpdateTime())
                .build();
    }

    protected AmRoleSubjectEntity updateToEntity(AmRoleSubjectEntity entity, AmRoleSubject.DTO dto) {
        /*

        if( dto.getRoleOid() != null ) {
                  entity.setRoleOid(dto.getRoleOid());
              }

              if( dto.getSubjectOid() != null ) {
                  entity.setSubjectOid(dto.getSubjectOid());
              }
              */

        if (dto.getSubjectName() != null) {
            entity.setSubjectName(dto.getSubjectName());
        }

        if (dto.getStartTime() != null) {
            entity.setStartTime(dto.getStartTime());
        }

        if (dto.getEndTime() != null) {
            entity.setEndTime(dto.getEndTime());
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
    public AmRoleSubject.DTO edit(AmRoleSubject.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public AmRoleSubject.DTO remove(AmRoleSubject.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @Override
    @Transactional
    public AmRoleSubject.DTO add(AmRoleSubject.DTO dto) {

        return super.add(dto);
        /*
        String subjectType = dto.getSubjectType();
        if(AmConst.SubjectType.USER.equals(subjectType)) {
        	return userAdapterRpository.add(dto);
        } else if(AmConst.SubjectType.GROUP.equals(subjectType)) {
        	return groupAdapterRpository.add(dto);
        } else {
        	throw new IllegalArgumentException("Unsupported subjectType: " + subjectType
        		+ ". Allowed: " + AmConst.SubjectType.USER + ", " + AmConst.SubjectType.GROUP);
        }
        */
    }

    protected String getSubjectType(SearchParam searchParam) {
        List<SearchColumn> list = searchParam.getColumnList();

        for (SearchColumn column : list) {
            String name = column.getColumn();

            if ("subjectType".equals(name)) {
                return String.valueOf(column.getKeyword());
            }
        }

        return null;
    }

    protected SearchParam removeSubjectType(SearchParam searchParam) {
        List<SearchColumn> list = searchParam.getColumnList();

        List<SearchColumn> sList = new ArrayList<>(list.size());
        for (SearchColumn column : list) {
            String name = column.getColumn();

            if (!"subjectType".equals(name)) {
                sList.add(column);
            }
        }

        return searchParam.toBuilder().columnList(sList).build();
    }
}
