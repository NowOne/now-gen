/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-16 13:09:56
 */

package com.nowone.login.service;

import com.nowone.cm.service.CmService;
import com.nowone.login.cmm.dto.LoginAlk;

/**
 * Interface
 * @Resource(name="${bean.login.alk.service:defaultLoginAlkService}")
 */
public interface LoginAlkService extends CmService<LoginAlk.DTO, String> {

    // 소스 생성후 추가된 메소드  =========================================================

    LoginAlk.DTO getByAlk(String alkType, String alkSite, String alkId);

    /**
     * 외부 연결 키가 없을 때만 새 연결을 등록하며 기존 연결의 소유자를 변경하지 않는다.
     *
     * <p>{@code alkType/alkSite/alkId/userOid}는 모두 공백이 아닌 필수값이다. 같은 키와 같은 소유자는
     * 기존 행을 수정 없이 반환하고 다른 소유자는 오류로 거부한다. 신규 행의 OID는 서비스가 발급하며
     * 호출자가 전달한 OID는 사용하지 않는다. 기존 {@link #add(LoginAlk.DTO)} upsert에 대체 위임하지 않는다.
     * 동시 insert의 unique 경합은 상위 트랜잭션 실패로 전달하며 자동 재시도/동시 요청의 멱등 성공을 보장하지 않는다.
     *
     * @param dto 등록할 연결 키와 내부 소유자
     * @return 새로 등록했거나 동일 소유자가 이미 보유한 연결
     * @throws UnsupportedOperationException 교체 구현체가 안전한 create-only 계약을 지원하지 않는 경우
     */
    default LoginAlk.DTO addIfAbsent(LoginAlk.DTO dto) {
        throw new UnsupportedOperationException("소유자 불변 연결 등록을 지원하지 않습니다.");
    }
}
