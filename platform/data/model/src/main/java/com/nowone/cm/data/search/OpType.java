/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.data.search;

/**
 * entity operation type
 * @author nowone
 *
 */
public enum OpType {
    EQUAL, //
    NOT_EQUAL, //
    LIKE, // like
    LIKE_FIRST, // %like
    LIKE_LAST, // like%
    LIKE_BOTH, // %like%
    LT, //  <
    LE, //  <=
    GT, //  >
    GE, //  >=
    NULL,
    NOT_NULL,
    IN, // in( 1, 2, 3)
    NOT_IN // in( 1, 2, 3)
;
}
