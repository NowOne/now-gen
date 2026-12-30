/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 16:03:40
 */

package com.nowone.hr.graphql.service;

import com.nowone.cm.dto.KeyValueDTO;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.hr.cmm.dto.HrGroup;
import java.util.List;

/** 그룹 조회와 계층 변경을 업무 서비스에 위임한다. 관리 서버의 기본 구현은 {@code defaultHrGroupGqlService}이다. */
public interface HrGroupGqlService extends GqlService<HrGroup.DTO, String> {

    /** 그룹 OID와 새 부모·앞 그룹의 OID로 위치를 바꾸고 갱신된 그룹을 반환한다. */
    HrGroup.DTO changeParentOrder(String oid, String parentOid, String preOid);

    /** 그룹 OID와 사용 여부를 받아 계층·소속 제약을 검사하고 변경한 그룹을 반환한다. */
    HrGroup.DTO changeUseYn(String oid, String useYn);

    /** 지정한 유형의 활성 그룹별로 현재 유효한 소속의 사용자 수를 중복 없이 반환한다. */
    List<KeyValueDTO<Long>> groupUserCount(String groupType);
}
