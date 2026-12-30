package com.nowone.cm.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

/**
 * 문자열 인지 이진파일 인지 구분
 */
public final class TextDetectorUtil {

    private static final int SAMPLE_SIZE = 16 * 1024;

    private static final double CONTROL_CHAR_LIMIT = 0.01;

    private static final double UTF16_NULL_RATIO = 0.30;

    private static final Charset MS949 = Charset.forName("MS949");

    private TextDetectorUtil() {}

    public static Result detect(InputStream input) throws IOException {
        if (input == null) return Result.unknown();

        return detect(input.readNBytes(SAMPLE_SIZE));
    }

    public static Result detect(byte[] sample) {
        if (sample == null) return Result.unknown();

        if (sample.length == 0) {
            return Result.text(StandardCharsets.UTF_8, false, true);
        }

        /*
         * 1. BOM 검사
         */
        Result bomResult = detectBom(sample);

        if (bomResult != null) return bomResult;

        /*
         * 2. 명확한 Binary Signature
         */
        if (hasBinarySignature(sample)) {
            return Result.binary();
        }

        /*
         * 3. BOM 없는 UTF-8
         */
        if (canDecode(sample, StandardCharsets.UTF_8)) {
            if (looksLikeText(sample, StandardCharsets.UTF_8)) {
                return Result.text(StandardCharsets.UTF_8, false, true);
            }

            return Result.binary();
        }

        /*
         * 4. BOM 없는 UTF-16
         */
        Charset utf16 = detectUtf16WithoutBom(sample);

        if (utf16 != null) {
            if (looksLikeText(evenLength(sample), utf16)) {
                return Result.text(utf16, false, false);
            }

            return Result.binary();
        }

        /*
         * UTF-16이 아닌 상태에서 NUL이 있으면
         * binary일 가능성이 높다.
         */
        if (hasNullByte(sample)) {
            return Result.binary();
        }

        /*
         * 5. MS949
         *
         * EUC-KR은 MS949가 대부분 포함하므로
         * 별도 판별하지 않는다.
         */
        if (canDecode(sample, MS949)) {
            if (looksLikeText(sample, MS949)) {
                return Result.text(MS949, false, false);
            }

            return Result.binary();
        }

        /*
         * 6. 판별 불가
         */
        return Result.unknown();
    }

    private static Result detectBom(byte[] data) {
        if (hasUtf8Bom(data)) {
            return detectBomText(data, StandardCharsets.UTF_8, 3);
        }

        if (hasUtf16LeBom(data)) {
            return detectBomText(data, StandardCharsets.UTF_16LE, 2);
        }

        if (hasUtf16BeBom(data)) {
            return detectBomText(data, StandardCharsets.UTF_16BE, 2);
        }

        return null;
    }

    private static Result detectBomText(byte[] data, Charset charset, int bomLength) {

        if (data.length == bomLength) {
            return Result.text(charset, true, true);
        }

        byte[] content = new byte[data.length - bomLength];

        System.arraycopy(data, bomLength, content, 0, content.length);

        if (!canDecode(content, charset)) {
            return Result.binary();
        }

        if (!looksLikeText(content, charset)) {
            return Result.binary();
        }

        return Result.text(charset, true, true);
    }

    private static Charset detectUtf16WithoutBom(byte[] data) {
        if (data.length < 4) return null;

        int length = data.length;

        if ((length & 1) != 0) {
            length--;
        }

        int pairCount = length / 2;

        if (pairCount == 0) return null;

        int evenNull = 0;
        int oddNull = 0;

        for (int i = 0; i < length; i += 2) {
            if (data[i] == 0) evenNull++;
            if (data[i + 1] == 0) oddNull++;
        }

        double evenRatio = (double) evenNull / pairCount;

        double oddRatio = (double) oddNull / pairCount;

        byte[] candidate = evenLength(data);

        /*
         * UTF-16LE
         *
         * A -> 41 00
         */
        if (oddRatio >= UTF16_NULL_RATIO && evenRatio < 0.10 && canDecode(candidate, StandardCharsets.UTF_16LE)) {
            return StandardCharsets.UTF_16LE;
        }

        /*
         * UTF-16BE
         *
         * A -> 00 41
         */
        if (evenRatio >= UTF16_NULL_RATIO && oddRatio < 0.10 && canDecode(candidate, StandardCharsets.UTF_16BE)) {
            return StandardCharsets.UTF_16BE;
        }

        return null;
    }

