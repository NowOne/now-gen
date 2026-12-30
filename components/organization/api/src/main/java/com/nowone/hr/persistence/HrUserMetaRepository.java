/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-12 14:55:09
 */

package com.nowone.hr.persistence;

import com.nowone.cm.persistence.CmRepository;
import com.nowone.hr.cmm.dto.HrUserMeta;

/**
 * 업무 사용자 메타데이터의 조회와 저장을 담당한다. 관리 서버의 기본 구현은 {@code hrUserMetaJPAdapterRepository}이다.
 *
 * <p>DTO와 OID로 직접 삭제할 수 없다. 비활성화는 메타 서비스의 삭제 요청으로 처리한다.
 */
public interface HrUserMetaRepository extends CmRepository<HrUserMeta.DTO, String> {}
