package com.nowone.cms.service.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.util.CmsWebhookSignature;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/** 외부 I/O 없이 endpoint 입력·구독·전이·전달 헤더 계약과 오류 코드를 검증한다. */
class CmsWebhookGuardTest {

    /** HTTPS만 허용하며 필수값 누락은 형식 오류와 구분한다. */
    @Test
    void endpointRequiredAndScheme() {
        CmsWebhookGuard.validateName("endpoint");
        CmsWebhookGuard.validateUrl("https://example.com/hook");
        error(CmErrorCode.DATA_VALIDATE_ERROR, () -> CmsWebhookGuard.validateUrl("http://example.com"));
        error(CmErrorCode.DATA_VALIDATE_ERROR, () -> CmsWebhookGuard.validateUrl("ftp://example.com"));
        for (String missing : new String[] {null, "", "  "}) {
            error(CmErrorCode.REQUIRED_ERROR, () -> CmsWebhookGuard.validateName(missing));
            error(CmErrorCode.REQUIRED_ERROR, () -> CmsWebhookGuard.validateUrl(missing));
        }
    }

    /** DBML 길이 경계는 허용하고 초과값은 정규화 전에도 거부한다. */
    @Test
    void lengthLimits() {
        CmsWebhookGuard.validateName("a".repeat(100));
        CmsWebhookGuard.validateUrl("https://example.com/" + "a".repeat(480));
        CmsWebhookGuard.validateSecret("s".repeat(256));
        CmsWebhookGuard.validateSecret(null);
        error(CmErrorCode.DATA_VALIDATE_ERROR, () -> CmsWebhookGuard.validateName("a".repeat(101)));
        error(
                CmErrorCode.DATA_VALIDATE_ERROR,
                () -> CmsWebhookGuard.validateUrl("https://example.com/" + "a".repeat(501)));
        error(CmErrorCode.DATA_VALIDATE_ERROR, () -> CmsWebhookGuard.validateSecret("s".repeat(257)));
        error(CmErrorCode.DATA_VALIDATE_ERROR, () -> CmsWebhookGuard.normalizeEventTypes(" ".repeat(501)));
    }

    /** timeout 경계와 기본값, 재시도 기본값 및 음수 거부를 검증한다. */
    @Test
    void timeoutAndRetry() {
        assertEquals(30000, CmsWebhookGuard.normalizeTimeoutMs(null));
        assertEquals(1000, CmsWebhookGuard.normalizeTimeoutMs(1000));
        assertEquals(600000, CmsWebhookGuard.normalizeTimeoutMs(600000));
        error(CmErrorCode.DATA_VALIDATE_ERROR, () -> CmsWebhookGuard.normalizeTimeoutMs(999));
        error(CmErrorCode.DATA_VALIDATE_ERROR, () -> CmsWebhookGuard.normalizeTimeoutMs(600001));
        assertEquals(3, CmsWebhookGuard.normalizeRetryCount(null));
        assertEquals(0, CmsWebhookGuard.normalizeRetryCount(0));
        assertEquals(7, CmsWebhookGuard.normalizeRetryCount(7));
        error(CmErrorCode.DATA_VALIDATE_ERROR, () -> CmsWebhookGuard.normalizeRetryCount(-1));
    }

    /** 대소문자·공백을 정규화하되 최초 등장 순서를 유지한다. 빈 입력은 전체 구독이다. */
    @Test
    void subscriptions() {
        assertEquals(
                "CONTENT_UPDATED,CONTENT_CREATED",
                CmsWebhookGuard.normalizeEventTypes(" content_updated,CONTENT_CREATED, Content_Updated "));
        for (String empty : new String[] {null, "", "  "}) {
            assertEquals("", CmsWebhookGuard.normalizeEventTypes(empty));
        }
        error(CmErrorCode.DATA_VALIDATE_ERROR, () -> CmsWebhookGuard.normalizeEventTypes("UNKNOWN"));
        error(CmErrorCode.DATA_VALIDATE_ERROR, () -> CmsWebhookGuard.normalizeEventTypes("CONTENT_CREATED,"));
    }

    /** 모든 상태 조합을 SSOT 맵과 대조하여 우회 및 자기 전이를 차단한다. */
    @Test
    void transitions() {
        for (String from : CmsConst.WebhookEventStatus.ALLOWED_TRANSITIONS.keySet()) {
            CmsWebhookGuard.validateStatus(from);
            for (String to : CmsConst.WebhookEventStatus.ALLOWED_TRANSITIONS.keySet()) {
                if (CmsConst.WebhookEventStatus.isAllowedTransition(from, to)) {
                    CmsWebhookGuard.validateTransition(from, to);
                } else {
                    error(CmErrorCode.INVALID_STATUS, () -> CmsWebhookGuard.validateTransition(from, to));
                }
            }
        }
        error(CmErrorCode.INVALID_STATUS, () -> CmsWebhookGuard.validateStatus(null));
        error(CmErrorCode.INVALID_STATUS, () -> CmsWebhookGuard.validateStatus("unknown"));
        error(CmErrorCode.INVALID_STATUS, () -> CmsWebhookGuard.validateTransition(null, "PENDING"));
    }

    /** 본문 null·경계값은 유지하고 초과값만 8192자로 제한한다. */
    @Test
    void responseTruncation() {
        assertNull(CmsWebhookGuard.truncateResponseBody(null));
        assertEquals("", CmsWebhookGuard.truncateResponseBody(""));
        String boundary = "a".repeat(8192);
        assertEquals(boundary, CmsWebhookGuard.truncateResponseBody(boundary));
        assertEquals(boundary, CmsWebhookGuard.truncateResponseBody(boundary + "extra"));
    }

    /** 서명은 기존 HMAC 유틸에 위임하고 나머지 헤더는 전달 입력 그대로 구성한다. */
    @Test
    void signedHeaders() {
        Map<String, String> headers = CmsWebhookGuard.buildHeaders("secret", "123", "event", "body");
        assertEquals(4, headers.size());
        assertEquals(CmsWebhookSignature.sign("secret", "123", "body"), headers.get("X-Cms-Signature"));
        assertEquals("123", headers.get("X-Cms-Timestamp"));
        assertEquals("event", headers.get("X-Cms-Event-Id"));
        assertEquals("event", headers.get("Idempotency-Key"));
    }

    /** secret 미설정에도 식별 헤더는 남기되 서명 헤더는 절대 포함하지 않는다. */
    @Test
    void unsignedHeaders() {
        for (String secret : new String[] {null, "", "  "}) {
            Map<String, String> headers = CmsWebhookGuard.buildHeaders(secret, "123", "event", "body");
            assertEquals(3, headers.size());
            assertFalse(headers.containsKey("X-Cms-Signature"));
        }
    }

    /** 공통 예외의 오류 ID까지 확인하여 단순 예외 발생만으로 통과하지 않도록 한다. */
    private void error(CmErrorCode code, Executable action) {
        CmException exception = assertThrows(CmException.class, action);
        assertEquals(code.getErrorId(), exception.getErrorId());
    }
}
