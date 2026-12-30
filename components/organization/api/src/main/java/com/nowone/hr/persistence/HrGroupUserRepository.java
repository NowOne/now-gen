/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 17:45:03
 */

package com.nowone.hr.persistence;

import com.nowone.cm.dto.KeyValueDTO;
import com.nowone.cm.persistence.CmRepository;
import com.nowone.hr.cmm.dto.HrGroupUser;
import java.util.List;

/** 소속 변경을 위한 잠금과 조회 계약이다. 잠금을 유지하려면 후속 저장도 같은 쓰기 트랜잭션에서 실행한다. */
public interface HrGroupUserRepository extends CmRepository<HrGroupUser.DTO, String> {

    /** 유형별 활성 그룹에서 조회 시각에 유효한 소속의 고유 사용자 수를 그룹 OID별로 반환한다. */
    List<KeyValueDTO<Long>> getUserCount(String groupType);

    /** 사용자 OID로 잠그며 사용자가 없으면 userOid 오류를 낸다. 소속이 없는 경우에도 호출자의 트랜잭션 종료까지 잠금을 유지한다. */
    void lockUserForMembershipChange(String userOid);

    /** 현재 소유자와 수정 후 소유자를 잠금 순서대로 확보한 뒤 최신 소속을 반환한다. 소속이 없으면 null, 소유자가 바뀌면 오류다. */
    HrGroupUser.DTO getForMembershipChange(String oid, String requestedUserOid);

    /** 호출자가 동일한 쓰기 트랜잭션에서 사용자를 먼저 잠근 뒤 퇴사 처리할 활성 일반 소속을 조회한다. */
    List<HrGroupUser.DTO> findActiveAdditionalForUpdate(String userOid);

    /** 쓰기 트랜잭션에서 사용자를 먼저 잠그고 호출한다. 활성 대표가 없으면 null, 여러 건이면 orgYn 오류다. */
    HrGroupUser.DTO findRepresentativeForUpdate(String userOid);

    /** 지정한 한 행이 여전히 해당 사용자의 활성 대표일 때만 일반 소속으로 전환한다. 변경 건수가 다르면 거부한다. */
    void invalidateCurrentRepresentativeDept(String userOid, String oid);

    /** 사용자 잠금 후 동일 그룹에서 시작 포함·종료 제외 기간과 겹치는 활성 일반 소속을 잠그고 지정 OID를 제외한 건수를 반환한다. */
    long countOverlappingAdditionalGroup(
            String userOid, String groupOid, Long startTime, Long endTime, String excludeOid);
}
