package com.nowone.cm.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class UrlUtilTest {

    @Test
    void formEncodingUsesPlusForSpaces() {
        // 폼 인코더는 공백을 더하기 기호로 쓰고, 폼 디코더는 두 공백 표현을 모두 해석한다.
        assertThat(UrlUtil.encode("a b")).isEqualTo("a+b");
        assertThat(UrlUtil.decode("a+b")).isEqualTo("a b");
        assertThat(UrlUtil.decode("a%20b")).isEqualTo("a b");
    }

    @Test
    void componentEncodingUsesPercent20AndPreservesPunctuation() {
        // 컴포넌트 인코더는 폼과 달리 공백을 %20으로 바꾸고 지정된 문장 부호를 보존한다.
        assertThat(UrlUtil.encodeURIComponent("a b!*'()~")).isEqualTo("a%20b!*'()~");
    }

    @Test
    void formEncodingPreservesNullAndEmptyValues() {
        // 편의 메서드는 null을 그대로 반환하고 빈 문자열을 누락된 값으로 취급하지 않는다.
        assertThat(UrlUtil.encode(null)).isNull();
        assertThat(UrlUtil.encode("")).isEmpty();
        assertThat(UrlUtil.decode(null)).isNull();
    }

    @Test
    void getServerUrlDropsPathAndPreservesOnlyExplicitPorts() {
        // 서버 주소에 경로, 쿼리, 프래그먼트는 포함하지 않는다.
        assertThat(UrlUtil.getServerUrl("http://example.com/path?x=1#f")).isEqualTo("http://example.com");
        // 포트가 명시되면 기본 포트라도 유지하고, 생략되면 기본 포트를 추가하지 않는다.
        assertThat(UrlUtil.getServerUrl("http://example.com:8080/path")).isEqualTo("http://example.com:8080");
        assertThat(UrlUtil.getServerUrl("https://example.com:443/path")).isEqualTo("https://example.com:443");
        assertThat(UrlUtil.getServerUrl("https://example.com/path")).isEqualTo("https://example.com");
    }

    @Test
    void getServerUrlReturnsOriginalInputWhenItCannotExtractServer() {
        // 상대 URI와 문법이 잘못된 입력 모두 예외 대신 원문을 반환한다.
        assertThat(UrlUtil.getServerUrl("/relative/path")).isEqualTo("/relative/path");
        assertThat(UrlUtil.getServerUrl("http://exa mple.com")).isEqualTo("http://exa mple.com");
        // null과 빈 문자열도 원래 입력 그대로 유지한다.
        assertThat(UrlUtil.getServerUrl(null)).isNull();
        assertThat(UrlUtil.getServerUrl("")).isEmpty();
    }

    @Test
    void isSameServerComparesEffectivePortsAndProtocols() {
        // 포트가 생략된 HTTP URL은 명시적으로 80번 포트를 쓰는 HTTP URL과 같은 서버다.
        assertThat(UrlUtil.isSameServer("http://a.com/x", "http://a.com:80/y")).isTrue();
        // 호스트가 같아도 프로토콜이 다르면 다른 서버다.
        assertThat(UrlUtil.isSameServer("http://a.com", "https://a.com")).isFalse();
    }

    @Test
    void isSameServerReturnsFalseForAnUnusableUrl() {
        // 어느 쪽이든 URL로 해석할 수 없거나 값이 없으면 같은 서버가 아니다.
        assertThat(UrlUtil.isSameServer("/relative", "http://a.com")).isFalse();
        assertThat(UrlUtil.isSameServer("http://a.com", "http://exa mple.com")).isFalse();
        assertThat(UrlUtil.isSameServer(null, "http://a.com")).isFalse();
        assertThat(UrlUtil.isSameServer("http://a.com", "")).isFalse();
    }

    @Test
    void getUrlRebuildsTheQueryAndPreservesTheFragment() {
        // 기존 매개변수와 새 매개변수를 한 쿼리로 조립하고 원래 프래그먼트를 끝에 둔다.
        assertThat(UrlUtil.getUrl("http://h/p?x=1#f", Map.of("y", "2"))).isEqualTo("http://h/p?x=1&y=2#f");
    }

    /** 단일 키 추가는 이미 존재하는 키의 값과 URL 원문을 보존하고 새 키를 프래그먼트 앞에 붙인다. */
    @Test
    void addsSingleParameterOnlyWhenMissing() {
        String url = "/path?x=a%20b&y=2#section";

        assertThat(UrlUtil.getUrl(url, "x", "new")).isEqualTo(url);
        assertThat(UrlUtil.getUrl(url, "z", "3")).isEqualTo("/path?x=a+b&y=2&z=3#section");
    }

    /** 맵, 가변 인자, 쿼리 문자열로 병합하면 기존 키의 위치에서 값을 교체하고 새 키는 끝에 추가한다. */
    @Test
    void mergesQueryParametersInOrderAcrossInputFormats() {
        String url = "/path?x=1&y=2#section";
        String expected = "/path?x=3&y=2&z=4#section";

        assertThat(UrlUtil.getUrl(url, Map.of("x", "3", "z", "4"))).isEqualTo(expected);
        assertThat(UrlUtil.getUrl(url, "x", "3", "z", "4")).isEqualTo(expected);
        assertThat(UrlUtil.addQueryString(url, "x=3&z=4")).isEqualTo(expected);
    }

    /**
     * 기존 키와 새 키를 추가 쿼리에서 반복해도 각 키의 첫 위치와 마지막 값이 유지되어야 한다.
     * 인코딩된 키와 구분자를 포함해 디코딩한 이름으로 병합하고 프래그먼트를 보존하는지 확인한다.
     */
    @Test
    void mergesRepeatedKeysInFirstOccurrenceOrder() {
        String url = "/path?x=1&y=2#section";
        String query = "?z=first&x=3&flag&%78=4&z=a%26b%3Dc";

        assertThat(UrlUtil.addQueryString(url, query)).isEqualTo("/path?x=4&y=2&z=a%26b%3Dc&flag=#section");
    }

    /**
     * 기존 쿼리가 없는 URL에 빈 항목과 값 없는 키를 섞어 추가한다.
     * 빈 항목은 건너뛰고 값 없는 키는 빈 값으로 유지해 프래그먼트 앞에 넣어야 한다.
     */
    @Test
    void addsQueryBeforeFragmentWhenOriginalQueryIsMissing() {
        assertThat(UrlUtil.addQueryString("/path#section", " ?flag&&empty=&q=a%20b "))
                .isEqualTo("/path?flag=&empty=&q=a+b#section");
    }

    /**
     * 추가할 항목이 없는 물음표 하나를 전달하면 기존 쿼리와 프래그먼트가 사라지지 않아야 한다.
     */
    @Test
    void keepsExistingParametersWhenAdditionalQueryHasNoPairs() {
        assertThat(UrlUtil.addQueryString("/path?x=1#section", "?")).isEqualTo("/path?x=1#section");
    }

    @Test
    void toQueryStringWritesOnlyTheKeyForANullValue() {
        // null 값을 허용하는 맵을 사용해 등호 없이 키만 남는지 확인한다.
        Map<String, String> queryMap = new LinkedHashMap<>();
        queryMap.put("k", null);

        assertThat(UrlUtil.toQueryString(queryMap)).isEqualTo("k");
    }

    @Test
    void toQueryStringSkipsNullKeys() {
        // null 키 항목은 값이 있더라도 생략하고, 정상 항목은 유지한다.
        Map<String, String> queryMap = new LinkedHashMap<>();
        queryMap.put(null, "ignored");
        queryMap.put("k", "v");

        assertThat(UrlUtil.toQueryString(queryMap)).isEqualTo("k=v");
    }
}
