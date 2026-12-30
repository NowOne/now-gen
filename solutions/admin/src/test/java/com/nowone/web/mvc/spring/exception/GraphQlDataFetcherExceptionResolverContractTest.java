package com.nowone.web.mvc.spring.exception;

import static org.assertj.core.api.Assertions.assertThat;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import graphql.ErrorClassification;
import graphql.ErrorType;
import graphql.GraphQLError;
import graphql.language.SourceLocation;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.graphql.ExecutionGraphQlResponse;
import org.springframework.graphql.execution.DefaultExecutionGraphQlService;
import org.springframework.graphql.execution.GraphQlSource;
import org.springframework.graphql.support.DefaultExecutionGraphQlRequest;

/** 관리자 Resolver를 실제 GraphQL 실행과 운영 메시지 번들에 연결하는 격리 계약 테스트다. */
class GraphQlDataFetcherExceptionResolverContractTest {

    private static final String SYNTHETIC_SECRET = "synthetic-admin-private-marker";
    private static final String SYNTHETIC_PATH = "/fictional/admin/internal.conf";
    private static final String RAW_MESSAGE = "<b>" + SYNTHETIC_SECRET + " " + SYNTHETIC_PATH + "</b>";
    private static final String PRIVATE_EXTENSION = "arbitraryPrivateExtension";
    private static final String SCHEMA = """
            type Query {
                genericFailure: String
                domainFailure: String
                graphQlFailure: String
            }
            """;

    @Test
    @DisplayName("관리자 GraphQL 오류는 안전하게 직렬화되고 응답 UUID로 서버 로그의 원본 예외를 찾을 수 있다")
    void serializesPublicErrorsAndCorrelatesOriginalThrowables() {
        IllegalStateException generic = new IllegalStateException(RAW_MESSAGE);
        CmException domain = CmException.builder()
                .errorCode(CmErrorCode.NOT_LOGIN)
                .message(RAW_MESSAGE)
                .data(PRIVATE_EXTENSION, SYNTHETIC_SECRET)
                .build();
        SyntheticGraphQlException disguised = new SyntheticGraphQlException();

        // 서비스 자동 구성이나 외부 시스템을 시작하지 않고 실제 관리자 Resolver만 등록한다.
        try (AnnotationConfigApplicationContext context =
                new AnnotationConfigApplicationContext(ResolverConfiguration.class)) {
            GraphQlDataFetcherExceptionResolver resolver = context.getBean(GraphQlDataFetcherExceptionResolver.class);
            GraphQlSource source = GraphQlSource.schemaResourceBuilder()
                    .schemaResources(
                            new ByteArrayResource(SCHEMA.getBytes(StandardCharsets.UTF_8), "contract.graphqls"))
                    .configureRuntimeWiring(builder -> builder.type(
                            "Query",
                            query -> query.dataFetcher("genericFailure", environment -> {
                                        throw generic;
                                    })
                                    .dataFetcher("domainFailure", environment -> {
                                        throw domain;
                                    })
                                    .dataFetcher("graphQlFailure", environment -> {
                                        throw disguised;
                                    })))
                    .exceptionResolvers(List.of(resolver))
                    .build();
            DefaultExecutionGraphQlService service = new DefaultExecutionGraphQlService(source);

            // 클래스 전용 로거에만 appender를 붙인다. 기존 레벨, 부모 전달 및 appender는 건드리지 않는다.
            Logger logger = (Logger) LogManager.getLogger(GraphQlDataFetcherExceptionResolver.class);
            CapturingAppender appender = new CapturingAppender();
            appender.start();
            try {
                logger.addAppender(appender);
                Set<String> correlationIds = new HashSet<>();
                correlationIds.add(assertResponseAndLog(
                        service, appender, "genericFailure", Locale.KOREAN, "에러가 발생했습니다.", null, generic));
                correlationIds.add(assertResponseAndLog(
                        service, appender, "genericFailure", Locale.ENGLISH, "An error has occurred.", null, generic));
                correlationIds.add(assertResponseAndLog(
                        service,
                        appender,
                        "domainFailure",
                        Locale.KOREAN,
                        "로그인 되지 않았습니다.",
                        CmErrorCode.NOT_LOGIN.getErrorId(),
                        domain));
                correlationIds.add(assertResponseAndLog(
                        service,
                        appender,
                        "graphQlFailure",
                        Locale.ENGLISH,
                        "An error has occurred.",
                        null,
                        disguised));
                assertThat(correlationIds).hasSize(4);
                // Resolver가 각 실패마다 자기 로거에 한 번만 기록해야 한다.
                assertThat(appender.events).hasSize(4);
            } finally {
                logger.removeAppender(appender);
                appender.stop();
            }
        }
    }

