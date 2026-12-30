package com.nowone.web.mvc.spring.exception;

import com.nowone.cm.graphql.exception.AbstractDataFetcherExceptionResolver;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

@Component("graphQlDataFetcherExceptionResolver")
public class GraphQlDataFetcherExceptionResolver extends AbstractDataFetcherExceptionResolver {

    protected GraphQlDataFetcherExceptionResolver(MessageSource messageSource) {
        super(messageSource);
    }
}
