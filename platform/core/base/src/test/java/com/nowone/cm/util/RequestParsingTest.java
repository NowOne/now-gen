package com.nowone.cm.util;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RequestParsingTest {
    @Test
    void basicSplitsOnlyTheFirstSeparatorAndBearerIgnoresCase() {
        String header = HttpHeaderUtil.toAuthorizationBasic("sample", "a:b");
        assertEquals(List.of("BASIC", "sample", "a:b"), HttpHeaderUtil.parseAuthorization(header));
        assertEquals(List.of("BEARER", "sample"), HttpHeaderUtil.parseAuthorization(" bEaReR   sample "));
        assertTrue(HttpHeaderUtil.parseAuthorization(null).isEmpty());
    }

    @Test
    void explicitDenyAndMissInAnAllowListHaveDifferentErrorCodes() {
        var rules = Map.of("192.0.2.1", " deny ", " 192.0.2.2 ", "allow");
        assertTrue(IpCheckUtil.checkIpThrow("192.0.2.2", rules));
        assertFalse(IpCheckUtil.checkIp("192.0.2.3", rules));
        assertTrue(IpCheckUtil.checkIp("192.0.2.3", Map.of("192.0.2.1", "DENY")));
        assertEquals(
                CmErrorCode.CLIENT_IP_DENIED.getErrorId(),
                assertThrows(CmException.class, () -> IpCheckUtil.checkIpThrow("192.0.2.1", rules))
                        .getErrorId());
        assertEquals(
                CmErrorCode.CLIENT_IP_NOT_ALLOWED.getErrorId(),
                assertThrows(CmException.class, () -> IpCheckUtil.checkIpThrow("192.0.2.3", rules))
                        .getErrorId());
        assertEquals(
                CmErrorCode.NULL_ERROR.getErrorId(),
                assertThrows(CmException.class, () -> IpCheckUtil.checkIpThrow(" ", rules))
                        .getErrorId());
    }
}
