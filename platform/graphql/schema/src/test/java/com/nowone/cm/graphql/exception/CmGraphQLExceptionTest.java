package com.nowone.cm.graphql.exception;

import static org.assertj.core.api.Assertions.assertThat;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import graphql.ErrorClassification;
import graphql.ErrorType;
import graphql.GraphQLError;
import graphql.language.SourceLocation;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * {@link CmGraphQLException#getMessage()}의 동작을 검증하는 단위 테스트.
 *
 * <p>H-2 (이중 HTML 인코딩) 수정 후 동작:</p>
 * <ul>
 *   <li>{@code getMessage()}는 unwrap된 raw 메시지를 반환한다 (HTML 인코딩 없음).</li>
 *   <li>인코딩 책임은 {@code AbstractDataFetcherExceptionResolver#getMessage}로 단일화.</li>
 * </ul>
 */
class CmGraphQLExceptionTest {

    @Test
    @DisplayName("e == null 이면 'error null!' raw 반환 (인코딩 없음)")
    void getMessage_shouldReturnErrorNullRaw_whenCauseIsNull() {
        CmGraphQLException gqe = new CmGraphQLException((Throwable) null);

        assertThat(gqe.getMessage()).isEqualTo("error null!");
    }

    @Test
    @DisplayName("CmException cause면 cbe.getMessage()를 raw 그대로 반환 (인코딩 없음)")
    void getMessage_shouldReturnRawMessage_whenCauseIsCmException() {
        CmException cause = new CmException(CmErrorCode.COMMON_ERROR) {
            private static final long serialVersionUID = 1L;

            @Override
            public String getMessage() {
                return "hello <b>world</b>";
            }
        };
        CmGraphQLException gqe = new CmGraphQLException(cause);

        // raw 문자열 그대로 (인코딩 없음). <b> 마크업이 보존됨.
        assertThat(gqe.getMessage()).isEqualTo("hello <b>world</b>");
    }

    @Test
    @DisplayName("비-CmException cause면 e.getMessage()를 raw 그대로 반환 (인코딩 없음)")
    void getMessage_shouldReturnRawMessage_whenCauseIsNotCmException() {
        IllegalArgumentException cause = new IllegalArgumentException("invalid <arg>");
        CmGraphQLException gqe = new CmGraphQLException(cause);

        // raw 문자열 그대로 (인코딩 없음).
        assertThat(gqe.getMessage()).isEqualTo("invalid <arg>");
    }

    @Test
    @DisplayName("CmException cause의 getMessage()가 null이면 errorId를 raw 반환")
    void getMessage_shouldReturnErrorIdRaw_whenCmExceptionMessageIsNull() {
        CmException cause = new CmException(CmErrorCode.COMMON_ERROR) {
            private static final long serialVersionUID = 1L;

            @Override
            public String getMessage() {
                return null;
            }
        };
        CmGraphQLException gqe = new CmGraphQLException(cause);

        // CmErrorCode.COMMON_ERROR.getErrorId() == "COMMON_ERROR" (enum name)
        assertThat(gqe.getMessage()).isEqualTo("COMMON_ERROR");
    }

    @Test
    @DisplayName("비-CmException cause의 getMessage()가 null이면 'error!' raw 반환")
    void getMessage_shouldReturnErrorFallbackRaw_whenGenericMessageIsNull() {
        IllegalArgumentException cause = new IllegalArgumentException() {
            private static final long serialVersionUID = 1L;

            @Override
            public String getMessage() {
                return null;
            }
        };
        CmGraphQLException gqe = new CmGraphQLException(cause);

        assertThat(gqe.getMessage()).isEqualTo("error!");
    }

    // ===== H-4: GraphQLError 인터페이스 구현 검증 =====

    @Test
    @DisplayName("[H-4] CmGraphQLException이 GraphQLError 인터페이스를 구현한다 (instanceof true)")
    void shouldImplementGraphQLError() {
        CmGraphQLException gqe = new CmGraphQLException((Throwable) null);

        assertThat(gqe).isInstanceOf(GraphQLError.class);
    }

    @Test
    @DisplayName("[H-4] getErrorType()은 non-null ErrorClassification 반환 (DataFetchingException)")
    void getErrorType_shouldReturnDataFetchingException() {
        CmGraphQLException gqe = new CmGraphQLException((Throwable) null);

        ErrorClassification type = gqe.getErrorType();

        assertThat(type).isNotNull();
        assertThat(type).isEqualTo(ErrorType.DataFetchingException);
    }

    @Test
    @DisplayName("[H-4] getExtensions()는 CmException cause 기반 extensions map 반환 (success/error 키 포함)")
    void getExtensions_shouldReturnMapWithCmExceptionKeys() {
        CmException cause = new CmException(CmErrorCode.NOT_LOGIN);
        CmGraphQLException gqe = new CmGraphQLException(cause);

        Map<String, Object> ext = gqe.getExtensions();

        assertThat(ext).isNotNull();
        assertThat(ext).containsKey("success");
        assertThat(ext).containsEntry("success", false);
        assertThat(ext).containsKey("error");
        assertThat(ext).containsEntry("error", CmErrorCode.NOT_LOGIN.getErrorId());
    }

    @Test
    @DisplayName("[H-4] getLocations()는 null 반환 (위치 정보 없음, GraphQLError 계약 허용)")
    void getLocations_shouldReturnNull() {
        CmGraphQLException gqe = new CmGraphQLException((Throwable) null);

        List<SourceLocation> locations = gqe.getLocations();

        // null 또는 empty list 모두 GraphQLError 계약에 부합
        assertThat(locations == null || locations.isEmpty()).isTrue();
    }
}
