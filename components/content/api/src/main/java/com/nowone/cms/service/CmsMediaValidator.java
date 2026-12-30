/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-09
 */

package com.nowone.cms.service;

/**
 * 외부 미디어 소유권 검증 포트.
 *
 * <p>CMS는 파일 업무의 구현을 직접 참조하지 않는다. 실행 앱에서 외부 미디어를 검사하려면
 * 이 인터페이스의 구현을 등록한다. 다른 회사의 미디어이거나 소유 회사를 확인할 수 없으면
 * {@link #exists(String)}는 {@code false}를 반환해야 한다.</p>
 *
 * <p>구현이 없으면 외부 참조 검사만 생략한다. 회사별 스키마 선택과 격리는 유지한다.</p>
 */
public interface CmsMediaValidator {

    /**
     * 미디어의 존재 여부를 확인한다.
     *
     * @param mediaOid 확인할 미디어 OID
     * @return 존재하고 소유 회사가 일치하면 {@code true}. 그 외에는 {@code false}
     */
    boolean exists(String mediaOid);
}
