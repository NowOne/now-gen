/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.data.id.impl;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.util.UuidUtil;

/**
 * UUID V7 이용
 * https://github.com/f4b6a3/uuid-creator
 */
public class DefaultIdGenerator implements IdGenerator {

    @Override
    public String id() {
        return "NOW" + UuidUtil.v7ToCBase32();
    }
}

/* spring reactive에서 사용시 blocking 방지
Mono.fromCallable(() -> UUID.randomUUID().toString())
.subscribeOn(Schedulers.boundedElastic());
*/
