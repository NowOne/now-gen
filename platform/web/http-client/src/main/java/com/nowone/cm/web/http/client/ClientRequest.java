package com.nowone.cm.web.http.client;

import java.util.HashMap;
import java.util.Map;

/**
 * {@link HttpUrlConnService}로 보낼 HTTP 요청의 불변 표현. URL, 메서드, 본문, 헤더, 쿠키, 폼 파라미터를 담는다.
 *
 * <p>{@link Builder} 패턴으로 인스턴스를 생성하며, {@link #build()} 시점��� 모든 map이 {@link Map#copyOf}로
 * 방어적 복사되어 builder가 이후 변경되거나 외부에서 map이 변조되어도 이 객��의 상태는 변하지 않는다.
 *
 * <p>사용 예:
 * <pre>{@code
 * ClientRequest req = ClientRequest.builder()
 *         .url("https://example.com/api/login")
 *         .post()
 *         .putHeader("X-Trace", "abc")
 *         .putParam("user", "alice")
 *         .putCookie("sid", "xyz")
 *         .build();
 * }</pre>
 */
public class ClientRequest {
    private final String url;
    private final String method;
    private final String contentType;
    private final String content;
    private final Map<String, String> paramMap;
    private final Map<String, String> headerMap;
    private final Map<String, String> cookieMap;

    /**
     * {@link ClientRequest}를 단계적으로 구성하는 빌더. 필드 기본값은 모두 {@code null}.
     */
    public static class Builder {

        private String url;
        private String method;
        private String contentType;
        private String content;
        private Map<String, String> paramMap;
        private Map<String, String> headerMap;
        private Map<String, String> cookieMap;

        public Builder() {}

        /**
         * 요청 대상 URL을 설정한다.
         *
         * @param url 절대 URL 문자열. {@code null} 허용(미설정 시 {@code null}로 {@code ClientRequest}에 보관).
         * @return 현재 빌더.
         */
        public Builder url(String url) {
            this.url = url;

            return this;
        }

        /**
         * HTTP 메서드를 {@code GET}으로 설정한다.
         *
         * @return 현재 빌더.
         */
        public Builder get() {
            this.method = "GET";
            return this;
        }

        /**
         * HTTP 메서드를 {@code POST}로 설정하고, Content-Type을 {@code application/x-www-form-urlencoded}로
         * 기본 설정한다. 이후 {@link #contentType(String)}으로 덮어쓸 수 있다.
         *
         * @return 현재 빌���.
         */
        public Builder post() {
            this.method = "POST";
            this.contentType = "application/x-www-form-urlencoded";

            return this;
        }

        /**
         * HTTP 메서드를 임의로 설정한다. 대소문자는 내부에서 {@code toUpperCase()}로 정규화되지 않으므로
         * {@code "GET"}, {@code "POST"}, {@code "PUT"}, {@code "DELETE"} 등 표준 대문자 사용을 권장한다.
         *
         * @param method HTTP 메서드 이름.
         * @return 현재 빌더.
         */
        public Builder method(String method) {
            this.method = method;

            return this;
        }

        /**
         * 요청 본문의 Content-Type을 설정한다(예: {@code "application/json"}).
         *
         * @param contentType MIME 타입. {@code null} 허용.
         * @return 현재 빌더.
         */
        public Builder contentType(String contentType) {
            this.contentType = contentType;

            return this;
        }

        /**
         * 요청 본문을 설정한다. {@code null}이면 폼 파라미터({@link #paramMap})가 본문으로 직렬화된다.
         *
         * @param content 본문 문자열. {@code null} 허용.
         * @return 현��� 빌더.
         */
        public Builder content(String content) {
            this.content = content;

            return this;
        }

        /**
         * 폼 파라미터 맵 전체를 교체한다. 기존에 추가된 파라미터는 모두 제거되고 {@code paramMap}의 내용으로
         * 대체된다.
         *
         * @param paramMap 파라미터 맵. {@code null}이면 내부 맵이 비어있는 채로 유지된다.
         * @return 현재 빌더.
         */
        public Builder paramMap(Map<String, String> paramMap) {
            if (this.paramMap == null) {
                this.paramMap = new HashMap<>();
            } else {
                this.paramMap.clear();
            }

            this.paramMap.putAll(paramMap);

            return this;
        }

        /**
         * 폼 파라미터 한 건을 추가한다. {@code name} 또는 {@code value}가 {@code null}이면 무시된다.
         *
         * @param name 파라미터 이름.
         * @param value 파라미터 값.
         * @return 현재 빌더.
         */
        public Builder putParam(String name, String value) {
            if (this.paramMap == null) {
                this.paramMap = new HashMap<>();
            }

            if (name != null && value != null) {
                this.paramMap.put(name, value);
            }

            return this;
        }

