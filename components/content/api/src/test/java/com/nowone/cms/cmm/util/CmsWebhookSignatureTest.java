package com.nowone.cms.cmm.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** 웹훅 HMAC 계약의 형식·입력 결합·검증과 선택적 secret 정책을 고정한다. */
class CmsWebhookSignatureTest {

    /** 같은 UTF-8 입력은 항상 동일한 64자리 hex 서명을 생성한다. */
    @Test
    void signatureFormatAndDeterminism() {
        String signature = CmsWebhookSignature.sign("secret", "123", "본문");
        assertTrue(signature.matches("sha256=[0-9a-fA-F]{64}"));
        assertEquals(signature, CmsWebhookSignature.sign("secret", "123", "본문"));
        assertEquals("123.본문", CmsWebhookSignature.signingInput("123", "본문"));
    }

    /** 타임스탬프나 본문이 달라지면 서명도 바뀌어 재사용을 탐지한다. */
    @Test
    void changedInputChangesSignature() {
        String signature = CmsWebhookSignature.sign("secret", "123", "body");
        assertNotEquals(signature, CmsWebhookSignature.sign("secret", "124", "body"));
        assertNotEquals(signature, CmsWebhookSignature.sign("secret", "123", "other"));
    }

    /** 정상 서명만 검증되고 변조·누락·다른 secret은 거부된다. */
    @Test
    void verifiesOnlyMatchingSignature() {
        String signature = CmsWebhookSignature.sign("secret", "123", "body");
        assertTrue(CmsWebhookSignature.verify("secret", "123", "body", signature));
        assertFalse(CmsWebhookSignature.verify("secret", "123", "body", "sha256=bad"));
        assertFalse(CmsWebhookSignature.verify("other", "123", "body", signature));
        assertFalse(CmsWebhookSignature.verify("secret", "123", "body", null));
    }

    /** secret 미설정은 예외가 아니라 서명 없음과 검증 실패로 처리한다. */
    @Test
    void absentSecretDoesNotSign() {
        for (String secret : new String[] {null, "", " \t\n"}) {
            assertNull(CmsWebhookSignature.sign(secret, "123", "body"));
            assertFalse(CmsWebhookSignature.verify(secret, "123", "body", "sha256=bad"));
        }
    }
}
