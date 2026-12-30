/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.crypto.key;

public interface StaticKey {

    /**
     * 디폴트 값을 가져온다.
     *
     * @return
     */
    byte[] getValue();

    /**
     * 추가적인 값
     * @return
     */
    byte[] getIValue();

    /**
     * 문자열 알고리즘
     * @return
     */
    String getAlgo();

    /**
     * 모두 지운다.
     */
    void clear();
}
