/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-03-18 18:33:33
 */

package com.nowone.cm.graphql.service.abst;

import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.CmService;
import java.util.List;
import java.util.Objects;

public abstract class AbstractGqlService<D, ID> implements GqlService<D, ID> {

    protected final CmService<D, ID> service;

    /**
     * 일반 조회와 변경을 위임할 하위 서비스를 지정한다.
     *
     * @param cmService 조회와 변경을 수행할 하위 서비스
     * @throws NullPointerException 하위 서비스가 null인 경우
     */
    public AbstractGqlService(CmService<D, ID> cmService) {
        this.service = Objects.requireNonNull(cmService, "cmService");
    }

    @Override
    public D get(ID oid) {
        return service.get(oid);
    }

    @Override
    public D add(D dto) {
        return service.add(dto);
    }

    @Override
    public D edit(D dto) {
        return service.edit(dto);
    }

    @Override
    public D remove(D dto) {
        return service.remove(dto);
    }

    @Override
    public List<D> list(SearchParam searchParam) {
        return service.list(searchParam);
    }

    @Override
    public PageResult<D> listWithPage(SearchParam searchParam) {
        return service.listWithPage(searchParam);
    }

    @Override
    public Long count(SearchParam sp) {
        return service.count(sp);
    }

    @Override
    public Long countAll() {
        return service.countAll();
    }
}
