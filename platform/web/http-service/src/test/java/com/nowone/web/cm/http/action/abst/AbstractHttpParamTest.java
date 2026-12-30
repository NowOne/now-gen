package com.nowone.web.cm.http.action.abst;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.exception.CmException;
import com.nowone.web.cm.http.action.HttpParam;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.validation.BindException;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;

class AbstractHttpParamTest {

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void rejectsConversionErrorsRegardlessOfValidationConfiguration(boolean isValidate) {
        HttpServletRequest request = mockRequest(Map.of("quantity", new String[] {"not-a-number"}));
        Validator validator = mock(Validator.class);

        // 검증기 유무와 플래그를 조합해도 변환 오류가 우선이며 검증기는 호출되지 않는다.
        for (Validator candidate : new Validator[] {null, validator}) {
            HttpParam httpParam = httpParam(request, candidate);
            assertThatExceptionOfType(CmException.class)
                    .isThrownBy(() -> httpParam.bind(SampleInput.class, isValidate))
                    .withCauseInstanceOf(BindException.class)
                    .satisfies(
                            exception -> assertThat(((BindException) exception.getCause()).hasFieldErrors("quantity"))
                                    .isTrue());
        }
        verifyNoInteractions(validator);
    }

    @Test
    void preservesDefaultsAndConvertsOrdinaryValues() {
        // 누락된 입력은 DTO 초기값을 덮어쓰지 않고, 정상 문자열은 숫자로 변환한다.
        HttpParam empty = httpParam(mockRequest(Map.of()), null);
        HttpParam supplied = httpParam(mockRequest(Map.of("quantity", new String[] {"12"})), null);

        assertThat(empty.bind(SampleInput.class, false).getQuantity()).isEqualTo(3);
        assertThat(supplied.bind(SampleInput.class, true).getQuantity()).isEqualTo(12);
    }

    @Test
    void validatesOnlyWhenRequestedAndSurfacesValidationErrors() {
        Validator validator = new Validator() {
            @Override
            public boolean supports(Class<?> clazz) {
                return clazz == SampleInput.class;
            }

            @Override
            public void validate(Object target, Errors errors) {
                if (((SampleInput) target).getQuantity() < 5) {
                    errors.rejectValue("quantity", "minimum");
                }
            }
        };
        HttpParam httpParam = httpParam(mockRequest(Map.of("quantity", new String[] {"4"})), validator);

        // 변환은 성공하므로 검증 활성화 여부만이 결과를 바꾼다.
        assertThat(httpParam.bind(SampleInput.class, false).getQuantity()).isEqualTo(4);
        assertThatExceptionOfType(CmException.class)
                .isThrownBy(() -> httpParam.bind(SampleInput.class, true))
                .withCauseInstanceOf(BindException.class)
                .satisfies(exception -> assertThat(((BindException) exception.getCause())
                                .getFieldError("quantity")
                                .isBindingFailure())
                        .isFalse());
    }

    @Test
    void bindsOnlyExactAllowedNamesAndRejectsConversionErrorsOnThatPath() {
        // 대소문자가 다른 입력과 목록 밖의 일반 필드는 DTO 초기값에 영향을 주지 않는다.
        HttpParam httpParam =
                httpParam(mockRequest(Map.of("quantity", new String[] {"9"}, "label", new String[] {"updated"})), null);
        SampleInput result = httpParam.bindAllowed(SampleInput.class, false, Set.of("quantity"));
        assertThat(result.getQuantity()).isEqualTo(9);
        assertThat(result.getLabel()).isEqualTo("initial");

        HttpParam differentCase = httpParam(mockRequest(Map.of("Quantity", new String[] {"9"})), null);
        assertThat(differentCase
                        .bindAllowed(SampleInput.class, false, Set.of("quantity"))
                        .getQuantity())
                .isEqualTo(3);

        HttpParam invalid = httpParam(mockRequest(Map.of("quantity", new String[] {"not-a-number"})), null);
        assertThatExceptionOfType(CmException.class)
                .isThrownBy(() -> invalid.bindAllowed(SampleInput.class, false, Set.of("quantity")))
                .withCauseInstanceOf(BindException.class);
    }

    @Test
    void rejectsMissingOrInvalidAllowlistBeforeReadingRequest() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpParam httpParam = httpParam(request, null);

