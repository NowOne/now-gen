/*
 * Copyright 2026 NowOne ALL RIGHTS RESERVED
 * 소스의 저작권은 NowOne에게 있습니다.
 */
package com.nowone.web.mvc.spring.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.web.mvc.cm.service.impl.CmMessageService;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.beans.IntrospectionException;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.error.ErrorAttributeOptions;
import org.springframework.boot.web.error.ErrorAttributeOptions.Include;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.ModelAndView;

class WebMvcErrorContractTest {

    private static final String KOREAN_FALLBACK_MESSAGE = "요청을 처리할 수 없습니다.";
    private static final String FINAL_FALLBACK_MESSAGE = "Unable to process the request.";
    private static final String FALLBACK_MESSAGE_ID = "error.public.fallback";
    private static final String LOCALIZED_MESSAGE = "요청 처리 중 문제가 발생했습니다.";
    private static final String EXCEPTION_MESSAGE = "샘플 보고서 처리";
    private static final String MESSAGE_ARGUMENT = "월간 보고서";
    private static final String CAUSE_MESSAGE = "샘플 목록 읽기";
    private static final String ERROR_VIEW = "error/sample";
    private static final Locale REQUEST_LOCALE = Locale.KOREAN;
    private static final Pattern UUID_PATTERN =
            Pattern.compile("\\bcorrelationId=(?i:[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12})\\b");

    private final CmMessageService cmMessageService = mock(CmMessageService.class);
    private final HttpServletRequest request = mock(HttpServletRequest.class);
    private final HttpServletResponse response = mock(HttpServletResponse.class);
    private final AbstractGlobalRestExceptionHandler restHandler =
            new AbstractGlobalRestExceptionHandler(cmMessageService) {};
    private final AbstractGlobalExceptionHandler htmlHandler =
            new AbstractGlobalExceptionHandler(cmMessageService, "js-1", "file-1", "", ERROR_VIEW) {};

    @BeforeEach
    void setUp() {
        when(cmMessageService.getLocale(request)).thenReturn(REQUEST_LOCALE);
        when(request.getContextPath()).thenReturn("/sample");
    }

    @Test
    void restFailureKeepsHttpStatusAndDtoKeysAndUsesServerMessage() throws IntrospectionException {
        CmErrorCode publicCode = CmErrorCode.SERVER_ERROR;
        when(cmMessageService.i18n(publicCode.getMsgId(), null, REQUEST_LOCALE)).thenReturn(LOCALIZED_MESSAGE);

        // REST는 도메인 오류에도 서버 오류 분류와 기존 실패 봉투를 유지한다.
        ResponseEntity<?> result = captureDiagnostic(
                restHandler,
                publicCode,
                () -> restHandler.processException(request, sampleException(CmErrorCode.HTTP_CONNECT)));

        assertRestFailure(result, LOCALIZED_MESSAGE);
        assertThat(Introspector.getBeanInfo(CmmDTO.Response.class, Object.class).getPropertyDescriptors())
                .extracting(PropertyDescriptor::getName)
                .containsExactlyInAnyOrder(
                        "data",
                        "success",
                        "errorId",
                        "errorMsg",
                        "msgId",
                        "msgArgs",
                        "msgNameId",
                        "statusCode",
                        "params");
        verify(cmMessageService).i18n(publicCode.getMsgId(), null, REQUEST_LOCALE);
    }

