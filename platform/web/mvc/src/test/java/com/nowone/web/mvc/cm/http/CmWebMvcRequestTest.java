package com.nowone.web.mvc.cm.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.junit.jupiter.api.Test;

class CmWebMvcRequestTest {

    @Test
    void returnsOnlyExactNameMatchesInRequestOrder() {
        HttpServletRequest httpServletRequest = mock(HttpServletRequest.class);
        // 다른 이름과 대소문자만 다른 이름을 섞어, 정확히 같은 이름의 값만 요청 순서대로 남는지 확인한다.
        when(httpServletRequest.getCookies()).thenReturn(new Cookie[] {
            new Cookie("Theme", "different-case"),
            new Cookie("theme", "first"),
            new Cookie("locale", "other"),
            new Cookie("theme", "second")
        });
        CmWebMvcRequest cmWebMvcRequest = new CmWebMvcRequest(httpServletRequest);

        List<String> values = cmWebMvcRequest.getCookieValues("theme");
        assertThat(values).containsExactly("first", "second");
        assertThat(values.getFirst()).isEqualTo(cmWebMvcRequest.getCookieValue("theme"));

        // 반환 목록은 변경할 수 있고, 이를 바꾸어도 다음 조회에는 영향을 주지 않는다.
        values.add("local");
        assertThat(values).containsExactly("first", "second", "local");
        assertThat(cmWebMvcRequest.getCookieValues("theme")).containsExactly("first", "second");
    }

    @Test
    void returnsEmptyListWhenNoNameMatches() {
        HttpServletRequest httpServletRequest = mock(HttpServletRequest.class);
        when(httpServletRequest.getCookies()).thenReturn(new Cookie[] {new Cookie("locale", "other")});
        CmWebMvcRequest cmWebMvcRequest = new CmWebMvcRequest(httpServletRequest);

        // 쿠키가 있어도 요청한 이름이 없거나 이름 인자가 null이면 빈 목록을 반환한다.
        List<String> values = cmWebMvcRequest.getCookieValues("theme");
        assertThat(values).isEmpty();
        assertThat(cmWebMvcRequest.getCookieValues(null)).isEmpty();
        values.add("local");
        assertThat(values).containsExactly("local");
    }

    @Test
    void returnsEmptyListWhenRequestHasNoCookies() {
        HttpServletRequest httpServletRequest = mock(HttpServletRequest.class);
        when(httpServletRequest.getCookies()).thenReturn(null);
        CmWebMvcRequest cmWebMvcRequest = new CmWebMvcRequest(httpServletRequest);

        // Servlet 요청에 쿠키가 없으면 null 대신 변경 가능한 빈 목록을 반환한다.
        List<String> values = cmWebMvcRequest.getCookieValues("theme");
        assertThat(values).isEmpty();
        values.add("local");
        assertThat(values).containsExactly("local");
    }
}
