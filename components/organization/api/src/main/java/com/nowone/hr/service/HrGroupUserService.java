/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 17:45:03
 */

package com.nowone.hr.service;

import com.nowone.cm.dto.KeyValueDTO;
import com.nowone.cm.service.CmService;
import com.nowone.hr.cmm.dto.HrGroupUser;
import java.util.List;

/**
 * 사용자 소속의 등록·부분 수정·무효화를 담당한다. 쓰기는 사용자 잠금부터 저장과 이벤트 발행까지 한 트랜잭션이다.
 * 대표 자격이나 일반 소속 기간이 유효하지 않으면 업무 오류로 거부한다. 대표 부서가 바뀌면 저장 후 한 번 발행한다.
 */
public interface HrGroupUserService extends CmService<HrGroupUser.DTO, String> {

    /** 복직 처리 중 잠근 사용자의 활성 대표와 부서 자격을 검사한다. 대표가 없거나 부적격이면 변경 없이 거부한다. */
    void validateRepresentativeDept(String userOid);

    /**
     * 일반 소속 OID와 종료 시각, 처리자를 받아 상태를 유지한 채 종료한 소속을 반환한다.
     * 관계 누락·대표 소속·기간 오류나 중복은 같은 트랜잭션에서 거부한다. 별도 해제 이벤트는 없다.
     */
    HrGroupUser.DTO terminateAdditionalGroupRelation(String groupUserOid, Long endTime, String actorUserOid);

    /** 그룹 유형에 해당하는 활성 그룹별 현재 유효한 사용자 수를 중복 없이 조회한다. */
    List<KeyValueDTO<Long>> getUserCount(String groupType);

    /** 그룹 유형과 사용자 OID로 기간과 상태를 제한하지 않고 소속 이력을 조회한다. 직무명은 보강하지 않는다. */
    List<HrGroupUser.DTO> groupList(String groupType, String userOid);

    /**
     * OUT 전환과 같은 트랜잭션에서 사용자 OID를 잠그고 처리자를 기록한다. 대표 해제 후 일반 소속을 정리한다.
     * 퇴사 시각에 시작하는 행은 무효화만 하고 더 늦은 예약은 각각 이벤트도 발행한다.
     * 변경한 일반 소속만 반환하며 대표 중복이나 사용자 부재는 업무 오류로 거부한다.
     */
    List<HrGroupUser.DTO> cleanupForOut(String userOid, Long outTime, String updateUser);
}
