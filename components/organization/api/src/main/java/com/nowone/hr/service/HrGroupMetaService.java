/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 16:06:51
 */

package com.nowone.hr.service;

import com.nowone.cm.service.CmService;
import com.nowone.hr.cmm.dto.HrGroupMeta;

/**
 * 그룹의 추가 속성을 조회하고 변경한다. 관리 서버의 기본 구현은 {@code defaultHrGroupMetaService}이다.
 *
 * <p>삭제 요청은 원본을 보존하고 DISABLED로 변경한다. 없거나 이미 비활성이면 저장과 이벤트 발행을 생략한다.
 */
public interface HrGroupMetaService extends CmService<HrGroupMeta.DTO, String> {}
