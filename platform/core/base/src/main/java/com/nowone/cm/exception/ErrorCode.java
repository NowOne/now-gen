/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.exception;

public interface ErrorCode {

    /**
     * 에러 코드를 돌려준다.
     * @return
     */
    String getErrorId();

    /**
     * 다국어 메세지 코드를 돌려준다.
     * @return
     */
    String getMsgId();

    boolean isEqual(String code);
}
