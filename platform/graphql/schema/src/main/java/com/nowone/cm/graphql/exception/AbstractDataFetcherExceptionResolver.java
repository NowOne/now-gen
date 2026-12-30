/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.graphql.exception;

import com.nowone.cm.exception.CmException;
import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.owasp.encoder.Encode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter;

/**
 * 도메인 GraphQL 예외를 다국어 메시지와 errorId로 변환해 응답하는 추상 Resolver.
 *
 * <p>CmException의 기존 다국어 처리는 유지하고, 일반 예외의 내부 메시지는
 * 공통 다국어 안내 메시지로 대체한다. msgArgs와 dataMap은 응답에 포함하지 않는다.
 */
public abstract class AbstractDataFetcherExceptionResolver extends DataFetcherExceptionResolverAdapter {

    private static final String COMMON_ERROR_KEY = "error.common";

    private final Logger logger = LoggerFactory.getLogger(getClass());

    protected final MessageSource messageSource;

    protected AbstractDataFetcherExceptionResolver(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    /**
     * 예외 로그 메시지를 생성한다.
     *
     * @param e 기록할 예외
     * @param msg 별도로 지정할 로그 메시지
     * @return 서버 로그에 기록할 메시지
     */
    protected String getLogMsg(Throwable e, String msg) {
        String nowErrMsg = "";

        if (e instanceof CmException) {
            nowErrMsg += " errorCode:" + ((CmException) e).getErrorId();
        } else {
            nowErrMsg += " Exception:" + e.getClass().getSimpleName();
        }

        if (msg != null) {
            nowErrMsg += ": errorMessage:" + msg;
        } else if (e.getMessage() != null) {
            nowErrMsg += ": errorMessage:" + e.getMessage();
        }

        return nowErrMsg;
    }

    /**
     * 원본 예외를 서버 로그에 기록한다.
     *
     * @param e 기록할 예외
     */
    protected void log(Throwable e) {
        log(e, null);
    }

    /**
     * 원본 예외와 지정 메시지를 서버 로그에 기록한다.
     *
     * @param e 기록할 예외
     * @param msg 별도로 지정할 로그 메시지
     */
    protected void log(Throwable e, String msg) {
        logger.error(this.getLogMsg(e, msg), e);
    }

    /**
     * 메시지에 다국어 처리와 HTML 인코딩을 1회 적용한다.
     *
     * <p>CmException은 공개 가능한 도메인 메시지라는 전제로 기존 처리를 유지한다.
     * 일반 예외는 내부 메시지 대신 공통 다국어 안내 메시지를 반환한다.
     *
     * @param gqe 원본 예외를 포함한 GraphQL 예외
     * @param locale 요청 로케일
     * @return 다국어 처리와 HTML 인코딩이 적용된 공개 메시지
     */
    protected String getMessage(CmGraphQLException gqe, Locale locale) {
        String rawMessage = null;
        if (gqe.getCause() instanceof CmException cmException) {
            String msgId = cmException.getMsgId();
            if (msgId != null && !msgId.isBlank()) {
                rawMessage = messageSource.getMessage(msgId, cmException.getMsgArgs(), null, locale);
                String msgNameId = cmException.getMsgNameId();
                if (rawMessage != null && msgNameId != null) {
                    String nameMsg = messageSource.getMessage(msgNameId, null, msgNameId, locale);
                    rawMessage = rawMessage.replace(msgNameId, nameMsg);
                }
            }
        }

        // 일반 예외와 번역이 없는 도메인 예외 모두 원문 대신 공통 안내를 사용한다.
        if (rawMessage == null) {
            rawMessage = messageSource.getMessage(COMMON_ERROR_KEY, null, COMMON_ERROR_KEY, locale);
        }

        // 출력 직전 HTML 인코딩을 1회만 적용한다.
        return Encode.forHtml(rawMessage);
    }

    /**
     * 공개 필드만 포함하는 GraphQL 오류를 생성한다.
     *
     * <p>기존 extensions를 전달하지 않고 message, correlationId 및 도메인 errorId만 구성한다.
     * msgArgs는 다국어 처리에만 사용하며, msgArgs와 dataMap 자체는 공개하지 않는다.
     *
     * @param gqe 변환할 GraphQL 예외
     * @param env GraphQL 실행 환경
     * @return 공개 응답용 GraphQL 오류
     */
    protected GraphQLError getGraphQLError(CmGraphQLException gqe, DataFetchingEnvironment env) {
        Locale locale = env.getLocale();
        String message = getMessage(gqe, locale);
        String correlationId = UUID.randomUUID().toString();
        Throwable cause = gqe.getCause();
        log(cause != null ? cause : gqe, "correlationId=" + correlationId);

        Map<String, Object> extMap = new LinkedHashMap<>();
        extMap.put("message", message);
        extMap.put("correlationId", correlationId);

        if (cause instanceof CmException cmException) {
            extMap.put("errorId", cmException.getErrorId());
        }

        return GraphqlErrorBuilder.newError(env)
                .message(message)
                .extensions(extMap)
                .build();
    }

    /**
     * 모든 데이터 조회 예외에 공개 응답 정책을 적용한다.
     *
     * <p>GraphQLError 구현 예외도 그대로 반환하지 않고 동일한 메시지 정책을 적용한다.
     * 원본 예외는 서버 로그에 기록한다.
     *
     * @param ex 발생한 원본 예외
     * @param env GraphQL 실행 환경
     * @return 공개 응답용 GraphQL 오류
     */
    @Override
    protected GraphQLError resolveToSingleError(Throwable ex, DataFetchingEnvironment env) {
        if (ex instanceof CmGraphQLException gqe) {
            return getGraphQLError(gqe, env);
        }

        return getGraphQLError(new CmGraphQLException(ex), env);
    }
}
