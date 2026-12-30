/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 17:45:03
 */

package com.nowone.hr.graphql.service;

import com.nowone.cm.graphql.service.GqlService;
import com.nowone.hr.cmm.dto.HrGroupUser;

/** 소속 조회 결과에 직무명을 보강하며 페이지 번호와 전체 건수를 유지한다. 관리 서버의 기본 구현은 {@code defaultHrGroupUserGqlService}이다. */
public interface HrGroupUserGqlService extends GqlService<HrGroupUser.DTO, String> {}
