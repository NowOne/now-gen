package com.nowone.hr.persistence.jpa;

import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.persistence.jpa.entity.HrGroupEntity;
import com.nowone.hr.persistence.jpa.entity.HrUserEntity;

/** 직접 조회와 소속 조회에 공통인 단순 속성만 복사한다. 연관을 열거나 조회별 필드를 채우지 않는다. */
final class HrDtoMapper {

    private HrDtoMapper() {}

    /** 연락처 표시값·암호문·원문은 각 어댑터가 조회 목적에 맞게 지정한다. */
    static HrUser.DTO.DTOBuilder<?, ?> userFields(HrUserEntity entity) {
        return HrUser.DTO
                .builder()
                .oid(entity.getOid())
                .userId(entity.getUserId())
                .userStatus(entity.getUserStatus())
                .division(entity.getDivision())
                .deptOid(entity.getDeptOid())
                .userName(entity.getUserName())
                .familyName(entity.getFamilyName())
                .givenName(entity.getGivenName())
                .middleName(entity.getMiddleName())
                .userAlias(entity.getUserAlias())
                .emailVfYn(entity.getEmailVfYn())
                .phoneVfYn(entity.getPhoneVfYn())
                .userGender(entity.getUserGender())
                .birthDay(entity.getBirthDay())
                .positionOid(entity.getPositionOid())
                .gradeOid(entity.getGradeOid())
                .dutyOid(entity.getDutyOid())
                .userPicture(entity.getUserPicture())
                .userLocale(entity.getUserLocale())
                .userNote(entity.getUserNote())
                .syncYn(entity.getSyncYn())
                .syncSource(entity.getSyncSource())
                .delUserId(entity.getDelUserId())
                .firstStr(entity.getFirstStr())
                .secondStr(entity.getSecondStr())
                .thirdStr(entity.getThirdStr())
                .itemStatus(entity.getItemStatus())
                .insertUser(entity.getInsertUser())
                .insertTime(entity.getInsertTime())
                .updateUser(entity.getUpdateUser())
                .updateTime(entity.getUpdateTime());
    }

    /** 소속에 포함되지 않는 소유자와 경로·깊이는 그룹 직접 조회에서만 추가한다. */
    static HrGroup.DTO.DTOBuilder<?, ?> groupFields(HrGroupEntity entity) {
        return HrGroup.DTO
                .builder()
                .oid(entity.getOid())
                .parentOid(entity.getParentOid())
                .groupType(entity.getGroupType())
                .groupId(entity.getGroupId())
                .groupName(entity.getGroupName())
                .groupNote(entity.getGroupNote())
                .sortOrder(entity.getSortOrder())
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
    }
}
