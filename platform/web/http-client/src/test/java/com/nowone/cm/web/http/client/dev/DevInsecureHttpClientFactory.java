package com.nowone.cm.web.http.client.dev;

import java.security.KeyManagementException;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * dev/local 환경에서 trust-all SSL을 사용하는 {@link java.net.http.HttpClient} 인스턴스를 생성하는
 * <b>dev 전용</b> 팩토리.
 *
 * <p>본 클래스는 {@code src/devOnly/java/} 소스 디렉토리에 위치하며, 운영 빌드에서는 Gradle 소스셋 설정으로
 * <b>컴파일되지 않는다</b>. 따라서 운영 빌드의 산출 JAR에 포함되지 않아 안전하다.
 *
 * <h2>Gradle 설정 (운영 빌드 차단)</h2>
 * <pre>{@code
 * // build.gradle (subprojects)
 * sourceSets {
 *     main { java.srcDirs = ['src/main/java'] }
 *     dev {
 *         java.srcDirs = ['src/dev/java']
 *         compileClasspath += sourceSets.main.output + sourceSets.test.output
 *     }
 * }
 *
 * // dev 클래스(dev-only)는 main JAR에 포함되지 않는다.
 * // 운영 배포는 main sourceSet만 컴파일하면 된다.
 * }</pre>
 *
 * <h2>사용 예 (dev 빌드, {@code -PallowInsecure} 지정 시)</h2>
 * <pre>{@code
 * HttpUrlConnService svc = new HttpUrlConnService();
 * if (svc.isInsecureAllowed()) {
 *     // dev-only: self-signed 서버에 연결
 *     HttpClient insecure = DevInsecureHttpClientFactory.create(5_000);
 *     HttpRequest req = HttpRequest.newBuilder()
 *             .uri(URI.create("https://localhost:8443/api"))
 *             .build();
 *     HttpResponse<String> resp = insecure.send(req, HttpResponse.BodyHandlers.ofString());
 * }
 * }</pre>
 *
 * <h2>보안 경고</h2>
 * <ul>
 *   <li>본 클래스는 모든 서버 인증서를 신뢰한다. MITM 공격에 무방비.</li>
 *   <li>local 개발, self-signed 인증서 테스트, 내부 시스템 통합 테스트 외에는 사용 금지.</li>
 *   <li>운영 빌드에서는 {@code src/devOnly/java/}가 컴파일되지 않으므로 본 클래스 참조 코드는 빌드 실패.</li>
 * </ul>
 *
 * @see HttpUrlConnService#isInsecureAllowed()
 */
public final class DevInsecureHttpClientFactory {

    private static final Logger log = LoggerFactory.getLogger(DevInsecureHttpClientFactory.class);

    private static final String DEFAULT_TLS_PROTOCOL = "TLSv1.2";

    private DevInsecureHttpClientFactory() {
        // utility class
    }

    /**
     * trust-all SSL을 사용하는 {@link java.net.http.HttpClient} 인스턴스를 생성한다.
     *
     * @param timeOutMillis 연결 타임아웃 (밀리초). 1000 미만은 1000으로 보정.
     * @return trust-all SSL이 적용된 새 클라이언트.
     * @throws NoSuchAlgorithmException {@value #DEFAULT_TLS_PROTOCOL} 부재.
     * @throws KeyManagementException SSL 컨텍스트 초기화 실패.
     */
    public static java.net.http.HttpClient create(int timeOutMillis)
            throws NoSuchAlgorithmException, KeyManagementException {
        log.warn("Creating INSECURE HttpClient (trust-all SSL). Do NOT use in production. "
                + "This code path is only available in dev builds (-PallowInsecure).");

        SSLContext sc = SSLContext.getInstance(DEFAULT_TLS_PROTOCOL);
        sc.init(null, new TrustManager[] {trustAllManager()}, new java.security.SecureRandom());

        SSLParameters params = new SSLParameters();
        params.setEndpointIdentificationAlgorithm(null);

        int safeTimeout = Math.max(timeOutMillis, 1_000);

        return java.net.http.HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(safeTimeout))
                .sslContext(sc)
                .sslParameters(params)
                .build();
    }

    /**
     * 모든 X.509 인증서를 신뢰하는 TrustManager. dev/test 전용.
     */
    private static X509TrustManager trustAllManager() {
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
}
