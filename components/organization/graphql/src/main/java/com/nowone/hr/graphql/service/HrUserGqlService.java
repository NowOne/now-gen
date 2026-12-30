/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-12 19:17:10
 */

package com.nowone.hr.graphql.service;

import com.nowone.cm.graphql.service.GqlService;
import com.nowone.hr.cmm.dto.HrUser;

/** 업무 사용자 조회 결과에 직위·직급·직무 표시명을 보강한다. 관리 서버의 기본 구현은 {@code defaultHrUserGqlService}이다. */
public interface HrUserGqlService extends GqlService<HrUser.DTO, String> {

    /** 사용자 OID로 조회한다. isOrigin은 연락처 원문을 요청할 때만 사용한다. */
    HrUser.DTO get(String oid, boolean isOrigin);

    /** 사용자 ID로 표시용 정보를 조회한다. 해당 사용자가 없으면 null을 반환한다. */
    HrUser.DTO getByUserId(String userId);

    /** 사용자 ID와 연락처 원문 요청 여부로 조회한다. 해당 사용자가 없으면 null을 반환한다. */
    HrUser.DTO getByUserId(String userId, boolean isOrigin);
}
