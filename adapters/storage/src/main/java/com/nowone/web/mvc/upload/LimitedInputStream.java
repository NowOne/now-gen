package com.nowone.web.mvc.upload;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

public class LimitedInputStream extends FilterInputStream {

    private long remaining;

    public LimitedInputStream(InputStream inputStream, long limit) {
        super(inputStream);

        if (limit < 0) {
            throw new IllegalArgumentException("limit은 0 이상이어야 합니다.");
        }

        this.remaining = limit;
    }

    @Override
    public int read() throws IOException {
        if (remaining <= 0) {
            return -1;
        }

        int value = super.read();

        if (value != -1) {
            remaining--;
        }

        return value;
    }

    @Override
    public int read(byte[] buffer, int offset, int length) throws IOException {

        if (remaining <= 0) {
            return -1;
        }

        int allowedLength = (int) Math.min(length, remaining);

        int readLength = super.read(buffer, offset, allowedLength);

        if (readLength > 0) {
            remaining -= readLength;
        }

        return readLength;
    }

    @Override
    public long skip(long byteCount) throws IOException {

        long skipped = super.skip(Math.min(byteCount, remaining));

        remaining -= skipped;

        return skipped;
    }

    @Override
    public int available() throws IOException {
        return (int) Math.min(super.available(), remaining);
    }
}