        // 서버 설정 오류는 요청 입력과 무관하게 거부한다.
        for (Set<String> names : java.util.Arrays.<Set<String>>asList(
                null,
                Set.of(),
                Collections.singleton(null),
                Set.of(""),
                Set.of(" "),
                Set.of("label*"),
                Set.of("group.label"),
                Set.of("label[0]"),
                Set.of("Label"),
                Set.of("unknown"),
                Set.of("readOnly"))) {
            assertThatThrownBy(() -> httpParam.bindAllowed(SampleInput.class, false, names))
                    .isInstanceOf(IllegalArgumentException.class);
        }
        verifyNoInteractions(request);
    }

    @Test
    void defaultInterfaceMethodDoesNotFallBackToCompatibilityBinding() {
        // 새 메서드를 구현하지 않은 외부 구현체의 동작을 인터페이스 대역으로 확인한다.
        HttpParam httpParam = mock(HttpParam.class, CALLS_REAL_METHODS);

        assertThatThrownBy(() -> httpParam.bindAllowed(SampleInput.class, false, Set.of("quantity")))
                .isInstanceOf(UnsupportedOperationException.class);
        verify(httpParam, never()).bind(eq(SampleInput.class), eq(false));
    }

    @Test
    void distinguishesFirstAndMultipleValues() {
        String[] labels = {"first", "second"};
        HttpServletRequest request = mockRequest(Map.of("label", labels));
        when(request.getParameter("label")).thenReturn("first");
        when(request.getParameterValues("label")).thenReturn(labels);
        HttpParam httpParam = httpParam(request, null);

        // 단건 및 맵 조회는 첫 값, 다건 조회는 모든 값을 순서대로 제공한다.
        assertThat(httpParam.getParam("label")).isEqualTo("first");
        assertThat(httpParam.getParams("label")).containsExactly("first", "second");
        assertThat(httpParam.getParamMap()).containsExactlyEntriesOf(Map.of("label", "first"));
    }

    @Test
    void keepsAnUnmodifiableSnapshotOfFirstValues() {
        String[] labels = {"first", "second"};
        HttpParam httpParam = httpParam(mockRequest(Map.of("label", labels)), null);
        Map<String, String> firstValues = httpParam.getParamMap();

        // 요청 대역의 배열을 바꿔도 이미 조회한 맵과 후속 조회는 처음 값을 유지한다.
        assertThatThrownBy(() -> firstValues.put("label", "replacement"))
                .isInstanceOf(UnsupportedOperationException.class);
        labels[0] = "changed";
        assertThat(firstValues).containsExactlyEntriesOf(Map.of("label", "first"));
        assertThat(httpParam.getParamMap()).containsExactlyEntriesOf(Map.of("label", "first"));
    }

    @Test
    void delegatesRequestAttributeLifecycleAndChecksType() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpParam httpParam = httpParam(request, null);
        when(request.getAttribute("label")).thenReturn(null, "sample");

        // Servlet 대역으로 위임 인자 및 없는 값과 타입 불일치의 분리를 검증한다.
        assertThat(httpParam.getAttr("label", String.class)).isNull();
        httpParam.setAttr("label", "sample");
        assertThat(httpParam.getAttr("label", String.class)).isEqualTo("sample");
        assertThatThrownBy(() -> httpParam.getAttr("label", Integer.class))
                .isInstanceOf(IllegalArgumentException.class);
        httpParam.removeAttr("label");

        verify(request).setAttribute("label", "sample");
        verify(request).removeAttribute("label");
    }

    @Test
    void doesNotCreateAnAbsentSessionWhenReadingOrRemovingAttributes() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpParam httpParam = httpParam(request, null);

        // 세션이 없으면 읽기는 null을 반환하고 두 제거 경로 모두 세션을 만들지 않는다.
        assertThat(httpParam.getSessionAttr("label", String.class)).isNull();
        httpParam.removeSessionAttr("label");
        httpParam.setSessionAttr("label", null);

        verify(request, times(3)).getSession(false);
        verify(request, never()).getSession(true);
        verify(request, never()).getSession();
    }

    @Test
    void canCreateASessionWhenSettingANonNullAttribute() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpSession session = mock(HttpSession.class);
        when(request.getSession(true)).thenReturn(session);
        HttpParam httpParam = httpParam(request, null);

        // 값이 있으면 생성 가능한 조회 경로에서 받은 세션에 해당 값을 저장한다.
        httpParam.setSessionAttr("label", "sample");

        verify(request).getSession(true);
        verify(session).setAttribute("label", "sample");
    }

    @Test
    void removesAnAttributeFromAnExistingSessionWhenSettingNull() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpSession session = mock(HttpSession.class);
        when(request.getSession(false)).thenReturn(session);
        HttpParam httpParam = httpParam(request, null);

        // null 저장은 기존 세션의 속성을 제거하며 생성 가능한 조회를 사용하지 않는다.
        httpParam.setSessionAttr("label", null);

        verify(request).getSession(false);
        verify(request, never()).getSession(true);
        verify(request, never()).getSession();
        verify(session).removeAttribute("label");
    }

    private static HttpServletRequest mockRequest(Map<String, String[]> parameters) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getParameterMap()).thenReturn(parameters);
        return request;
    }

    private static HttpParam httpParam(HttpServletRequest request, Validator validator) {
        return new AbstractHttpParam(request, null, null, validator) {};
    }

    public static class SampleInput {
        private int quantity = 3;
        private String label = "initial";

        public int getQuantity() {
            return quantity;
        }

        public void setQuantity(int quantity) {
            this.quantity = quantity;
        }

        public String getLabel() {
            return label;
        }

        public void setLabel(String label) {
            this.label = label;
        }

        public String getReadOnly() {
            return "fixed";
        }
    }
}
