/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 17:45:03
 */

package com.nowone.hr.persistence.jpa;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.dto.KeyValueDTO;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.DateUtil;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.persistence.HrGroupUserRepository;
import com.nowone.hr.persistence.jpa.entity.HrGroupEntity;
import com.nowone.hr.persistence.jpa.entity.HrGroupUserEntity;
import com.nowone.hr.persistence.jpa.entity.HrUserEntity;
import com.nowone.hr.persistence.jpa.repository.HrGroupUserJPARepository;
import com.nowone.hr.persistence.jpa.repository.HrUserJPARepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.criteria.JoinType;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository("hrGroupUserJPAdapterRepository")
public class HrGroupUserJPAdapterRepository extends AbstractJPAAdapter<HrGroupUser.DTO, HrGroupUserEntity, String>
        implements HrGroupUserRepository {

    protected final HrGroupUserJPARepository hrGroupUserJPARepository;
    private final HrUserJPARepository hrUserJPARepository;

    public HrGroupUserJPAdapterRepository(
            HrGroupUserJPARepository hrGroupUserJPARepository,
            HrUserJPARepository hrUserJPARepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(HrGroupUser.DTO.class, HrGroupUserEntity.class, entityManager, modelMapper, idGenerator);

        this.hrGroupUserJPARepository = hrGroupUserJPARepository;
        this.hrUserJPARepository = hrUserJPARepository;
    }

    @Override
    protected SearchableJpaRepository<HrGroupUserEntity, String> getJPARepository() {
        return hrGroupUserJPARepository;
    }

    /** 소속 검색과 정렬에서 사용자명은 사용자, 그룹 유형과 이름은 그룹 연관으로 해석한다. */
    @Override
    protected String getJoinName(String column) {
        if ("userName".equals(column)) {
            return "hrUser";
        }

        if ("groupType".equals(column) || "groupName".equals(column)) {
            return "hrGroup";
        }

        return super.getJoinName(column);
    }

    /** 목록은 사용자명을 함께 읽고 그룹은 요청한 변환에서만 접근한다. */
    @Override
    protected Map<String, JoinType> getFetchJoin(SearchParam searchParam) {
        Map<String, JoinType> fetchJoinMap = new HashMap<>();
        fetchJoinMap.put("hrUser", JoinType.INNER);
        return fetchJoinMap;
    }

    @Override
    protected HrGroupUserEntity convertToEntity(HrGroupUser.DTO dto) {
        if (dto == null) {
            return null;
        }

        HrGroupUserEntity entity = new HrGroupUserEntity();
        entity.setOid(dto.getOid());
        entity.setGroupOid(dto.getGroupOid());
        entity.setUserOid(dto.getUserOid());
        entity.setJobOid(dto.getJobOid());
        entity.setOrgYn(dto.getOrgYn());
        entity.setSortOrder(dto.getSortOrder());
        entity.setOtherNote(dto.getOtherNote());
        entity.setJoinTime(dto.getJoinTime());
        entity.setStartTime(dto.getStartTime());
        entity.setEndTime(dto.getEndTime());
        entity.setSyncYn(dto.getSyncYn());
        entity.setSyncSource(dto.getSyncSource());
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
    protected HrGroupUser.DTO convertToDTO(HrGroupUserEntity entity, boolean isOrigin) {
        return convertToDTO(entity, true, false);
    }

    protected HrGroupUser.DTO convertToDTO(HrGroupUserEntity entity, boolean isUser, boolean isDept) {
        if (entity == null) {
            return null;
        }

        HrGroupUser.DTO.DTOBuilder<?, ?> builder = HrGroupUser.DTO
                .builder()
                .oid(entity.getOid())
                .groupOid(entity.getGroupOid())
                .userOid(entity.getUserOid())
                .jobOid(entity.getJobOid())
                .orgYn(entity.getOrgYn())
                .sortOrder(entity.getSortOrder())
                .otherNote(entity.getOtherNote())
                .joinTime(entity.getJoinTime())
                .startTime(entity.getStartTime())
                .endTime(entity.getEndTime())
                .syncYn(entity.getSyncYn())
                .syncSource(entity.getSyncSource())
                .firstStr(entity.getFirstStr())
                .secondStr(entity.getSecondStr())
                .thirdStr(entity.getThirdStr())
                .itemStatus(entity.getItemStatus())
                .insertUser(entity.getInsertUser())
                .insertTime(entity.getInsertTime())
                .updateUser(entity.getUpdateUser())
                .updateTime(entity.getUpdateTime());

        HrUserEntity user = entity.getHrUser();
        if (user != null) {
            builder.userName(user.getUserName());
            if (isUser) {
                // 소속에서는 원문 조회 여부와 무관하게 표시값만 제공한다.
                builder.user(HrDtoMapper.userFields(user)
                        .userEmail(user.getUserEmail())
                        .handPhone(user.getHandPhone())
                        .personalEmail(user.getPersonalEmail())
                        .homePhone(user.getHomePhone())
                        .build());
            }
        }
        if (isUser && isDept) {
            HrGroupEntity group = entity.getHrGroup();
            if (group != null) {
                builder.group(HrDtoMapper.groupFields(group).build());
            }
        }
        return builder.build();
    }

    protected HrGroupUserEntity updateToEntity(HrGroupUserEntity entity, HrGroupUser.DTO dto) {

        if (dto.getGroupOid() != null) {
            entity.setGroupOid(dto.getGroupOid());
        }

        if (dto.getUserOid() != null) {
            entity.setUserOid(dto.getUserOid());
        }

        if (dto.getJobOid() != null) {
            entity.setJobOid(dto.getJobOid());
        }

        if (dto.getOrgYn() != null) {
            entity.setOrgYn(dto.getOrgYn());
        }

        if (dto.getSortOrder() != null) {
            entity.setSortOrder(dto.getSortOrder());
        }

        if (dto.getOtherNote() != null) {
            entity.setOtherNote(dto.getOtherNote());
        }

        if (dto.getJoinTime() != null) {
            entity.setJoinTime(dto.getJoinTime());
        }

        if (dto.getStartTime() != null) {
            entity.setStartTime(dto.getStartTime());
        }

        if (dto.getEndTime() != null) {
            entity.setEndTime(dto.getEndTime());
        }

        if (dto.getSyncYn() != null) {
            entity.setSyncYn(dto.getSyncYn());
        }

        if (dto.getSyncSource() != null) {
            entity.setSyncSource(dto.getSyncSource());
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

        if (dto.getUpdateUser() != null) {
            entity.setUpdateUser(dto.getUpdateUser());
        }

        long curTime = DateUtil.currentTime();
        entity.setUpdateTime(curTime);

        return entity;
    }

    @Override
    @Transactional
    public HrGroupUser.DTO edit(HrGroupUser.DTO dto) {
        return editExisting(dto.getOid(), dto, this::updateToEntity);
    }

    @Override
    @Transactional
    public HrGroupUser.DTO remove(HrGroupUser.DTO dto) {
        String oid = dto.getOid();

        return remove(oid);
    }

    @Override
    public List<KeyValueDTO<Long>> getUserCount(String groupType) {

        // 모든 그룹의 시작·종료 경계에 같은 기준 시각을 적용한다.
        return hrGroupUserJPARepository.findUserCount(groupType, DateUtil.currentTime(), CmConst.Date.END_TIME);
    }

    @Override
    @Transactional
    public void lockUserForMembershipChange(String userOid) {
        // 소속이 아직 없는 첫 가입에도 항상 같은 업무 사용자 행을 잠근다.
        HrUserEntity user = userOid == null
                ? null
                : hrUserJPARepository.findByOidForUpdate(userOid).orElse(null);
        if (user == null) {
            throw new CmException("userOid", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {userOid});
        }
        // 잠금 전에 이미 읽은 사용자가 퇴사했을 수도 있다. 최종 소유자 검증에 최신 행을 제공한다.
        entityManager.refresh(user, LockModeType.PESSIMISTIC_WRITE);
    }

    @Override
    @Transactional
    public HrGroupUser.DTO getForMembershipChange(String oid, String requestedUserOid) {
        // 잠금 전에는 소유자 식별자만 읽어 수정 전 객체가 영속성 컨텍스트에 남지 않게 한다.
        String owner = hrGroupUserJPARepository.findUserOidByOid(oid).orElse(null);
        if (owner == null) {
            return null;
        }
        TreeSet<String> users = new TreeSet<>();
        users.add(owner);
        if (requestedUserOid != null) {
            users.add(requestedUserOid);
        }
        users.forEach(this::lockUserForMembershipChange);
        HrGroupUserEntity current = entityManager.find(HrGroupUserEntity.class, oid, LockModeType.PESSIMISTIC_WRITE);
        if (current == null) {
            return null;
        }
        // 바깥 트랜잭션에서 이미 읽은 행도 선행 커밋의 값으로 검증해야 한다.
        entityManager.refresh(current, LockModeType.PESSIMISTIC_WRITE);
        if (!owner.equals(current.getUserOid())) {
            throw new CmException("userOid", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {owner});
        }
        return convertToDTO(current);
    }

    @Override
    @Transactional
    public List<HrGroupUser.DTO> findActiveAdditionalForUpdate(String userOid) {
        List<HrGroupUserEntity> rows = hrGroupUserJPARepository.findActiveAdditionalForUpdate(userOid);
        return rows.stream()
                .map(row -> {
                    // 이전에 읽어 둔 기간으로 후속 변경을 덮어쓰지 않는다.
                    entityManager.refresh(row, LockModeType.PESSIMISTIC_WRITE);
                    return convertToDTO(row);
                })
                .toList();
    }

    @Override
    @Transactional
    public HrGroupUser.DTO findRepresentativeForUpdate(String userOid) {
        // 두 건만 읽어도 대표 중복 여부를 판별할 수 있다.
        List<HrGroupUserEntity> rows =
                hrGroupUserJPARepository.findRepresentativesForUpdate(userOid, PageRequest.of(0, 2));
        if (rows.size() > 1) {
            throw new CmException("orgYn", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {userOid});
        }
        if (rows.isEmpty()) {
            return null;
        }
        HrGroupUserEntity previous = rows.getFirst();
        entityManager.refresh(previous, LockModeType.PESSIMISTIC_WRITE);
        return convertToDTO(previous);
    }

    @Override
    @Transactional
    public void invalidateCurrentRepresentativeDept(String userOid, String oid) {
        if (hrGroupUserJPARepository.invalidateCurrentRepresentativeDeptByUserOid(userOid, oid) != 1) {
            throw new CmException("orgYn", CmErrorCode.DATA_VALIDATE_ERROR, new String[] {userOid});
        }
    }

    @Override
    public long countOverlappingAdditionalGroup(
            String userOid, String groupOid, Long startTime, Long endTime, String excludeOid) {

        return hrGroupUserJPARepository
                .findOverlappingAdditionalGroup(
                        userOid, groupOid, startTime, endTime, excludeOid, CmConst.Date.END_TIME)
                .size();
    }
}
