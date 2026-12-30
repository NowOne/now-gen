/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.crypto.license;

/**
 * 라인센스 소스 사인및 검증 인터페이스
 * @author nowone
 *
 */
public interface LicenseSign {

    /**
     * 메시지를 사인한다.
     * @param source
     * @return
     */
    String sign(String source);

    /**
     * 사인 데이타를  검사한다.
     * 공개키 정보를 포함 시키지 않고 외부에서 제공하도록 변경
     * @param licenseSource
     * @param publicKeyStr
     * @return
     */
    boolean verify(String licenseSource, String publicKeyStr);
}
