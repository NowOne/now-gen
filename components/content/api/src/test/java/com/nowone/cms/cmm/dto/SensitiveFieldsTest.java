package com.nowone.cms.cmm.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

class SensitiveFieldsTest {
    @Test
    void issuedTokenAndWebhookSecretAreNotLogged() {
        var token = CmsPreviewToken.Issued.builder().token("test-sensitive").build();
        var input = CmsWebhook.Input.builder().webhookSecret("test-sensitive").build();
        assertEquals("test-sensitive", token.getToken());
        assertEquals("test-sensitive", input.toDTO().getWebhookSecret());
        assertFalse(token.toString().contains("test-sensitive"));
        assertFalse(input.toString().contains("test-sensitive"));
        assertFalse(input.toDTO().toString().contains("test-sensitive"));
    }
}
