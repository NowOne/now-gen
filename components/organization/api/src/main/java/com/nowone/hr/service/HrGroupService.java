/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 16:03:40
 */

package com.nowone.hr.service;

import com.nowone.cm.service.CmTreeService;
import com.nowone.hr.cmm.dto.HrGroup;

/**
 * 부서·가상그룹 변경과 이벤트 발행을 한 트랜잭션에서 수행한다. 부모 유형이 다르면 이동을 거부한다.
 * 일반 수정은 부모 생략 시 위치를 유지하며 자기 자신·자손·없는 그룹으로 이동할 수 없다.
 * 경로와 깊이는 서버가 결정한다. 일반 수정의 정렬 입력은 무시하며 순서 변경과 루트 이동은 changeParentOrder로 처리한다.
 * 이동할 부모 아래에 저장 순번을 쓰는 형제가 있으면 일반 수정 전체를 거부한다. 위치 지정은 changeParentOrder로 처리한다.
 * 일반 수정에서 그룹 유형이나 상태를 바꾸면 요청 전체를 거부한다. 사용 여부는 changeUseYn, 삭제는 remove로 처리한다.
 * 부서 비활성화는 하위 경로의 대표 소속도 검사한다. 삭제 시 자식 부서·대표 소속 또는 가상그룹의 활성 소속이 있으면 거부한다.
 */
public interface HrGroupService extends CmTreeService<HrGroup.DTO, String> {

    /** 그룹 ID에 일치하는 첫 그룹을 반환한다. 일치하는 그룹이 없으면 null이다. */
    HrGroup.DTO getByGroupId(String groupId);

    /** 부서 OID와 깊이 차이로 하위 경로를 보정한다. 대상이 없거나 가상그룹이면 변경하지 않으며 이벤트를 발행하지 않는다. */
    void repairDeptFullPath(String groupOid, Integer depthOffset);
}
