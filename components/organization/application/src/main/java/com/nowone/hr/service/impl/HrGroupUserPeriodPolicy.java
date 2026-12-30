package com.nowone.hr.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.util.DateUtil;
import com.nowone.hr.cmm.dto.HrGroupUser;

/** 검증에 사용할 기간과 부분 수정으로 실제 저장할 기간을 구분한다. */
final class HrGroupUserPeriodPolicy {

    private HrGroupUserPeriodPolicy() {}

    /** 가입 시각은 가입 사실을 기록하는 값이므로 소속의 적용 기간과 독립적으로 정한다. */
    static HrGroupUser.DTO normalizeAddPeriod(HrGroupUser.DTO dto) {
        HrGroupUser.DTO.DTOBuilder<?, ?> builder = dto.toBuilder();

        // 엔티티가 생략된 상태를 활성으로 저장하므로 검사할 때도 같은 기본값을 쓴다.
        if (dto.getItemStatus() == null) {
            builder.itemStatus(CmConst.ItemStatus.ENABLED);
        }
        if (dto.getJoinTime() == null || dto.getJoinTime() == CmConst.Date.START_TIME) {
            builder.joinTime(DateUtil.currentTime());
        }

        // 대표 소속은 입력한 기간과 관계없이 전체 기간에 적용한다.
        if (CmConst.YES.equals(dto.getOrgYn())) {
            return builder.startTime(CmConst.Date.START_TIME)
                    .endTime(CmConst.Date.END_TIME)
                    .build();
        }

        // 일반 소속의 시작은 필수이므로 누락된 값을 가입 시각으로 채우지 않는다.
        if (CmConst.NO.equals(dto.getOrgYn())) {
            builder.endTime(effectiveEndTime(dto));
        }

        return builder.build();
    }

    /** 일반 소속은 종료 시각을 생략하면 기존 값을 유지하고, 0을 지정하면 무기한으로 전환한다. */
    static HrGroupUser.DTO normalizeEditPeriod(HrGroupUser.DTO dto) {
        if (CmConst.YES.equals(dto.getOrgYn())) {
            return dto.toBuilder()
                    .startTime(CmConst.Date.START_TIME)
                    .endTime(CmConst.Date.END_TIME)
                    .build();
        }

        if (CmConst.NO.equals(dto.getOrgYn())
                && dto.getEndTime() != null
                && dto.getEndTime() == CmConst.Date.START_TIME) {
            return dto.toBuilder().endTime(CmConst.Date.END_TIME).build();
        }
        return dto;
    }

    static long effectiveEndTime(HrGroupUser.DTO dto) {
        if (dto.getEndTime() == null || dto.getEndTime().equals(CmConst.Date.START_TIME)) {
            return CmConst.Date.END_TIME;
        }

        return dto.getEndTime();
    }

    static HrGroupUser.DTO editPatch(HrGroupUser.DTO dto, HrGroupUser.DTO target) {
        // 부분 수정에서도 검증한 대표 표시와 전체 적용 기간을 함께 저장한다.
        if (CmConst.YES.equals(target.getOrgYn())) {
            return dto.toBuilder()
                    .orgYn(CmConst.YES)
                    .startTime(target.getStartTime())
                    .endTime(target.getEndTime())
                    .build();
        }
        if (dto.getEndTime() != null) {
            // 종료를 명시한 경우에만 보정값을 전달해야 생략한 종료 시각이 덮어써지지 않는다.
            return dto.toBuilder().endTime(target.getEndTime()).build();
        }
        return dto;
    }
}