        /**
         * 폼 파라미터 한 건을 제거한다. 내부 맵이 비어있으면 아무 동작도 하지 않는다.
         *
         * @param name 제거할 파라미터 이름.
         * @return 현재 빌더.
         */
        public Builder removeParam(String name) {
            if (this.paramMap == null) {
                return this;
            }

            this.paramMap.remove(name);

            return this;
        }

        /**
         * 요청 헤더 맵 전체를 교체한다.
         *
         * @param headerMap 헤더 맵. {@code null}이면 내부 맵이 비어있는 채로 유지된다.
         * @return 현재 빌더.
         */
        public Builder headerMap(Map<String, String> headerMap) {
            if (this.headerMap == null) {
                this.headerMap = new HashMap<>();
            } else {
                this.headerMap.clear();
            }

            this.headerMap.putAll(headerMap);

            return this;
        }

        /**
         * 요청 헤더 한 건을 추가한다. {@code name} 또는 {@code value}가 {@code null}이면 무시된다.
         *
         * @param name 헤더 이름.
         * @param value 헤더 값.
         * @return 현재 빌더.
         */
        public Builder putHeader(String name, String value) {
            if (this.headerMap == null) {
                this.headerMap = new HashMap<>();
            }

            if (name != null && value != null) {
                this.headerMap.put(name, value);
            }

            return this;
        }

        /**
         * 요청 헤더 한 건을 제거한다.
         *
         * @param name 제거할 헤더 이름.
         * @return 현재 빌더.
         */
        public Builder removeHeader(String name) {
            if (this.headerMap == null) {
                return this;
            }

            this.headerMap.remove(name);

            return this;
        }

        /**
         * 요청 쿠키 맵 전체를 교체한다.
         *
         * @param cookieMap 쿠키 맵. {@code null}이면 내부 맵이 비어있는 채로 유지된다.
         * @return 현재 빌더.
         */
        public Builder cookieMap(Map<String, String> cookieMap) {
            if (this.cookieMap == null) {
                this.cookieMap = new HashMap<>();
            } else {
                this.cookieMap.clear();
            }

            this.cookieMap.putAll(cookieMap);

            return this;
        }

        /**
         * 쿠키 한 건을 추가한다. {@code name} 또는 {@code value}가 {@code null}이면 무시된다.
         *
         * @param name 쿠키 이름.
         * @param value 쿠키 값.
         * @return 현재 빌더.
         */
        public Builder putCookie(String name, String value) {
            if (this.cookieMap == null) {
                this.cookieMap = new HashMap<>();
            }

            if (name != null && value != null) {
                this.cookieMap.put(name, value);
            }

            return this;
        }

        /**
         * 쿠키 한 건을 제거한다.
         *
         * @param name 제거할 쿠키 이름.
         * @return 현재 빌더.
         */
        public Builder removeCookie(String name) {
            if (this.cookieMap == null) {
                return this;
            }

            this.cookieMap.remove(name);

            return this;
        }

        /**
         * 현재 빌더 상태로 {@link ClientRequest} 불변 인스턴스를 ��성한다. 내부 map은 {@link Map#copyOf}로
         * 방어적 복사된다.
         *
         * @return 새 {@link ClientRequest}.
         */
        public ClientRequest build() {
            return new ClientRequest(this);
        }
    }

    /**
     * 새 {@link Builder}를 반환한다.
     *
     * @return 빈 빌더.
     */
    public static Builder builder() {
        return new Builder();
    }

    private ClientRequest(Builder builder) {
        this.url = builder.url;
        this.method = builder.method;
        this.contentType = builder.contentType;
        this.content = builder.content;
        this.paramMap = builder.paramMap == null ? Map.of() : Map.copyOf(builder.paramMap);
        this.headerMap = builder.headerMap == null ? Map.of() : Map.copyOf(builder.headerMap);
        this.cookieMap = builder.cookieMap == null ? Map.of() : Map.copyOf(builder.cookieMap);
    }

    /**
     * @return 요청 대상 URL. 미설정 시 {@code null}.
     */
    public String getUrl() {
        return url;
    }

    /**
     * @return HTTP 메서드(예: {@code "GET"}, {@code "POST"}).
     */
    public String getMethod() {
        return method;
    }

    /**
     * @return Content-Type. 미설정 시 {@code null}.
     */
    public String getContentType() {
        return contentType;
    }

    /**
     * @return 명시적으로 설정된 ��청 본문. 없으면 {@code null}(폼 파라미터 기반 직렬화).
     */
    public String getContent() {
        return content;
    }

    /**
     * @return 폼 파라미터의 immutable 복사본. 없으면 빈 맵.
     */
    public Map<String, String> getParamMap() {
        return paramMap;
    }

    /**
     * @return 요청 헤더의 immutable 복사본. 없으면 빈 맵.
     */
    public Map<String, String> getHeaderMap() {
        return headerMap;
    }

    /**
     * @return 쿠키의 immutable 복사본. 없으면 빈 맵.
     */
    public Map<String, String> getCookieMap() {
        return cookieMap;
    }
}
