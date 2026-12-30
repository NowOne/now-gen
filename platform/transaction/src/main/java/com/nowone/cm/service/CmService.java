/*
 * Copyright 2024 ⓒNowOne Co.,Ltd. ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2024-09-04 17:19:08
 */

package com.nowone.cm.service;

import java.util.List;

public interface CmService<D, ID> extends ReadService<D, ID> {

    void addAll(List<D> dtoList);

    D add(D dto);

    D edit(D dto);

    D remove(D dto);
}
