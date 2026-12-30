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

import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import java.util.List;

public interface ReadService<D, ID> {

    D get(ID oid);

    D getFirst(SearchParam sp);

    List<D> list(SearchParam sp);

    PageResult<D> listWithPage(SearchParam sp);

    long count(SearchParam sp);

    long countAll();
}