    private static boolean looksLikeText(byte[] data, Charset charset) {

        String text;

        try {
            text = decodeStrict(data, charset);

        } catch (CharacterCodingException e) {
            return false;
        }

        if (text.isEmpty()) return true;

        int controlCount = 0;
        int totalCount = 0;

        for (int i = 0; i < text.length(); ) {
            int codePoint = text.codePointAt(i);

            i += Character.charCount(codePoint);

            totalCount++;

            if (isAllowedControl(codePoint)) {
                continue;
            }

            if (Character.isISOControl(codePoint)) {
                controlCount++;
            }
        }

        if (totalCount == 0) return true;

        double ratio = (double) controlCount / totalCount;

        return ratio <= CONTROL_CHAR_LIMIT;
    }

    private static boolean isAllowedControl(int codePoint) {
        return codePoint == '\n' || codePoint == '\r' || codePoint == '\t' || codePoint == '\f';
    }

    private static boolean canDecode(byte[] data, Charset charset) {

        try {
            decodeStrict(data, charset);
            return true;

        } catch (CharacterCodingException e) {
            return false;
        }
    }

    private static String decodeStrict(byte[] data, Charset charset) throws CharacterCodingException {

        CharsetDecoder decoder = charset.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);

        return decoder.decode(ByteBuffer.wrap(data)).toString();
    }

    private static byte[] evenLength(byte[] data) {
        if ((data.length & 1) == 0) {
            return data;
        }

        byte[] result = new byte[data.length - 1];

        System.arraycopy(data, 0, result, 0, result.length);

        return result;
    }

    private static boolean hasNullByte(byte[] data) {
        for (byte value : data) {
            if (value == 0) return true;
        }

        return false;
    }

    public static int getBomLength(byte[] data, Charset charset) {

        if (StandardCharsets.UTF_8.equals(charset) && hasUtf8Bom(data)) {
            return 3;
        }

        if (StandardCharsets.UTF_16LE.equals(charset) && hasUtf16LeBom(data)) {
            return 2;
        }

        if (StandardCharsets.UTF_16BE.equals(charset) && hasUtf16BeBom(data)) {
            return 2;
        }

        return 0;
    }

    private static boolean hasUtf8Bom(byte[] data) {
        return data.length >= 3 && data[0] == (byte) 0xEF && data[1] == (byte) 0xBB && data[2] == (byte) 0xBF;
    }

    private static boolean hasUtf16LeBom(byte[] data) {
        return data.length >= 2 && data[0] == (byte) 0xFF && data[1] == (byte) 0xFE;
    }

    private static boolean hasUtf16BeBom(byte[] data) {
        return data.length >= 2 && data[0] == (byte) 0xFE && data[1] == (byte) 0xFF;
    }

    private static boolean hasBinarySignature(byte[] data) {

        // PDF: %PDF-
        if (startsWith(data, 0x25, 0x50, 0x44, 0x46, 0x2D)) {
            return true;
        }

        // ZIP / DOCX / XLSX / PPTX / JAR
        if (startsWith(data, 0x50, 0x4B, 0x03, 0x04)) {
            return true;
        }

        // OLE: DOC / XLS / PPT
        if (startsWith(data, 0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1)) {
            return true;
        }

        // PNG
        if (startsWith(data, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)) {
            return true;
        }

        // JPEG
        if (startsWith(data, 0xFF, 0xD8, 0xFF)) {
            return true;
        }

        // GIF
        if (startsWith(data, 0x47, 0x49, 0x46, 0x38)) {
            return true;
        }

        // ELF
        if (startsWith(data, 0x7F, 0x45, 0x4C, 0x46)) {
            return true;
        }

        // Windows EXE
        if (startsWith(data, 0x4D, 0x5A)) {
            return true;
        }

        return false;
    }

    private static boolean startsWith(byte[] data, int... signature) {

        if (data.length < signature.length) {
            return false;
        }

        for (int i = 0; i < signature.length; i++) {
            if ((data[i] & 0xFF) != signature[i]) {
                return false;
            }
        }

        return true;
    }

    public enum Status {
        TEXT,

        BINARY,

        UNKNOWN
    }

    public record Result(Status status, Charset charset, boolean bom, boolean certain) {

        public boolean isText() {
            return status == Status.TEXT;
        }

        public boolean isBinary() {
            return status == Status.BINARY;
        }

        public boolean isUnknown() {
            return status == Status.UNKNOWN;
        }

        public String charsetName() {
            return charset == null ? null : charset.name();
        }

        public static Result text(Charset charset, boolean bom, boolean certain) {
            return new Result(Status.TEXT, charset, bom, certain);
        }

        public static Result binary() {
            return new Result(Status.BINARY, null, false, true);
        }

        public static Result unknown() {
            return new Result(Status.UNKNOWN, null, false, false);
        }
    }
}
