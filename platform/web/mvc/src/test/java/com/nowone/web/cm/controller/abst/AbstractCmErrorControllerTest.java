package com.nowone.web.cm.controller.abst;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import com.nowone.web.mvc.cm.http.service.HttpModelService;
import com.nowone.web.mvc.cm.http.service.impl.DefaultErrorHttpService;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

class AbstractCmErrorControllerTest {

    private static final String PUBLIC_MESSAGE = "화면 처리 중 오류가 발생했습니다.";
    private static final String SYNTHETIC_MESSAGE = "합성 테스트 예외 메시지";
    private static final String SYNTHETIC_URI = "/synthetic-error-source";
    private static final String SYNTHETIC_PARAMETER = "synthetic-error-parameter";
    private static final String INITIAL_STATUS = AbstractCmErrorControllerTest.class.getName() + ".initialStatus";
    private static final Map<String, Object> VERSION_INFO =
            Map.of("extJsVersion", Map.of("nowjs", "test"), "mainJsVersion", "js-test", "mainFileVersion", "file-test");

    private DefaultErrorHttpService defaultErrorHttpService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        HttpModelService httpModelService = mock(HttpModelService.class);
        // 버전 값은 보존하되, 충돌하는 공개 키는 반환하는 모델에서 덮어써야 한다.
        when(httpModelService.getVersionInfo())
                .thenReturn(Map.of(
                        "extJsVersion", VERSION_INFO.get("extJsVersion"),
                        "mainJsVersion", VERSION_INFO.get("mainJsVersion"),
                        "mainFileVersion", VERSION_INFO.get("mainFileVersion"),
                        "status", 201,
                        "message", "합성 버전 모델 메시지"));
        defaultErrorHttpService = new DefaultErrorHttpService(httpModelService);

