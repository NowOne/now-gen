package com.nowone.share.cmm.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

class SensitiveFieldsTest {
    @Test
    void keyIsPreservedInConversionButExcludedFromLogText() {
        var input = ShareServerKey.Input.builder().privateKey("test-sensitive").build();
        assertEquals("test-sensitive", input.toDTO().getPrivateKey());
        assertFalse(input.toString().contains("test-sensitive"));
        assertFalse(input.toDTO().toString().contains("test-sensitive"));
    }
}
