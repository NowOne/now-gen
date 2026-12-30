package com.nowone.hr.service.impl;

import com.nowone.hr.cmm.dto.HrUser;

/** 프로필 변경 여부와 부분 수정에 포함할 필드를 결정한다. 소속과 상태 전환은 서비스에서 처리한다. */
final class HrUserProfilePatch {

    private HrUserProfilePatch() {}

    static boolean hasContactInput(HrUser.DTO input) {
        return input.getUserEmail() != null
                || input.getPersonalEmail() != null
                || input.getHandPhone() != null
                || input.getHomePhone() != null;
    }

    /** 사용 권한·감사 정보는 프로필로 변경할 수 없다. */
    static HrUser.DTO.DTOBuilder<?, ?> builder(HrUser.DTO input) {
        return input.toBuilder()
                .userStatus(null)
                .itemStatus(null)
                .division(null)
                .deptOid(null)
                .insertUser(null)
                .insertTime(null)
                .updateTime(null)
                .delUserId(null);
    }

    /** GraphQL의 필수 이름·아이디를 다시 보내도 실제 변경 필드가 있을 때만 저장한다. */
    static boolean hasProfileChanges(HrUser.DTO before, HrUser.DTO patch) {
        return changed(before.getUserId(), patch.getUserId())
                || changed(before.getUserName(), patch.getUserName())
                || changed(before.getFamilyName(), patch.getFamilyName())
                || changed(before.getGivenName(), patch.getGivenName())
                || changed(before.getMiddleName(), patch.getMiddleName())
                || changed(before.getUserAlias(), patch.getUserAlias())
                || hasContactInput(patch)
                || changed(before.getEmailVfYn(), patch.getEmailVfYn())
                || changed(before.getPhoneVfYn(), patch.getPhoneVfYn())
                || changed(before.getUserGender(), patch.getUserGender())
                || changed(before.getBirthDay(), patch.getBirthDay())
                || changed(before.getPositionOid(), patch.getPositionOid())
                || changed(before.getGradeOid(), patch.getGradeOid())
                || changed(before.getDutyOid(), patch.getDutyOid())
                || changed(before.getUserPicture(), patch.getUserPicture())
                || changed(before.getUserLocale(), patch.getUserLocale())
                || changed(before.getUserNote(), patch.getUserNote())
                || changed(before.getSyncYn(), patch.getSyncYn())
                || changed(before.getSyncSource(), patch.getSyncSource())
                || changed(before.getFirstStr(), patch.getFirstStr())
                || changed(before.getSecondStr(), patch.getSecondStr())
                || changed(before.getThirdStr(), patch.getThirdStr());
    }

    static boolean changed(Object current, Object requested) {
        return requested != null && !requested.equals(current);
    }
}
