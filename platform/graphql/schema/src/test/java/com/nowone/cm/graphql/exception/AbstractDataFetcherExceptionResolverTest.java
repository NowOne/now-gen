package com.nowone.cm.graphql.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import graphql.ErrorClassification;
import graphql.ErrorType;
import graphql.GraphQLError;
import graphql.Scalars;
import graphql.execution.ExecutionStepInfo;
import graphql.execution.ResultPath;
import graphql.language.Field;
import graphql.language.SourceLocation;
import graphql.schema.DataFetchingEnvironment;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.MessageSource;
import org.springframework.context.support.StaticMessageSource;

/** 실제 GraphQL 오류 빌더와 표준 응답 맵에서 공개 메시지 및 확장 필드 계약을 검증한다. */
class AbstractDataFetcherExceptionResolverTest {

    private static final String SYNTHETIC_SECRET = "synthetic-private-marker";
    private static final String SYNTHETIC_PATH = "/fictional/internal/config";
    private static final String RAW_MESSAGE = "<b>" + SYNTHETIC_SECRET + " " + SYNTHETIC_PATH + "</b>";
    private static final String COMMON_KO = "요청을 처리하지 못했습니다.";
    private static final String COMMON_EN = "The request could not be processed.";

    private StaticMessageSource messageSource;
    private TestResolver resolver;

    @BeforeEach
    void setUp() {
        messageSource = new StaticMessageSource();
        messageSource.addMessage("error.common", Locale.KOREAN, COMMON_KO);
        messageSource.addMessage("error.common", Locale.ENGLISH, COMMON_EN);
        resolver = new TestResolver(messageSource);
    }

    @Test
    @DisplayName("일반 예외의 HTML·합성 비밀·가상 경로 대신 요청 언어별 공통 안내를 반환한다")
    void localizesGenericErrorsWithoutExposingRawDetails() {
        Throwable cause = new IllegalArgumentException(RAW_MESSAGE);

        GraphQLError korean = resolver.resolveToSingleError(cause, environment(Locale.KOREAN));
        GraphQLError english = resolver.resolveToSingleError(cause, environment(Locale.ENGLISH));

        String koreanId = assertPublicError(korean, COMMON_KO, null);
        assertThat(assertPublicError(english, COMMON_EN, null)).isNotEqualTo(koreanId);
    }

    @Test
    @DisplayName("일반 예외를 감싼 경우에도 원인과 응답 ID를 같은 로그 호출에 한 번 전달한다")
    void correlatesWrappedCauseWithPublicError() {
        TestResolver loggingResolver = spy(resolver);
        Throwable cause = new IllegalStateException(RAW_MESSAGE);

        GraphQLError error =
                loggingResolver.resolveToSingleError(new CmGraphQLException(cause), environment(Locale.KOREAN));

        String id = assertPublicError(error, COMMON_KO, null);
        verify(loggingResolver).log(cause, "correlationId=" + id);
        verify(loggingResolver, never()).log(any(Throwable.class));
    }

    @Test
    @DisplayName("GraphQLError 구현 예외의 원본 메시지와 임의 확장 필드를 폐기한다")
    void rebuildsThrowableGraphQlErrors() {
        Throwable error = new SyntheticGraphQlException();

        GraphQLError result = resolver.resolveToSingleError(error, environment(Locale.ENGLISH));

        assertThat(result).isNotSameAs(error);
        assertPublicError(result, COMMON_EN, null);
    }

    @Test
    @DisplayName("원인 없는 래퍼도 직접 오류 생성 경로에서 공통 안내와 로그 상관 ID를 사용한다")
    void handlesNullCauseWhenBuildingErrorDirectly() {
        TestResolver loggingResolver = spy(resolver);
        CmGraphQLException wrapper = new CmGraphQLException(null);

        GraphQLError error = loggingResolver.getGraphQLError(wrapper, environment(Locale.KOREAN));

        String id = assertPublicError(error, COMMON_KO, null);
        verify(loggingResolver).log(wrapper, "correlationId=" + id);
    }

    @Test
    @DisplayName("도메인 오류의 공개 코드와 인자·필드명 번역을 보존하고 HTML을 한 번만 인코딩한다")
    void preservesLocalizedDomainErrorAndFiltersDataMap() {
        String messageId = CmErrorCode.NOT_LOGIN.getMsgId();
        messageSource.addMessage(messageId, Locale.KOREAN, "field.account: {0}");
        messageSource.addMessage("field.account", Locale.KOREAN, "계정");
        Map<String, Object> privateData = Map.of("arbitraryInternalKey", SYNTHETIC_SECRET);
        CmException cause = CmException.builder()
                .errorCode(CmErrorCode.NOT_LOGIN)
                .message(RAW_MESSAGE)
                .msgNameId("field.account")
                .msgArgs(List.of("<값>&"))
                .dataMap(privateData)
                .build();

        GraphQLError error = resolver.resolveToSingleError(cause, environment(Locale.KOREAN));

        assertPublicError(error, "계정: &lt;값&gt;&amp;", CmErrorCode.NOT_LOGIN.getErrorId());
        // 필터링은 새 응답에만 적용되며 진단에 사용할 원본 데이터는 변경하지 않는다.
        assertThat(cause.getDataMap()).containsExactlyEntriesOf(privateData);
    }

