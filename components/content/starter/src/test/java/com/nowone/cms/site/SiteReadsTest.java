package com.nowone.cms.site;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class SiteReadsTest {
    private final SiteReads<String> reads = new SiteReads<>();
    private final SiteReads.Key key =
            new SiteReads.Key("corp", "https://example.org", "/site", "news", null, 1, 12, null);

    /** 발행 도중 도착한 두 요청은 아직 시작하지 않은 다음 조회만 공유하고 중단 직후에는 새로 읽는다. */
    @Test
    void sharesOnlyPendingReads() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        Callable<String> query = () -> "version" + calls.incrementAndGet();
        Callable<String> first = reads.enqueue(key, query);
        Callable<String> next = reads.enqueue(key, query);
        Callable<String> joined = reads.enqueue(key, query);
        assertEquals("version1", first.call());
        assertEquals("version2", next.call());
        assertEquals("version2", joined.call());
        assertEquals("missing", reads.enqueue(key, () -> "missing").call());
        assertEquals(2, calls.get());
    }

    /** 같은 주소를 쓰는 다른 회사는 독립 조회하고 실패한 요청의 결과는 재사용하지 않는다. */
    @Test
    void separatesTenantsAndReleasesFailures() throws Exception {
        SiteReads.Key other = new SiteReads.Key("other", "https://example.org", "/site", "news", null, 1, 12, null);
        Callable<String> failed = reads.enqueue(key, () -> {
            throw new IOException("failure");
        });
        assertEquals("other", reads.enqueue(other, () -> "other").call());
        Callable<String> retry = reads.enqueue(key, () -> "retry");
        assertThrows(IOException.class, failed::call);
        assertEquals("retry", retry.call());
    }
}
