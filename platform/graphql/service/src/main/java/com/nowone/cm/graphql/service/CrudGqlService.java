package com.nowone.cm.graphql.service;

import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import com.nowone.cm.service.CmService;

/** 추가 응답 조합이 없는 GraphQL 조회와 변경을 해당 DTO의 업무 서비스에 위임한다. */
public final class CrudGqlService<D, ID> extends AbstractGqlService<D, ID> {
    public CrudGqlService(CmService<D, ID> cmService) {
        super(cmService);
    }
}
