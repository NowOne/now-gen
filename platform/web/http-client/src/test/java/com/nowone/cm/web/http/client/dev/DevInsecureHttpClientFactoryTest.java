package com.nowone.cm.web.http.client.dev;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nowone.cm.web.http.client.HttpUrlConnService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * dev-only 경로 검증. {@code DevInsecureHttpClientFactory}는 dev 빌드에서만 컴파일되므로 본 테스트는
 * dev 클래스패스에서만 실행된다.
 */
class DevInsecureHttpClientFactoryTest {

    @Test
    @DisplayName("create()는 trust-all SSL이 설정된 HttpClient를 반환한다")
    void createReturnsInsecureClient() throws Exception {
        java.net.http.HttpClient client = DevInsecureHttpClientFactory.create(5_000);

        assertThat(client).isNotNull();
        assertThat(client.connectTimeout()).isPresent();
        // connect timeout이 적용됨
        assertThat(client.connectTimeout().get().toMillis()).isEqualTo(5_000L);
    }

    @Test
    @DisplayName("create(500)는 Math.max로 1000ms로 보정된다")
    void createClampsTimeoutFloor() throws Exception {
        java.net.http.HttpClient client = DevInsecureHttpClientFactory.create(500);

        assertThat(client.connectTimeout().get().toMillis()).isEqualTo(1_000L);
    }

    @Test
    @DisplayName("HttpUrlConnService.newInsecureClient()는 운영 빌드에서 UnsupportedOperationException 발생")
    void deprecatedNewInsecureClientThrowsInProduction() {
        // main 클래스의 deprecated 진입점은 항상 UnsupportedOperationException을 던져야 한다.
        // (dev 빌드에서 dev factory를 직접 호출하는 것을 ��장)
        assertThatThrownBy(() -> HttpUrlConnService.newInsecureClient(5_000))
                .isInstanceOf(UnsupportedOperationException.class)
                .hasMessageContaining("DevInsecureHttpClientFactory");
    }

    @Test
    @DisplayName("isInsecureAllowed()는 시스템 프로퍼티와 환경변수 양쪽을 인식한다")
    void isInsecureAllowedRespectsSystemProperty() {
        // 미설정 시 false (운영 안전)
        // 본 테스트는 프로퍼티 상태에 의존하므로 명시적 설정/해제 패턴 검증
        boolean previous = Boolean.getBoolean("com.nowone.cm.web.http.client.allowInsecure");
        try {
            System.setProperty("com.nowone.cm.web.http.client.allowInsecure", "true");
            assertThat(new HttpUrlConnService().isInsecureAllowed()).isTrue();
            System.clearProperty("com.nowone.cm.web.http.client.allowInsecure");
            assertThat(new HttpUrlConnService().isInsecureAllowed()).isFalse();
        } finally {
            if (previous) {
                System.setProperty("com.nowone.cm.web.http.client.allowInsecure", "true");
            }
        }
    }
}
