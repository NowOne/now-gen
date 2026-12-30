package com.nowone.cm.graphql.controller;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.StringCheck;

/** 회사가 필요한 조회와 변경은 요청에 바인딩된 식별자만 사용한다. */
final class GqlRequestContext {
    private GqlRequestContext() {}

    static String requireCompOid() {
        CmRequestContext context = CmScopedHelper.ctx();
        String compOid = context == null ? null : context.getCompOid();
        if (StringCheck.isEmpty(compOid)) {
            throw new CmException(CmErrorCode.NULL_ERROR, new String[] {"CmRequestContext.compOid"});
        }
        return compOid;
    }
}