        // 추상 컨트롤러의 @RequestMapping을 상속하고, 선언된 설정 키와 기본 경로의 짝을 명시한다.
        mockMvc = MockMvcBuilders.standaloneSetup(new TestErrorController(defaultErrorHttpService))
                .addPlaceholderValue("url.error", "/error")
                .addPlaceholderValue("url.error.redirect", "/error/state")
                .addPlaceholderValue("url.error.access.denied", "/error/denied")
                .addPlaceholderValue("url.error.user.lock", "/error/userlock")
                .addInterceptors(new HandlerInterceptor() {
                    @Override
                    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                        // 오류 처리 진입 전에 이미 설정된 응답 상태를 재현한다.
                        response.setStatus((Integer) request.getAttribute(INITIAL_STATUS));
                        return true;
                    }
                })
                .setViewResolvers(new InternalResourceViewResolver("/test-views/", ".html"))
                .build();
    }

    @ParameterizedTest
    @CsvSource({
        "GET, /error, 403, 404, 403, error/403",
        "POST, /error, 404, 500, 404, error/404",
        "GET, /error/state, 500, 403, 500, error/500",
        "POST, /error/state, 422, 404, 422, error/error",
        "GET, /error/denied, 404, 500, 403, error/403",
        "POST, /error/denied, 404, 500, 403, error/403",
        "GET, /error/userlock, 404, 500, 403, error/userlock",
        "POST, /error/userlock, 404, 500, 403, error/userlock"
    })
    void mapsGetAndPostToDefaultErrorResponses(
            String method, String path, int statusAttribute, int initialStatus, int expectedStatus, String expectedView)
            throws Exception {
        assertPublicErrorResponse(method, path, statusAttribute, initialStatus, expectedStatus, expectedView);
    }

    @ParameterizedTest
    @MethodSource("statusCases")
    void acceptsOnlyIntegerErrorAttributesAndFallsBackToResponseThen500(
            String path, Object statusAttribute, int initialStatus, int expectedStatus, String expectedView)
            throws Exception {
        assertPublicErrorResponse("GET", path, statusAttribute, initialStatus, expectedStatus, expectedView);
    }

    private static Stream<Arguments> statusCases() {
        return Stream.of("/error", "/error/state")
                .flatMap(path -> Stream.of(
                        Arguments.of(path, 400, 404, 400, "error/error"),
                        Arguments.of(path, 599, 404, 599, "error/error"),
                        Arguments.of(path, null, 404, 404, "error/404"),
                        Arguments.of(path, "403", 503, 503, "error/error"),
                        Arguments.of(path, 403L, 404, 404, "error/404"),
                        Arguments.of(path, 399, 302, 500, "error/500"),
                        Arguments.of(path, 600, 200, 500, "error/500"),
                        Arguments.of(path, null, 200, 500, "error/500")));
    }

    @ParameterizedTest
    @CsvSource({"true, 418", "false, 404"})
    void doesNotRewriteCommittedOrAlreadyMatchingResponse(boolean committed, int initialStatus) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, 404);
        MockHttpServletResponse initialResponse = new MockHttpServletResponse();
        initialResponse.setStatus(initialStatus);
        initialResponse.setCommitted(committed);
        MockHttpServletResponse response = spy(initialResponse);

        // 커밋된 응답의 실제 상태를 보존하고, 미커밋 응답도 상태가 같으면 재설정하지 않는다.
        assertThat(defaultErrorHttpService.handleError(new ExtendedModelMap(), request, response))
                .isEqualTo("error/404");
        assertThat(response.getStatus()).isEqualTo(initialStatus);
        assertThat(response.isCommitted()).isEqualTo(committed);
        verify(response, never()).setStatus(anyInt());
        verify(response, never()).sendError(anyInt());
        verify(response, never()).sendError(anyInt(), anyString());
        verify(response, never()).reset();
        verify(response, never()).resetBuffer();
    }

    private void assertPublicErrorResponse(
            String method,
            String path,
            Object statusAttribute,
            int initialStatus,
            int expectedStatus,
            String expectedView)
            throws Exception {
        MockHttpServletRequestBuilder requestBuilder = request(HttpMethod.valueOf(method), path)
                .requestAttr(INITIAL_STATUS, initialStatus)
                .requestAttr(RequestDispatcher.ERROR_EXCEPTION, new IllegalStateException(SYNTHETIC_MESSAGE))
                .requestAttr(RequestDispatcher.ERROR_MESSAGE, SYNTHETIC_MESSAGE)
                .requestAttr(RequestDispatcher.ERROR_REQUEST_URI, SYNTHETIC_URI)
                .param("message", SYNTHETIC_PARAMETER);
        if (statusAttribute != null) {
            requestBuilder.requestAttr(RequestDispatcher.ERROR_STATUS_CODE, statusAttribute);
        }

        MvcResult result = mockMvc.perform(requestBuilder).andReturn();
        MockHttpServletResponse response = result.getResponse();
        assertThat(response.getStatus()).isEqualTo(expectedStatus);
        assertThat(response.getHeader(HttpHeaders.LOCATION)).isNull();
        assertThat(response.getErrorMessage()).isNull();
        assertThat(response.getContentAsString()).doesNotContain(SYNTHETIC_MESSAGE, SYNTHETIC_URI, SYNTHETIC_PARAMETER);

        ModelAndView modelAndView = result.getModelAndView();
        assertThat(modelAndView).isNotNull();
        assertThat(modelAndView.getViewName()).isEqualTo(expectedView);
        Map<String, Object> model = modelAndView.getModel();
        // 실제 템플릿을 실행하지 않고 공개 키와 값을 모두 비교해 내부 오류 데이터가 섞이지 않았는지 확인한다.
        assertThat(model)
                .containsAllEntriesOf(VERSION_INFO)
                .containsEntry("status", expectedStatus)
                .containsEntry("message", PUBLIC_MESSAGE);
        if ("error/error".equals(expectedView)) {
            assertThat(model)
                    .containsOnlyKeys(
                            "extJsVersion", "mainJsVersion", "mainFileVersion", "status", "message", "error_msg")
                    .containsEntry("error_msg", PUBLIC_MESSAGE);
        } else {
            assertThat(model).containsOnlyKeys("extJsVersion", "mainJsVersion", "mainFileVersion", "status", "message");
        }
    }

    @Controller
    private static class TestErrorController extends AbstractCmErrorController {

        TestErrorController(DefaultErrorHttpService defaultErrorHttpService) {
            super(defaultErrorHttpService);
        }
    }
}
