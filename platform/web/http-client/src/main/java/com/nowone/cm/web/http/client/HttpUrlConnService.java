package com.nowone.cm.web.http.client;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.Charset;
import java.security.KeyManagementException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * HTTP 클라이언트 서비스. JDK 11+ 표준 {@link java.net.http.HttpClient}를 사용하여 외부 HTTP 엔드포인트로
 * 동기 호출을 수행한다. {@code HttpURLConnection} 레거시 API 대비 HTTP/2와 connection pool을 자동으로 활용하며,
 * 인스턴스마다 독립적인 SSL/TLS 정책을 갖는다.
 *
 * <p>스레드 안전성: 한 인스턴스는 여러 스레드에서 안전하게 재사용할 수 있다({@link java.net.http.HttpClient} 자체가
 * thread-safe). 단, {@link #isInsecureAllowed()}이 {@code true}인 dev 빌드는 운영 부적합.
 *
 * <p>사용 예:
 * <pre>{@code
 * ClientRequest request = ClientRequest.builder()
 *         .url("https://example.com/api")
 *         .get()
 *         .putHeader("X-Trace", "abc")
 *         .build();
 * HttpUrlConnService.Result result = new HttpUrlConnService().call(request);
 * int status = result.getHttpStatusCode();
 * String body = result.getContent();
 * }</pre>
 */
public class HttpUrlConnService {

    private static final Logger log = LoggerFactory.getLogger(HttpUrlConnService.class);

    private static final String DEFAULT_ENCODING = "UTF-8";
    private static final String DEFAULT_TLS_PROTOCOL = "TLSv1.2";
    private static final int MIN_TIMEOUT_MS = 1_000;
    private static final int DEFAULT_TIMEOUT_MS = 60_000;
    private static final String CERT_TYPE = "X.509";
    private static final String HEADER_COOKIE = "Cookie";
    private static final String HEADER_SET_COOKIE = "Set-Cookie";
    private static final String HEADER_CONTENT_TYPE = "Content-Type";
    private static final String DEFAULT_FORM_CONTENT_TYPE = "application/x-www-form-urlencoded";
    private static final String COOKIE_SEPARATOR = "; ";

    private final java.net.http.HttpClient httpClient;
    private final int timeOut;
    private final String encoding;
    private final Charset charset;

    /**
     * 기본 설정({@value #DEFAULT_TIMEOUT_MS}ms 타임아웃, {@value #DEFAULT_ENCODING} 인코딩)으로 새 인스턴스를 생성한다.
     */
    public HttpUrlConnService() {
        this(DEFAULT_TIMEOUT_MS, DEFAULT_ENCODING);
    }

    /**
     * 지정한 타임아웃으로 새 인스턴스를 생성한다. 1000ms 미만은 {@value #MIN_TIMEOUT_MS}ms로 보정된다.
     *
     * @param timeOut 연결/읽기 타임아웃 (밀리초). {@value #MIN_TIMEOUT_MS}ms 이상 권장.
     */
    public HttpUrlConnService(int timeOut) {
        this(timeOut, DEFAULT_ENCODING);
    }

    /**
     * 타임아웃과 인코딩을 지정하여 새 인스턴스를 생성한다.
     *
     * @param timeOut 연결/읽기 타임아웃 (밀리초). {@value #MIN_TIMEOUT_MS}ms 미만이면 {@value #MIN_TIMEOUT_MS}ms로 보정.
     * @param encoding 요청/응답 바이트 인코딩. {@code null} 또는 공백이면 {@value #DEFAULT_ENCODING} 사용.
     */
    public HttpUrlConnService(int timeOut, String encoding) {
        this.timeOut = Math.max(timeOut, MIN_TIMEOUT_MS);
        this.encoding = (encoding == null || encoding.isBlank()) ? DEFAULT_ENCODING : encoding;
        this.charset = Charset.forName(this.encoding);
        this.httpClient = java.net.http.HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(this.timeOut))
                .version(java.net.http.HttpClient.Version.HTTP_2)
                .build();
    }

    /**
     * @return 현재 인스턴스의 문자 인코딩 (예: {@code "UTF-8"}).
     */
    public String getEncoding() {
        return encoding;
    }

    /**
     * @return 연결/읽기 타임아웃 (밀리초). 실제 적용된 값이며 생성자에서 보정되었을 수 있다.
     */
    public int getTimeOut() {
        return timeOut;
    }

    /**
     * Build an {@link java.net.http.HttpRequest} from the user-facing {@link ClientRequest}.
     */
    private java.net.http.HttpRequest buildHttpRequest(ClientRequest request) {
        java.net.http.HttpRequest.Builder builder = java.net.http.HttpRequest.newBuilder()
                .uri(URI.create(request.getUrl()))
                .timeout(Duration.ofMillis(timeOut));

        if (request.getHeaderMap() != null && !request.getHeaderMap().isEmpty()) {
            for (Map.Entry<String, String> entry : request.getHeaderMap().entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    builder.header(entry.getKey(), entry.getValue());
                }
            }
        }

        if (request.getCookieMap() != null && !request.getCookieMap().isEmpty()) {
            builder.header(HEADER_COOKIE, buildCookieString(request.getCookieMap()));
        }

        String content = request.getContent() != null ? request.getContent() : buildParamString(request.getParamMap());

        String method =
                request.getMethod() == null ? "GET" : request.getMethod().toUpperCase();
        if (content != null) {
            String contentType =
                    request.getContentType() != null ? request.getContentType() : DEFAULT_FORM_CONTENT_TYPE;
            builder.header(HEADER_CONTENT_TYPE, contentType);
            builder.method(method, java.net.http.HttpRequest.BodyPublishers.ofString(content, charset));
        } else {
            builder.method(method, java.net.http.HttpRequest.BodyPublishers.noBody());
        }

        return builder.build();
    }

    /**
     * Build a cookie header value from a key/value map.
     */
    protected String buildCookieString(Map<String, String> cookieMap) {
        if (cookieMap == null || cookieMap.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        boolean isFirst = true;
        for (Map.Entry<String, String> entry : cookieMap.entrySet()) {
            if (!isFirst) {
                sb.append(COOKIE_SEPARATOR);
            }
            sb.append(entry.getKey()).append('=').append(entry.getValue().trim());
            isFirst = false;
        }
        return sb.toString();
    }

    /**
     * Build a URL-encoded form body from a parameter map.
     */
    protected String buildParamString(Map<String, String> paramMap) {
        if (paramMap == null || paramMap.isEmpty()) {
            return null;
        }
        StringBuilder postData = new StringBuilder();
        for (Map.Entry<String, String> param : paramMap.entrySet()) {
            if (param.getKey() == null || param.getValue() == null) {
                continue;
            }
            if (postData.length() != 0) {
                postData.append('&');
            }
            postData.append(URLEncoder.encode(param.getKey(), charset));
            postData.append('=');
            postData.append(URLEncoder.encode(param.getValue(), charset));
        }
        return postData.length() == 0 ? null : postData.toString();
    }

    /**
     * Build a {@link SSLContext} from a self-signed certificate file. Package-private so tests can verify
     * SSL setup without going through the public construction API.
     */
    SSLContext buildSelfSignedContext(String protocol, String certFilePath, List<String> hostList)
            throws CertificateException, NoSuchAlgorithmException, KeyManagementException,
                    java.io.FileNotFoundException, IOException, KeyStoreException {
        if (protocol == null || certFilePath == null) {
            return null;
        }

        CertificateFactory cf = CertificateFactory.getInstance(CERT_TYPE);
        X509Certificate cert;
        try (java.io.InputStream certIn = new java.io.FileInputStream(certFilePath)) {
            cert = (X509Certificate) cf.generateCertificate(certIn);
        }

        KeyStore trustStore = KeyStore.getInstance(KeyStore.getDefaultType());
        trustStore.load(null, null);
        trustStore.setCertificateEntry("ca", cert);

        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(trustStore);

        SSLContext sc = SSLContext.getInstance(protocol);
        sc.init(null, tmf.getTrustManagers(), null);
        return sc;
    }

    /**
     * Public entry point for HTTP calls.
     */
    public Result call(ClientRequest request) throws IOException {
        if (request == null) {
            throw new IllegalArgumentException("request must not be null");
        }
        java.net.http.HttpRequest httpRequest;
        try {
            httpRequest = buildHttpRequest(request);
        } catch (IllegalArgumentException e) {
            throw new IOException("Invalid request URI: " + request.getUrl(), e);
        }

        try {
            java.net.http.HttpResponse<String> response =
                    httpClient.send(httpRequest, java.net.http.HttpResponse.BodyHandlers.ofString(charset));
            List<String> setCookies = response.headers().allValues(HEADER_SET_COOKIE);
            return new Result(
                    response.statusCode(), response.body(), response.headers().map(), setCookies);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("HTTP call interrupted", e);
        }
    }

    /**
     * HTTP 호출 결과의 불변 표현. status code, 응답 본문, 응답 헤더, Set-Cookie 목록, 그리고 호출자 정의
     * {@code data} 필드를 담는다. {@code headerMap}과 {@code cookies}는 compact constructor에서
     * {@link Map#copyOf} / {@link List#copyOf}로 방어적 복사되어 외부 변조에 대해 불변이다.
     *
     * @param httpStatusCode HTTP status code (예: 200, 404, 500).
     * @param content 응답 본문 (UTF-8 등 인코딩 적용된 문자열).
     * @param headerMap 응답 헤더. 키는 헤더 이름, 값은 동일 헤더의 다중 값 목록.
     * @param cookies 응답 {@code Set-Cookie} 헤더 값 목록 (보존 순서 유지).
     * @param data 호출자 정의 임의 데이터. {@code null} 가능.
     */
    public record Result(
            int httpStatusCode,
            String content,
            Map<String, List<String>> headerMap,
            List<String> cookies,
            Object data) {

        /**
         * 방어적 복사 compact constructor. {@code headerMap}/{@code cookies}가 {@code null}이면 빈 immutable
         * 컬렉션으로 치환하고, 그 외에는 {@link Map#copyOf} / {@link List#copyOf}로 immutable 사본을 보관한다.
         */
        public Result {
            headerMap = headerMap == null ? Map.of() : Map.copyOf(headerMap);
            cookies = cookies == null ? List.of() : List.copyOf(cookies);
        }

        /**
         * 기존 4-인자 호출자와의 하위 호환을 위한 생성자. {@code data}는 {@code null}로 초기화된다.
         */
        public Result(int httpStatusCode, String content, Map<String, List<String>> headerMap, List<String> cookies) {
            this(httpStatusCode, content, headerMap, cookies, null);
        }

        /**
         * status code와 본문만 전달하는 레거시 호출자용 생성자. 헤더·쿠키는 빈 컬렉션으로 초기화된다.
         */
        public Result(int httpStatusCode, String content) {
            this(httpStatusCode, content, Map.of(), List.of(), null);
        }

        /**
         * 본문만 전달하는 가장 단순한 레거시 호출자용 생성자. status code는 {@code 200}으로 고정.
         */
        public Result(String result) {
            this(200, result, Map.of(), List.of(), null);
        }

        /**
         * @return 호출자가 임의로 부착한 데이터. 부착하지 않았다면 {@code null}.
         */
        public Object getData() {
            return data;
        }

        /**
         * {@code data} 필드만 교체한 새 {@link Result}를 반환한다. 원본은 변경되지 않는다(불변).
         *
         * @param newData 새로 저장할 임의 데이터. {@code null} 가능.
         * @return 새 인스턴스.
         */
        public Result withData(Object newData) {
            return new Result(httpStatusCode, content, headerMap, cookies, newData);
        }

        /**
         * {@code content}만 교체한 새 {@link Result}를 반환한다. 원본은 변경되지 않는다(불변).
         * 기존 가변 {@code changeContent(String)}의 대체로, 암호화/복호화 후 응답 본문을 가공할 때 사용한다.
         *
         * @param newContent 새 응답 본문.
         * @return 새 인스턴스.
         */
        public Result withContent(String newContent) {
            return new Result(httpStatusCode, newContent, headerMap, cookies, data);
        }

        /**
         * @return 응답 본문.
         */
        public String getContent() {
            return content;
        }

        /**
         * @return HTTP status code.
         */
        public int getHttpStatusCode() {
            return httpStatusCode;
        }

        /**
         * @return 응답 {@code Set-Cookie} 헤더 값 목록. 없으면 빈 리스트.
         */
        public List<String> getCookies() {
            return cookies;
        }

        /**
         * 지정한 이름의 헤더 중 첫 번째 값을 반환한다.
         *
         * @param name 헤더 이름 (대소문자 구분).
         * @return 첫 번째 값. 없으면 {@code null}.
         */
        public String getFirstHeader(String name) {
            List<String> list = headerMap.get(name);
            if (list == null || list.isEmpty()) {
                return null;
            }
            return list.get(0);
        }

        /**
         * 지정한 이름의 헤더 중 마지막 값을 반환한다.
         *
         * @param name 헤더 이름 (대소문자 구분).
         * @return 마지막 값. 없으면 {@code null}.
         */
        public String getLastHeader(String name) {
            List<String> list = headerMap.get(name);
            if (list == null || list.isEmpty()) {
                return null;
            }
            return list.get(list.size() - 1);
        }

        /**
         * 지정한 이름의 모든 헤더 값을 반환한다.
         *
         * @param name 헤더 이름 (대소문자 구분).
         * @return 동일 이름의 모든 값. 없으면 빈 immutable 리스트.
         */
        public List<String> getHeaders(String name) {
            return headerMap.getOrDefault(name, List.of());
        }

        /**
         * @return 전체 응답 헤더의 immutable 맵(키: 헤더 이름, 값: 다중 값 리스트).
         */
        public Map<String, List<String>> getHeaderMap() {
            return headerMap;
        }
    }

    // --- Optional dev-only insecure helpers ------------------------------------
    // The following methods are guarded by a Gradle property (see build.gradle).
    // In production builds they are excluded by source filtering.

    /**
     * 신뢰할 호스트 화이트리스트 기반 {@link HostnameVerifier}를 생성한다. self-signed 인증서 + 화이트리스트
     * 조합으로 내부 시스템 호출 시 사용한다.
     *
     * <p><b>dev 전용.</b> 운영 환경에서는 사용 금지.
     *
     * @param hostList 신뢰할 호스��명 목록.
     * @return 화이트리스트 기반 verifier.
     */
    static HostnameVerifier trustedHostsVerifier(List<String> hostList) {
        return (hostname, session) -> hostList != null && hostList.contains(hostname);
    }

    /**
     * 모든 X.509 인증서를 신뢰하는 {@link X509TrustManager}를 반환한다. dev/local 환경에서 self-signed
     * 서버에 연결할 때만 사용할 것.
     *
     * <p><b>절대 운�� 빌드에 포함되면 안 된다.</b> 빌드 시 Gradle 프로퍼티 {@code -PallowInsecure}���
     * {@link #buildTrustAllContext()} 진입이 제어된다. {@link #trustAllManager()} 자체는 항상
     * 컴파일되지만, 호출 경로는 dev 빌드에서만 안전하게 노출된다.
     *
     * @return trust-all X509TrustManager.
     */
    static X509TrustManager trustAllManager() {
        return new X509TrustManager() {
            @Override
            public java.security.cert.X509Certificate[] getAcceptedIssuers() {
                return new java.security.cert.X509Certificate[0];
            }

            @Override
            public void checkClientTrusted(java.security.cert.X509Certificate[] certs, String authType) {
                // dev-only: trust all
            }

            @Override
            public void checkServerTrusted(java.security.cert.X509Certificate[] certs, String authType) {
                // dev-only: trust all
            }
        };
    }

    /**
     * 모든 서버 인증서를 신뢰하는 {@link SSLContext}를 생성한다. dev/local 환경에서 self-signed 인증서를
     * 사용하는 서버에 연결할 때 사용한다.
     *
     * <p><b>사용 예 (dev 빌드, {@code -PallowInsecure} 지정 시):</b>
     * <pre>{@code
     * SSLContext sc = HttpUrlConnService.buildTrustAllContext();
     * // HttpClient.builder()에 주입
     * HttpClient client = HttpClient.newBuilder()
     *         .sslContext(sc)
     *         .sslParameters(new SSLParameters() {{
     *             setEndpointIdentificationAlgorithm(null);  // 호스트명 검증 비활성화
     *         }})
     *         .build();
     * }</pre>
     *
     * <p><b>경고:</b> 이 컨텍스트는 모든 인���서를 신뢰하므로 MITM 공격에 무방비다. 운영 빌드에서 호출되지
     * 않도록 Gradle {@code -PallowInsecure} 가드와 dev 프로파일 ��리를 사용한다.
     *
     * <p>현재 빌드에서 이 메서드가 컴파일/링크되더라도, {@link #isInsecureAllowed()}가 {@code false}를
     * 반환하면 호출자가 사용하지 않는 것이 안전하다. 빌드 시스템은 본 메서드를 dev 빌드에서만 포함하���록
     * 선택적으로 소스 필터링할 수 있다.
     *
     * @return trust-all SSLContext.
     * @throws NoSuchAlgorithmException {@value #DEFAULT_TLS_PROTOCOL} 알고리즘을 사용할 수 없을 때.
     * @throws KeyManagementException SSL 컨텍스트 초기화 실패 시.
     */
    static SSLContext buildTrustAllContext() throws NoSuchAlgorithmException, KeyManagementException {
        SSLContext sc = SSLContext.getInstance(DEFAULT_TLS_PROTOCOL);
        sc.init(null, new TrustManager[] {trustAllManager()}, new java.security.SecureRandom());
        return sc;
    }

    /**
     * dev 빌드 활성화 여부. 시스템 프로퍼티 {@code com.nowone.cm.web.http.client.allowInsecure} 또는
     * 환경변수 {@code NOW_CM_HTTP_ALLOW_INSECURE}로 제어된다.
     *
     * <p>기본값은 {@code false} (운영 안전). dev/local에서�� {@code -Dcom.nowone.cm.web.http.client.allowInsecure=true}
     * 로 ���성화한다.
     *
     * @return {@code true}이면 trust-all SSL 경로 활성화.
     */
    public boolean isInsecureAllowed() {
        return Boolean.getBoolean("com.nowone.cm.web.http.client.allowInsecure")
                || "true".equalsIgnoreCase(System.getenv("NOW_CM_HTTP_ALLOW_INSECURE"));
    }

    /**
     * dev 빌드에서 trust-all SSL을 사용하는 {@link java.net.http.HttpClient} 인스턴스를 생성하는 진입점.
     *
     * <p><b>사용 예 (dev 전용, {@code -PallowInsecure} 지정 시):</b>
     * <pre>{@code
     * HttpUrlConnService svc = new HttpUrlConnService();
     * if (svc.isInsecureAllowed()) {
     *     // dev-only: self-signed 서버에 연결
     *     HttpClient insecure = DevInsecureHttpClientFactory.create(5_000);
     *     HttpRequest req = HttpRequest.newBuilder()
     *             .uri(URI.create("https://localhost:8443/api"))
     *             .build();
     *     HttpResponse<String> resp = insecure.send(req, HttpResponse.BodyHandlers.ofString());
     * } else {
     *     throw new IllegalStateException("Insecure client is not allowed in production");
     * }
     * }</pre>
     *
     * <p><b>중요:</b> 실제 trust-all SSL 인스턴스 생성은 {@code src/devOnly/java/} 소스셋의
     * {@link DevInsecureHttpClientFactory}에 위임한다. 본 클래스는 운영 빌드에서 main JAR에 포함되지만
     * {@code DevInsecureHttpClientFactory}는 dev 빌드에서만 컴파일되므로 운영 JAR에는 포함되지 않는다.
     * 따라서 운영 빌드에서 본 메서드의 호출 경로(테스트/dev 스크립트 등)가 활성화되지 않도록 주의.
     *
     * <p>운영 빌드 호출자 검증을 위해 본 메서드는 {@link UnsupportedOperationException}을 던지도록
     * 구현되어 있으며, dev 빌드에서만 {@code src/devOnly/java/}의 dev 클래스에서 호출되도록 의도되었다.
     *
     * @param timeOutMillis 연결 타임아웃 (밀리초). 미사용 (dev 빌드에서 dev factory가 처리).
     * @return 항상 예외 발생. dev 빌드에서는 {@code DevInsecureHttpClientFactory.create(int)}를 직접 호출.
     * @deprecated 운영 빌드 호환을 위해 보존. dev 빌드에서는 {@link DevInsecureHttpClientFactory#create(int)} 직접 호출.
     * @throws UnsupportedOperationException 항상.
     */
    @Deprecated
    public static java.net.http.HttpClient newInsecureClient(int timeOutMillis) {
        throw new UnsupportedOperationException("newInsecureClient(int) is reserved for documentation. "
                + "Use DevInsecureHttpClientFactory.create(int) in dev builds instead. "
                + "This class is not present in production builds.");
    }
}
