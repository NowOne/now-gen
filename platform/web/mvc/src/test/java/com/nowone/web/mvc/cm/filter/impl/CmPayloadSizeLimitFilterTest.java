package com.nowone.web.mvc.cm.filter.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.PrintWriter;
import java.io.StringWriter;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CmPayloadSizeLimitFilterTest {

    private static final long LIMIT = 1024 * 1024;

    private final CmPayloadSizeLimitFilter cmPayloadSizeLimitFilter = new CmPayloadSizeLimitFilter(1);
    private final HttpServletRequest request = mock(HttpServletRequest.class);
    private final HttpServletResponse response = mock(HttpServletResponse.class);
    private final FilterChain filterChain = mock(FilterChain.class);

    @ParameterizedTest
    @ValueSource(strings = {"POST", "PUT", "pAtCh"})
    void rejectsDeclaredLengthOverLimitWithoutReadingBody(String method) throws Exception {
        when(request.getMethod()).thenReturn(method);
        when(request.getContentLengthLong()).thenReturn(LIMIT + 1);
        StringWriter responseBody = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(responseBody));

        // 대상 메서드는 선언 길이만으로 판정하고, 초과 시 기존 400과 고정 응답 본문을 반환한다.
        cmPayloadSizeLimitFilter.doFilter(request, response, filterChain);

        verify(response).setStatus(HttpServletResponse.SC_BAD_REQUEST);
        assertEquals("Bad Request.", responseBody.toString());
        verifyNoInteractions(filterChain);
        verifyBodyNotRead();
    }

    @ParameterizedTest
    @ValueSource(longs = {LIMIT, -1})
    void passesOriginalRequestThroughAtLimitOrWithUnknownLength(long contentLength) throws Exception {
        when(request.getMethod()).thenReturn("POST");
        when(request.getContentLengthLong()).thenReturn(contentLength);

        // 상한과 같거나 길이가 미지정이면 본문을 읽거나 요청을 감싸지 않고 체인에 넘긴다.
        cmPayloadSizeLimitFilter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(same(request), same(response));
        verifyNoInteractions(response);
        verifyBodyNotRead();
    }

    @ParameterizedTest
    @ValueSource(strings = {"GET", "DELETE"})
    void passesNonTargetMethodThroughWithoutCheckingLength(String method) throws Exception {
        when(request.getMethod()).thenReturn(method);

        // 대상 외 메서드는 선언 길이도 조회하지 않고 원본 요청을 전달한다.
        cmPayloadSizeLimitFilter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(same(request), same(response));
        verify(request, never()).getContentLengthLong();
        verifyNoInteractions(response);
        verifyBodyNotRead();
    }

    private void verifyBodyNotRead() throws Exception {
        verify(request, never()).getInputStream();
        verify(request, never()).getReader();
    }
}
