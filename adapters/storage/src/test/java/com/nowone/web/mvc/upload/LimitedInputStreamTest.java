package com.nowone.web.mvc.upload;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import org.junit.jupiter.api.Test;

class LimitedInputStreamTest {
    @Test
    void rangeBudgetIncludesReadsAndSkips() throws IOException {
        var source = new ByteArrayInputStream(new byte[] {1, 2, 3, 4, 5});
        try (var range = new LimitedInputStream(source, 4)) {
            assertEquals(4, range.available());
            assertEquals(1, range.read());
            assertEquals(1, range.skip(1));
            assertArrayEquals(new byte[] {3, 4}, range.readAllBytes());
            assertEquals(0, range.skip(1));
            assertEquals(-1, range.read());
            assertEquals(5, source.read());
        }
    }

    @Test
    void zeroRangeDoesNotConsumeSourceAndNegativeRangeIsInvalid() throws IOException {
        var source = new ByteArrayInputStream(new byte[] {42});
        assertThrows(IllegalArgumentException.class, () -> new LimitedInputStream(source, -1));
        try (var empty = new LimitedInputStream(source, 0)) {
            assertEquals(-1, empty.read());
            assertEquals(42, source.read());
        }
    }
}
