/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 16:03:40
 */

package com.nowone.hr.persistence;

import com.nowone.cm.persistence.CmTreeRepository;
import com.nowone.hr.cmm.dto.HrGroup;

/**
 * 조직 계층과 가상그룹을 저장한다. 이동할 때 같은 쓰기 트랜잭션에서 부모 범위를 잠그고 형제 순번과 하위 경로를 갱신한다.
 * OID 잠금 대상이 없으면 DATA_NOT_FOUND 오류를 낸다. 소속 제약 검증과 이벤트 발행은 그룹 서비스가 담당한다.
 */
public interface HrGroupRepository extends CmTreeRepository<HrGroup.DTO, String> {

    /** 목적지 부모를 잠근 뒤 비활성 형제까지 포함해 저장 순번이 이미 사용 중인지 확인한다. */
    boolean isSortOrderOccupied(String parentOid, long sortOrder);
}
