/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-12 14:55:09
 */

package com.nowone.hr.service;

import com.nowone.cm.service.CmService;
import com.nowone.hr.cmm.dto.HrUserMeta;
import java.util.List;

/**
 * 업무 사용자의 추가 속성을 조회하고 변경한다. 관리 서버의 기본 구현은 {@code defaultHrUserMetaService}이다.
 *
 * <p>삭제 요청은 원본을 보존하고 DISABLED로 변경한다. 없거나 이미 비활성이면 저장과 이벤트 발행을 생략한다.
 */
public interface HrUserMetaService extends CmService<HrUserMeta.DTO, String> {

    /** 사람과 연결하는 프로필은 여러 개일 수 있으나 권한과 로그인 이력은 각 계정에 귀속한다. */
    record Profile(String userOid, String type) {}

    /** 현재 회사의 활성 사람 연결만 반환하며 다른 프로필의 소속이나 역할은 합치지 않는다. */
    List<Profile> profiles(String personOid);

    /** 사용자 OID와 속성 유형에 해당하는 첫 활성 메타데이터를 반환한다. */
    HrUserMeta.DTO get(String userOid, String metaType);

    /** 사용자 OID를 조건으로 해당 사용자의 메타데이터 목록을 반환한다. */
    List<HrUserMeta.DTO> listUser(String userOid);
}