    /** 실행 서비스의 최종 응답 맵과 해당 응답 UUID가 기록된 단 하나의 로그 이벤트를 검증한다. */
    private static String assertResponseAndLog(
            DefaultExecutionGraphQlService service,
            CapturingAppender appender,
            String field,
            Locale locale,
            String message,
            String errorId,
            Throwable original) {
        DefaultExecutionGraphQlRequest request = new DefaultExecutionGraphQlRequest(
                "{ " + field + " }", null, Map.of(), Map.of(), UUID.randomUUID().toString(), locale);
        ExecutionGraphQlResponse response = service.execute(request).block(Duration.ofSeconds(10));
        assertThat(response).isNotNull();
        Map<String, Object> serialized = response.toMap();
        assertThat(serialized.toString())
                .doesNotContain(
                        SYNTHETIC_SECRET,
                        SYNTHETIC_PATH,
                        PRIVATE_EXTENSION,
                        original.getClass().getSimpleName());

        List<?> errors = (List<?>) serialized.get("errors");
        assertThat(errors).hasSize(1);
        Map<?, ?> error = (Map<?, ?>) errors.getFirst();
        assertThat(error.get("message")).isEqualTo(message);
        assertThat(error.get("path")).isEqualTo(List.of(field));
        Map<?, ?> extensions = (Map<?, ?>) error.get("extensions");
        String id = (String) extensions.get("correlationId");
        assertThat(id).isNotNull().isNotEqualTo(request.getId());
        assertThat(UUID.fromString(id).toString()).isEqualTo(id);
        Map<String, Object> expected = errorId == null
                ? Map.of("message", message, "classification", "DataFetchingException", "correlationId", id)
                : Map.of(
                        "message", message,
                        "classification", "DataFetchingException",
                        "correlationId", id,
                        "errorId", errorId);
        assertThat(extensions).isEqualTo(expected);
        assertThat(appender.events)
                .filteredOn((LogEvent event) ->
                        event.getMessage().getFormattedMessage().contains("correlationId=" + id))
                .singleElement()
                .satisfies((LogEvent event) -> assertThat(event.getThrown()).isSameAs(original));
        return id;
    }

    @Configuration(proxyBeanMethods = false)
    static class ResolverConfiguration {
        @Bean
        MessageSource messageSource() {
            ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
            messageSource.setBasename("messages/message-error");
            messageSource.setDefaultEncoding(StandardCharsets.UTF_8.name());
            messageSource.setFallbackToSystemLocale(false);
            return messageSource;
        }

        @Bean
        GraphQlDataFetcherExceptionResolver graphQlDataFetcherExceptionResolver(MessageSource messageSource) {
            return new GraphQlDataFetcherExceptionResolver(messageSource);
        }
    }

    private static final class CapturingAppender extends AbstractAppender {
        private final List<LogEvent> events = new CopyOnWriteArrayList<>();

        CapturingAppender() {
            super("AdminGraphQlContractCapture", null, null, false);
        }

        /** 로거 내부에서 재사용되는 이벤트가 있더라도 기록 시점의 내용을 보존한다. */
        @Override
        public void append(LogEvent event) {
            events.add(event.toImmutable());
        }
    }

    /** GraphQLError를 직접 구현해도 원본 메시지, 분류, 확장 필드를 그대로 공개하면 안 된다. */
    private static final class SyntheticGraphQlException extends RuntimeException implements GraphQLError {
        SyntheticGraphQlException() {
            super(RAW_MESSAGE);
        }

        /** 합성 예외 자체에는 문서 위치가 없다. */
        @Override
        public List<SourceLocation> getLocations() {
            return List.of();
        }

        /** 원본 분류를 반환해도 응답에서는 실제 실행 오류 분류를 사용해야 한다. */
        @Override
        public ErrorClassification getErrorType() {
            return ErrorType.ValidationError;
        }

        /** 허용 목록 밖의 확장 필드가 직렬화 경계를 통과하지 않는지 확인한다. */
        @Override
        public Map<String, Object> getExtensions() {
            return Map.of(PRIVATE_EXTENSION, SYNTHETIC_SECRET);
        }
    }
}