    @Test
    @DisplayName("필드명 번역이 없으면 기존처럼 필드 식별자를 유지한다")
    void keepsFieldIdentifierWhenFieldTranslationIsMissing() {
        messageSource.addMessage("domain.validation", Locale.ENGLISH, "Invalid field.account");
        CmException cause = CmException.builder()
                .errorId("PUBLIC_CODE")
                .message(RAW_MESSAGE)
                .msgId("domain.validation")
                .msgNameId("field.account")
                .build();

        assertPublicError(
                resolver.resolveToSingleError(cause, environment(Locale.ENGLISH)),
                "Invalid field.account",
                "PUBLIC_CODE");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "domain.missing"})
    @DisplayName("메시지 키가 없거나 번역되지 않은 도메인 오류는 공개 코드와 공통 안내만 남긴다")
    void fallsBackToCommonErrorForUnavailableDomainMessage(String messageId) {
        CmException cause = CmException.builder()
                .errorId("PUBLIC_CODE")
                .msgId(messageId)
                .message(RAW_MESSAGE)
                .build();

        assertPublicError(resolver.resolveToSingleError(cause, environment(Locale.KOREAN)), COMMON_KO, "PUBLIC_CODE");
    }

    @Test
    @DisplayName("공통 번역도 없으면 예외 원문이 아닌 고정된 공통 키를 반환한다")
    void fallsBackToSafeKeyWhenCommonMessageIsMissing() {
        TestResolver withoutTranslations = new TestResolver(new StaticMessageSource());

        GraphQLError error = withoutTranslations.resolveToSingleError(
                new IllegalArgumentException(RAW_MESSAGE), environment(Locale.ENGLISH));

        assertPublicError(error, "error.common", null);
    }

    /** 실제 오류 빌더가 표준 위치와 실행 경로를 구성하도록 필요한 환경만 설정한다. */
    private static DataFetchingEnvironment environment(Locale locale) {
        DataFetchingEnvironment env = mock(DataFetchingEnvironment.class);
        when(env.getLocale()).thenReturn(locale);
        when(env.getField())
                .thenReturn(Field.newField("sample")
                        .sourceLocation(new SourceLocation(1, 3))
                        .build());
        when(env.getExecutionStepInfo())
                .thenReturn(ExecutionStepInfo.newExecutionStepInfo()
                        .type(Scalars.GraphQLString)
                        .path(ResultPath.parse("/sample"))
                        .build());
        return env;
    }

    /** 원본 확장 맵과 직렬화된 공개 응답에서 각각 허용된 키와 값을 정확히 확인한다. */
    private static String assertPublicError(GraphQLError error, String message, String errorId) {
        Map<String, Object> extensions = error.getExtensions();
        String id = (String) extensions.get("correlationId");
        assertThat(id).isNotNull();
        assertThat(UUID.fromString(id).toString()).isEqualTo(id);
        Map<String, Object> expected = errorId == null
                ? Map.of("message", message, "correlationId", id)
                : Map.of("message", message, "correlationId", id, "errorId", errorId);
        assertThat(extensions).containsExactlyInAnyOrderEntriesOf(expected);
        assertThat(error.getMessage()).isEqualTo(message);

        Map<String, Object> specification = error.toSpecification();
        Map<String, Object> serializedExtensions = new HashMap<>(expected);
        serializedExtensions.put("classification", "DataFetchingException");
        assertThat(specification)
                .containsOnlyKeys("message", "extensions", "path", "locations")
                .containsEntry("message", message)
                .containsEntry("extensions", serializedExtensions)
                .containsEntry("path", List.of("sample"))
                .containsEntry("locations", List.of(Map.of("line", 1, "column", 3)));
        assertThat(specification.toString())
                .doesNotContain(SYNTHETIC_SECRET, SYNTHETIC_PATH, "arbitraryInternalKey", "IllegalArgumentException");
        return id;
    }

    private static class TestResolver extends AbstractDataFetcherExceptionResolver {
        TestResolver(MessageSource messageSource) {
            super(messageSource);
        }
    }

    /** 도메인 래퍼가 아닌 GraphQLError 구현도 일반 예외와 같은 공개 경계를 거쳐야 한다. */
    private static final class SyntheticGraphQlException extends RuntimeException implements GraphQLError {
        SyntheticGraphQlException() {
            super(RAW_MESSAGE);
        }

        /** 가짜 오류에는 문서 위치가 없다. */
        @Override
        public List<SourceLocation> getLocations() {
            return List.of();
        }

        /** 원본 분류는 새 응답으로 전달하지 않는다. */
        @Override
        public ErrorClassification getErrorType() {
            return ErrorType.ValidationError;
        }

        /** 허용목록 밖의 합성 확장 필드가 응답에 복사되지 않는지 확인한다. */
        @Override
        public Map<String, Object> getExtensions() {
            return Map.of("arbitraryInternalKey", SYNTHETIC_SECRET);
        }
    }
}
