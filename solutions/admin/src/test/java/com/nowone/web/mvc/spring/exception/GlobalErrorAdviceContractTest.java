/*
 * Copyright 2026 NowOne ALL RIGHTS RESERVED
 * 소스의 저작권은 NowOne에게 있습니다.
 */
package com.nowone.web.mvc.spring.exception;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.nowone.web.api.ErrorAdviceContractController;
import com.nowone.web.mvc.cm.service.impl.CmMessageService;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.stereotype.Controller;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.i18n.FixedLocaleResolver;
import org.springframework.web.servlet.view.InternalResourceView;
import tools.jackson.databind.json.JsonMapper;

class GlobalErrorAdviceContractTest {

    private static final String HTML_FAILURE_PATH = "/contract/admin/html-error";
    private static final String ERROR_VIEW = "error/error";
    private static final String PUBLIC_MESSAGE = "서버 에러 발생.";

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    /** API 패키지의 403·404 예외는 원래 상태를 유지하며 내부 사유 대신 공개 JSON을 반환한다. */
    @Test
    void apiPackageUsesJsonAdviceForForbiddenAndNotFound() throws Exception {
        MockMvc mvc = mockMvc(new ErrorAdviceContractController());

        ResultActions forbidden = mvc.perform(get("/contract/api/forbidden").accept(MediaType.APPLICATION_JSON));
        ResultActions notFound = mvc.perform(get("/contract/api/missing").accept(MediaType.APPLICATION_JSON));

        assertJsonFailure(forbidden, HttpStatus.FORBIDDEN);
        assertJsonFailure(notFound, HttpStatus.NOT_FOUND);
    }

    /** API 패키지의 상태 미지정 예외는 내부 메시지를 숨기고 500 JSON을 반환한다. */
    @Test
    void ordinaryApiFailureUsesSafeJsonWithStatus500() throws Exception {
        MockMvc mvc = mockMvc(new ErrorAdviceContractController());
        ResultActions failure = mvc.perform(get("/contract/api/server-error").accept(MediaType.APPLICATION_JSON));

        assertJsonFailure(failure, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    /** API 성공 응답은 오류 봉투 없이 원래의 중첩 JSON과 캐시 금지 헤더를 유지한다. */
    @Test
    void successfulApiResponseKeepsItsPayloadAndNoStore() throws Exception {
        MockMvc mvc = mockMvc(new ErrorAdviceContractController());

        mvc.perform(get("/contract/api/success").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.version").value("1.0"))
                .andExpect(jsonPath("$.data.value").value(0.75))
                .andExpect(jsonPath("$.success").doesNotExist());
    }

    @Test
    void nonTargetHtmlControllerStillUsesErrorViewAndStatus() throws Exception {
        MockMvc mvc = mockMvc(new ErrorAdviceContractController(), new HtmlFailureController());

        mvc.perform(get(HTML_FAILURE_PATH).accept(MediaType.TEXT_HTML))
                .andExpect(status().isNotFound())
                .andExpect(view().name(ERROR_VIEW))
                .andExpect(model().attribute("error", "SERVER_ERROR"))
                .andExpect(model().attribute("error_msg", PUBLIC_MESSAGE));
    }

    private MockMvc mockMvc(Object... controllers) {
        // 서버 전체나 외부 서비스 없이 두 실제 어드바이스의 선택과 우선순위를 확인한다.
        StaticMessageSource messageSource = new StaticMessageSource();
        messageSource.addMessage("error.server", Locale.KOREAN, PUBLIC_MESSAGE);
        CmMessageService cmMessageService = new CmMessageService(messageSource, new FixedLocaleResolver(Locale.KOREAN));
        return MockMvcBuilders.standaloneSetup(controllers)
                .setControllerAdvice(
                        new GlobalErrorRestExceptionHandler(cmMessageService),
                        new GlobalErrorExceptionHandler(cmMessageService, "js-1", "file-1", "", ERROR_VIEW))
                .setMessageConverters(new JacksonJsonHttpMessageConverter(jsonMapper))
                .setSingleView(new InternalResourceView("/contract/rendered-error"))
                .build();
    }

    private static void assertJsonFailure(ResultActions result, HttpStatus expectedStatus) throws Exception {
        result.andExpect(status().is(expectedStatus.value()))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.statusCode").value(expectedStatus.value()))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorId").value("SERVER_ERROR"))
                .andExpect(jsonPath("$.errorMsg").value(PUBLIC_MESSAGE));
    }

    @Controller
    static class HtmlFailureController {

        @GetMapping(HTML_FAILURE_PATH)
        public String failHtmlRequest() {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "샘플 페이지 없음");
        }
    }
}
