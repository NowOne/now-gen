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
import com.nowone.cm.graphql.constant.GqlConst;
import graphql.ErrorClassification;
import graphql.ErrorType;
import graphql.GraphQLError;
import graphql.language.SourceLocation;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.owasp.encoder.Encode;

/**
 * GraphQL Exception GraphQLError 처리.
 *
 * <pre>
 * "errors": [
 * {
 *   "message": "Name for character with ID 1002 could not be fetched.",
 *   "locations": [ { "line": 6, "column": 7 } ],
 *   "path": [ "hero", "heroFriends", 1, "name" ]
 *   "extensions": {
 *     // CmException: success / error / msgArgs / dataMap / message
 *   }
 * }
 * ]
 * </pre>
 *
 * <p>graphql-java 14.0부터 {@code graphql.GraphQLException}은 deprecated되었으므로
 * {@code RuntimeException}을 상속하고 {@link GraphQLError}를 구현하는 형태로 현대화했다 (H-4).</p>
 *
 * @author nowone
 */
public class CmGraphQLException extends RuntimeException implements GraphQLError {

    private static final long serialVersionUID = 1L;

    /** 에러결과 */
    protected Throwable e;

    public CmGraphQLException(Throwable e) {
        super(e);
        this.e = e;
    }

    @Override
    public String getMessage() {

        if (e == null) {
            return "error null!";
        }

        return unwrappedMessage();
    }

    /**
     * Throwable에서 unwrap된 원본 메시지를 반환한다. HTML 인코딩은 호출자(Resolver)가 단일 적용한다.
     *
     * <p>이중 인코딩 방지: 본 메서드는 {@link Encode#forHtml(String)}을 호출하지 않는다.
     * 출력 직전(예: {@code AbstractDataFetcherExceptionResolver#getGraphQLError}의 호출 경로)에
     * 단 한 번만 인코딩되도록 책임을 단일화한다.</p>
     *
     * @return unwrap된 원본 메시지 (HTML 인코딩 없음)
     */
    private String unwrappedMessage() {
        String message = null;
        if (e instanceof CmException) {
            CmException cbe = (CmException) e;
            message = cbe.getMessage() != null ? cbe.getMessage() : cbe.getErrorId();
        } else {
            message = e.getMessage() != null ? e.getMessage() : "error!";
        }

        return message != null ? message : "error!";
    }

    /**
     * 응답의 내용을 Map으로 반환
     * @return
     */
    public Map<String, Object> getExtensionsMap() {
        Map<String, Object> responseMap = new HashMap<String, Object>();

        responseMap.put("success", false);

        if (e instanceof CmException) {

            CmException cbe = (CmException) e;

            if (cbe.getErrorId() != null) {
                responseMap.put(GqlConst.ERROR, cbe.getErrorId());
            }

            if (cbe.getMsgArgs() != null) {
                responseMap.put(GqlConst.MSG_ARGS, cbe.getMsgArgs());
            }

            if (cbe.getMessage() != null) {
                responseMap.put(GqlConst.MESSAGE, Encode.forHtml(cbe.getMessage()));
            }

            if (cbe.getDataMap() != null && !cbe.getDataMap().isEmpty()) {
                responseMap.put(GqlConst.DATA_MAP, cbe.getDataMap());
            }
        }

        return responseMap;
    }

    @Override
    public Map<String, Object> getExtensions() {

        if (e != null) {
            return getExtensionsMap();
        }

        return null;
    }

    // ===== GraphQLError 인터페이스 구현 =====

    @Override
    public List<SourceLocation> getLocations() {
        // 본 예외는 도메인 예외 래퍼이므로 GraphQL 문서 위치 정보 없음
        return null;
    }

    @Override
    public ErrorClassification getErrorType() {
        return ErrorType.DataFetchingException;
    }
}
