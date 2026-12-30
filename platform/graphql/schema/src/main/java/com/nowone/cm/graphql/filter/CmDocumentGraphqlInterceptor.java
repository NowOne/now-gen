package com.nowone.cm.graphql.filter;

import com.nowone.cm.graphql.constant.GqlConst;
import org.springframework.graphql.server.WebGraphQlInterceptor;
import org.springframework.graphql.server.WebGraphQlRequest;
import org.springframework.graphql.server.WebGraphQlResponse;
import reactor.core.publisher.Mono;
import reactor.util.context.Context;

public class CmDocumentGraphqlInterceptor implements WebGraphQlInterceptor {

    @Override
    public Mono<WebGraphQlResponse> intercept(WebGraphQlRequest request, Chain chain) {
        // TODO Auto-generated method stub

        return chain.next(request)
                .contextWrite(Context.of(GqlConst.CTX_DOCUMENT, request.getDocument()))
                .contextWrite(Context.of(GqlConst.CTX_VARIABLES, request.getVariables()));
    }
}
