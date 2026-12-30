package com.nowone.cm.util;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PushbackInputStream;
import java.io.Reader;
import java.nio.charset.Charset;

/**
 * InputStream에서 문자열로 변환
 * maxBytes는 원본 파일 byte 기준, maxChars는 디코딩된 Java 문자 수 기준
 */
public final class TextExtractorUtil {

    private static final int BUFFER_SIZE = 8192;

    public static final long DEFAULT_MAX_BYTES = 20L * 1024 * 1024;

    public static final int DEFAULT_MAX_CHARS = 20 * 1024 * 1024;

    private TextExtractorUtil() {}

    public static String extract(InputStream input, TextDetectorUtil.Result detection) throws IOException {

        return extract(input, detection, DEFAULT_MAX_BYTES, DEFAULT_MAX_CHARS);
    }

    /**
     * 텍스트 내용을 추출한다.
     *
     * maxBytes : 원본 파일의 최대 byte 수
     * maxChars : 디코딩 후 최대 character 수
     */
    public static String extract(InputStream input, TextDetectorUtil.Result detection, long maxBytes, int maxChars)
            throws IOException {

        validate(input, detection, maxBytes, maxChars);

        LimitedInputStream limitedInput = new LimitedInputStream(new BufferedInputStream(input), maxBytes);

        try (Reader reader = createReader(limitedInput, detection.charset())) {
            return read(reader, maxChars);
        }
    }

    private static Reader createReader(InputStream input, Charset charset) throws IOException {

        InputStream stream = skipBom(input, charset);

        return new BufferedReader(new InputStreamReader(stream, charset), BUFFER_SIZE);
    }

    private static String read(Reader reader, int maxChars) throws IOException {

        StringBuilder builder = new StringBuilder(Math.min(maxChars, BUFFER_SIZE));

        char[] buffer = new char[BUFFER_SIZE];

        int totalChars = 0;
        int length;

        while ((length = reader.read(buffer)) != -1) {

            /*
             * overflow 방지를 위해 덧셈 전에 검사
             */
            if (length > maxChars - totalChars) {
                throw new TooLargeException(LimitType.CHARS, maxChars);
            }

            totalChars += length;

            builder.append(buffer, 0, length);
        }

        return builder.toString();
    }

    private static InputStream skipBom(InputStream input, Charset charset) throws IOException {

        PushbackInputStream stream = new PushbackInputStream(input, 3);

        byte[] prefix = stream.readNBytes(3);

        int bomLength = TextDetectorUtil.getBomLength(prefix, charset);

        if (prefix.length > bomLength) {
            stream.unread(prefix, bomLength, prefix.length - bomLength);
        }

        return stream;
    }

    private static void validate(InputStream input, TextDetectorUtil.Result detection, long maxBytes, int maxChars) {

        if (input == null) {
            throw new IllegalArgumentException("input must not be null.");
        }

        if (detection == null) {
            throw new IllegalArgumentException("detection must not be null.");
        }

        if (!detection.isText()) {
            throw new IllegalArgumentException("File is not text.");
        }

        if (detection.charset() == null) {
            throw new IllegalArgumentException("charset must not be null.");
        }

        if (maxBytes <= 0) {
            throw new IllegalArgumentException("maxBytes must be greater than 0.");
        }

        if (maxChars <= 0) {
            throw new IllegalArgumentException("maxChars must be greater than 0.");
        }
    }

    /**
     * 원본 byte 수를 제한하는 InputStream.
     *
     * maxBytes + 1번째 byte를 읽으려고 하면
     * 예외를 발생시킨다.
     */
    private static final class LimitedInputStream extends InputStream {

        private final InputStream input;

        private final long maxBytes;

        private long count;

        private LimitedInputStream(InputStream input, long maxBytes) {
            this.input = input;
            this.maxBytes = maxBytes;
        }

        @Override
        public int read() throws IOException {

            int value = input.read();

            if (value == -1) return -1;

            checkLimit(1);

            count++;

            return value;
        }

        @Override
        public int read(byte[] buffer, int offset, int length) throws IOException {

            /*
             * 최대 허용량 + 1 byte까지만 읽으면
             * 초과 여부를 확인할 수 있다.
             */
            long remaining = maxBytes - count;

            int allowed = (int) Math.min(length, remaining + 1);

            int read = input.read(buffer, offset, allowed);

            if (read == -1) return -1;

            checkLimit(read);

            count += read;

            return read;
        }

        private void checkLimit(int read) throws TooLargeException {

            if (read > maxBytes - count) {
                throw new TooLargeException(LimitType.BYTES, maxBytes);
            }
        }

        @Override
        public void close() throws IOException {
            input.close();
        }
    }

    public enum LimitType {
        BYTES,

        CHARS
    }

    public static class TooLargeException extends IOException {

        private static final long serialVersionUID = 1L;

        private final LimitType limitType;

        private final long limit;

        public TooLargeException(LimitType limitType, long limit) {
            super("Text content exceeds " + limitType + " limit: " + limit);

            this.limitType = limitType;
            this.limit = limit;
        }

        public LimitType getLimitType() {
            return limitType;
        }

        public long getLimit() {
            return limit;
        }
    }
}