    @ParameterizedTest
    @EnumSource(
            value = CmErrorCode.class,
            names = {"ACCESS_DENIED", "DATA_NOT_FOUND", "SERVER_ERROR", "HTTP_CONNECT"})
    void htmlDomainFailureUsesOnlyApprovedCodesAndKeepsViewAndModel(CmErrorCode sourceCode) {
        // HTML은 승인된 오류 ID만 그대로 사용하고 그 외에는 서버 오류로 분류한다.
        CmErrorCode publicCode = sourceCode == CmErrorCode.HTTP_CONNECT ? CmErrorCode.SERVER_ERROR : sourceCode;
        when(cmMessageService.i18n(publicCode.getMsgId(), null, REQUEST_LOCALE)).thenReturn(LOCALIZED_MESSAGE);

        ModelAndView result = captureDiagnostic(
                htmlHandler, publicCode, () -> htmlHandler.cmException(request, response, sampleException(sourceCode)));

        assertHtmlFailure(result, publicCode, LOCALIZED_MESSAGE);
        verify(cmMessageService).i18n(publicCode.getMsgId(), null, REQUEST_LOCALE);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "error.server"})
    void missingPublicMessageUsesKoreanFallbackInBothHandlers(String lookupResult) {
        // 기본 조회에서 빈 문구나 키가 반환되어도 같은 로케일의 대체 문구를 사용한다.
        when(cmMessageService.i18n(CmErrorCode.SERVER_ERROR.getMsgId(), null, REQUEST_LOCALE))
                .thenReturn(lookupResult);
        when(cmMessageService.i18n(FALLBACK_MESSAGE_ID, null, REQUEST_LOCALE)).thenReturn(KOREAN_FALLBACK_MESSAGE);

        assertFallbackInBothHandlers(REQUEST_LOCALE, KOREAN_FALLBACK_MESSAGE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ko", "en"})
    void failedPublicMessageLookupUsesFallbackInRequestLocale(String language) {
        Locale locale = Locale.forLanguageTag(language);
        String expectedMessage = Locale.KOREAN.equals(locale) ? KOREAN_FALLBACK_MESSAGE : FINAL_FALLBACK_MESSAGE;
        when(cmMessageService.getLocale(request)).thenReturn(locale);
        // 기본 조회 예외 뒤에도 요청 로케일로 대체 키를 조회한다.
        when(cmMessageService.i18n(CmErrorCode.SERVER_ERROR.getMsgId(), null, locale))
                .thenThrow(new IllegalStateException("샘플 번역 조회"));
        when(cmMessageService.i18n(FALLBACK_MESSAGE_ID, null, locale)).thenReturn(expectedMessage);

        assertFallbackInBothHandlers(locale, expectedMessage);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", FALLBACK_MESSAGE_ID})
    void missingFallbackMessageUsesFinalSafeMessage(String fallbackResult) {
        // 대체 조회도 빈 문구나 키를 반환하면 고정 문구만 응답한다.
        when(cmMessageService.i18n(FALLBACK_MESSAGE_ID, null, REQUEST_LOCALE)).thenReturn(fallbackResult);

        assertFallbackInBothHandlers(REQUEST_LOCALE, FINAL_FALLBACK_MESSAGE);
    }

    @Test
    void failedPrimaryAndFallbackLookupsUseFinalSafeMessage() {
        when(cmMessageService.i18n(CmErrorCode.SERVER_ERROR.getMsgId(), null, REQUEST_LOCALE))
                .thenThrow(new IllegalStateException("샘플 기본 번역 조회"));
        when(cmMessageService.i18n(FALLBACK_MESSAGE_ID, null, REQUEST_LOCALE))
                .thenThrow(new IllegalStateException("샘플 대체 번역 조회"));

        assertFallbackInBothHandlers(REQUEST_LOCALE, FINAL_FALLBACK_MESSAGE);
    }

    @ParameterizedTest
    @MethodSource("errorStatuses")
    void restAndHtmlUseTheSameHttpStatusClassification(Exception exception, HttpStatus expectedStatus) {
        CmErrorCode publicCode = CmErrorCode.SERVER_ERROR;
        when(cmMessageService.i18n(publicCode.getMsgId(), null, REQUEST_LOCALE)).thenReturn(LOCALIZED_MESSAGE);

        // HTTP 상태를 보존해도 응답의 공개 오류 ID와 문구는 그대로 유지한다.
        assertRestFailure(restHandler.processException(request, exception), expectedStatus, LOCALIZED_MESSAGE);
        assertHtmlFailure(htmlHandler.exception(request, response, exception), publicCode, LOCALIZED_MESSAGE);
        assertStatusAppliedToUncommittedResponse(response, expectedStatus);

        if (exception instanceof CmException cmException) {
            HttpServletResponse cmResponse = mock(HttpServletResponse.class);
            assertHtmlFailure(htmlHandler.cmException(request, cmResponse, cmException), publicCode, LOCALIZED_MESSAGE);
            assertStatusAppliedToUncommittedResponse(cmResponse, expectedStatus);
        }
    }

    @Test
    void committedHtmlResponseKeepsItsStatusInBothHandlers() {
        CmErrorCode publicCode = CmErrorCode.SERVER_ERROR;
        when(cmMessageService.i18n(publicCode.getMsgId(), null, REQUEST_LOCALE)).thenReturn(LOCALIZED_MESSAGE);
        when(response.isCommitted()).thenReturn(true);

        // 이미 커밋된 응답의 상태는 건드리지 않고 기존 오류 뷰와 모델을 반환한다.
        CmException exception = cmExceptionWithStatus(HttpStatus.NOT_FOUND.value());
        assertHtmlFailure(htmlHandler.exception(request, response, exception), publicCode, LOCALIZED_MESSAGE);
        assertHtmlFailure(htmlHandler.cmException(request, response, exception), publicCode, LOCALIZED_MESSAGE);
        verify(response, times(2)).isCommitted();
        verify(response, never()).setStatus(anyInt());
    }

    @Test
    void bootErrorAttributesKeepNumericStatusAndHonorMessageOption() {
        String publicMessage = "샘플 페이지를 찾을 수 없습니다.";
        when(request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE)).thenReturn(404);
        when(request.getAttribute(RequestDispatcher.ERROR_MESSAGE)).thenReturn(publicMessage);
        ServletWebRequest webRequest = new ServletWebRequest(request);
        AbstractCmErrorAttributes errorAttributes = new AbstractCmErrorAttributes() {};

        // 컨테이너의 상태와 공개 문구를 사용하되 기본 옵션은 메시지를 포함하지 않는다.
        ErrorAttributeOptions defaults = ErrorAttributeOptions.defaults();
        Map<String, Object> defaultAttributes = errorAttributes.getErrorAttributes(webRequest, defaults);
        Map<String, Object> withMessage =
                errorAttributes.getErrorAttributes(webRequest, defaults.including(Include.MESSAGE));

        assertThat(defaultAttributes).containsEntry("status", 404).doesNotContainKey("message");
        assertThat(withMessage).containsEntry("status", 404).containsEntry("message", publicMessage);
    }

    private static Stream<Arguments> errorStatuses() {
        return Stream.of(
                Arguments.of(new ResponseStatusException(HttpStatus.FORBIDDEN), HttpStatus.FORBIDDEN),
                Arguments.of(new ResponseStatusException(HttpStatus.NOT_FOUND), HttpStatus.NOT_FOUND),
                Arguments.of(new ErrorResponseException(HttpStatus.CONFLICT), HttpStatus.CONFLICT),
                Arguments.of(cmExceptionWithStatus(429), HttpStatus.TOO_MANY_REQUESTS),
                Arguments.of(cmExceptionWithStatus(503), HttpStatus.SERVICE_UNAVAILABLE),
                Arguments.of(cmExceptionWithStatus(399), HttpStatus.INTERNAL_SERVER_ERROR),
                Arguments.of(cmExceptionWithStatus(600), HttpStatus.INTERNAL_SERVER_ERROR),
                Arguments.of(new IllegalStateException(EXCEPTION_MESSAGE), HttpStatus.INTERNAL_SERVER_ERROR));
    }

    private static CmException cmExceptionWithStatus(int status) {
        return CmException.builder()
                .errorCode(CmErrorCode.SERVER_ERROR)
                .statusCode(status)
                .build();
    }

    private static void assertStatusAppliedToUncommittedResponse(
            HttpServletResponse servletResponse, HttpStatus expectedStatus) {
        InOrder statusOrder = inOrder(servletResponse);
        statusOrder.verify(servletResponse).isCommitted();
        statusOrder.verify(servletResponse).setStatus(expectedStatus.value());
    }

    private void assertFallbackInBothHandlers(Locale locale, String expectedMessage) {
        Exception exception = new IllegalStateException(EXCEPTION_MESSAGE);
        CmErrorCode publicCode = CmErrorCode.SERVER_ERROR;
        assertRestFailure(restHandler.processException(request, exception), expectedMessage);
        assertHtmlFailure(htmlHandler.exception(request, response, exception), publicCode, expectedMessage);
        verify(cmMessageService, times(2)).i18n(publicCode.getMsgId(), null, locale);
        verify(cmMessageService, times(2)).i18n(FALLBACK_MESSAGE_ID, null, locale);
    }

    private static void assertRestFailure(ResponseEntity<?> result, String expectedMessage) {
        assertRestFailure(result, HttpStatus.INTERNAL_SERVER_ERROR, expectedMessage);
    }

    private static void assertRestFailure(ResponseEntity<?> result, HttpStatus expectedStatus, String expectedMessage) {
        assertThat(result.getStatusCode()).isEqualTo(expectedStatus);
        assertThat(result.getBody()).isInstanceOf(CmmDTO.Response.class);
        CmmDTO.Response<?> body = (CmmDTO.Response<?>) result.getBody();
        assertThat(body.getStatusCode()).isEqualTo(result.getStatusCode().value());
        assertThat(body.isSuccess()).isFalse();
        assertThat(body.getErrorId()).isEqualTo(CmErrorCode.SERVER_ERROR.getErrorId());
        assertThat(body.getErrorMsg()).isEqualTo(expectedMessage);
        assertThat(body.getData()).isNull();
        assertThat(body.getMsgId()).isNull();
        assertThat(body.getMsgArgs()).isNull();
        assertThat(body.getMsgNameId()).isNull();
        assertThat(body.getParams()).isNullOrEmpty();
    }

    private static void assertHtmlFailure(ModelAndView result, CmErrorCode publicCode, String expectedMessage) {
        assertThat(result.getViewName()).isEqualTo(ERROR_VIEW);
        assertThat(result.getModel())
                .containsExactlyInAnyOrderEntriesOf(Map.of(
                        "contextPath",
                        "/sample",
                        "extJsVersion",
                        Map.of(),
                        "mainJsVersion",
                        "js-1",
                        "mainFileVersion",
                        "file-1",
                        "error",
                        publicCode.getErrorId(),
                        "error_msg",
                        expectedMessage));
    }

    private static CmException sampleException(CmErrorCode sourceCode) {
        return CmException.builder()
                .errorCode(sourceCode)
                .message(EXCEPTION_MESSAGE)
                .msgId("sample.notice")
                .msgArgs(new String[] {MESSAGE_ARGUMENT})
                .msgNameId("sampleField")
                .cause(new IllegalArgumentException(CAUSE_MESSAGE))
                .build();
    }

    private static <T> T captureDiagnostic(
            AbstractExceptionHandler handler, CmErrorCode publicCode, Supplier<T> handleException) {
        // 기존 핸들러 로거의 이벤트만 수집하고 검증이 실패해도 임시 수집기를 제거한다.
        Logger logger = (Logger) LoggerFactory.getLogger(handler.getClass());
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            T result = handleException.get();
            assertThat(appender.list).hasSize(1);
            ILoggingEvent event = appender.list.getFirst();
            assertThat(event.getFormattedMessage())
                    .contains("errorId=" + publicCode.getErrorId())
                    .containsPattern(UUID_PATTERN)
                    .doesNotContain(EXCEPTION_MESSAGE, MESSAGE_ARGUMENT, CAUSE_MESSAGE);
            assertThat(event.getThrowableProxy()).isNull();
            assertThat(Arrays.deepToString(event.getArgumentArray()))
                    .doesNotContain(EXCEPTION_MESSAGE, MESSAGE_ARGUMENT, CAUSE_MESSAGE);
            return result;
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }
    }
}
