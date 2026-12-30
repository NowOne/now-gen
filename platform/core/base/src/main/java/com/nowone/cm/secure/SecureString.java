package com.nowone.cm.secure;

import com.nowone.cm.util.ClrUtil;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Objects;

/**
 * 민감한 문자열을 평문 대신 무작위 패드와 XOR 처리된 값으로 분리하여 저장한다.
 *
 * <p>{@link #subSequence(int, int)}는 원본의 지정 범위만 별도의 보안 문자열로 복사하며, 잘못된 범위는 {@link
 * IndexOutOfBoundsException}으로 거부한다. 사용이 끝난 인스턴스는 {@link #clear()}를 호출하여 내부 배열을 초기화해야 한다.
 * 삭제 후 길이가 유지되고 값은 NUL이 된다. 삭제 후 비교는 그 NUL 문자열과 비교한 결과가 된다.
 *
 * <p>참고: <a href="https://thesecurityvault.com/heap-inspection/">Heap Inspection</a>
 */
public class SecureString implements CharSequence {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final int[] chars;
    private final int[] pad;

    /**
     * bytes utf-8만 처리
     * @param bytes
     */
    public SecureString(byte[] bytes) {
        this(StandardCharsets.UTF_8.decode(ByteBuffer.wrap(bytes)));
    }

    public SecureString(char[] array) {
        this(0, array.length, CharBuffer.wrap(array));
    }

    public SecureString(final CharSequence original) {
        this(0, original.length(), original);
    }

    /**
     * 원본 문자 시퀀스의 {@code start}(포함)부터 {@code end}(제외)까지 복사한다.
     *
     * @param start 복사를 시작할 인덱스(포함)
     * @param end 복사를 종료할 인덱스(제외)
     * @param original 복사할 원본 문자 시퀀스
     * @throws NullPointerException 원본이 {@code null}인 경우
     * @throws IndexOutOfBoundsException 범위가 원본 길이를 벗어난 경우
     */
    public SecureString(final int start, final int end, final CharSequence original) {
        Objects.requireNonNull(original, "original");
        Objects.checkFromToIndex(start, end, original.length());

        final int length = end - start;
        pad = new int[length];
        chars = new int[length];
        scramble(start, length, original);
    }

    @Override
    public char charAt(final int i) {
        return (char) (pad[i] ^ chars[i]);
    }

    @Override
    public int length() {
        return chars.length;
    }

    /**
     * 지정한 범위의 내용을 독립적인 {@code SecureString}으로 반환한다.
     *
     * @param start 부분 문자열의 시작 인덱스(포함)
     * @param end 부분 문자열의 종료 인덱스(제외)
     * @return 지정 범위로 생성한 보안 문자열
     */
    @Override
    public CharSequence subSequence(final int start, final int end) {
        return new SecureString(start, end, this);
    }

    public char[] toChars() {
        final char[] value = new char[chars.length];
        for (int i = 0; i < value.length; i++) {
            value[i] = charAt(i);
        }
        return value;
    }

    public byte[] toBytes() {
        Charset charset = StandardCharsets.UTF_8;
        char[] charsArray = toChars();

        CharBuffer charBuffer = CharBuffer.wrap(charsArray);
        ByteBuffer byteBuffer = charset.encode(charBuffer);
        byte[] dest = Arrays.copyOf(byteBuffer.array(), byteBuffer.limit());

        ClrUtil.clear(byteBuffer.array());
        ClrUtil.clear(charsArray);
        ClrUtil.clear(charBuffer.array());

        charBuffer = null;
        byteBuffer = null;

        return dest;
    }

    /**
     * 실제 문자열로 변경 toString시에는 내용이 출력 되지 않게 한다.
     */
    public String asString() {
        final char[] value = new char[chars.length];
        for (int i = 0; i < value.length; i++) {
            value[i] = charAt(i);
        }
        return new String(value);
    }

    /**
     * 내부 배열을 지운다. 삭제 후 길이가 유지되고 값은 NUL이 된다.
     * 삭제 후 비교는 그 NUL 문자열과 비교한 결과가 된다.
     */
    public void clear() {

        if (chars.length < 1) {
            return;
        }

        for (int i = 0; i < 3; i++) {
            Arrays.fill(chars, '\0');
            Arrays.fill(pad, 0);
        }
    }

    /**
     * 문자열의 내용이 보이지 않게 한다.
     * <p>
     * {@inheritDoc}
     */
    @Override
    public String toString() {
        return "Secure:XXXXX";
    }

    /**
     * 실제 문자를 메모리에 저장하지 않도록 문자를 무작위로 채웁니다.
     *
     * @param start start of the {@code CharSequence}
     * @param length length of the {@code CharSequence}
     * @param characters the {@code CharSequence} to scramble
     */
    private void scramble(final int start, final int length, final CharSequence characters) {

        if (characters.length() < 1) {
            return;
        }

        for (int i = 0; i < length; i++) {
            final char charAt = characters.charAt(start + i);
            pad[i] = SECURE_RANDOM.nextInt();
            chars[i] = pad[i] ^ charAt;
        }
    }

    /**
     * 길이를 먼저 비교한 다음 문자열 내용을 비교한다. 양쪽 모두 비어 있으면 거짓이다.
     * @param characters 비교할 문자 시퀀스
     * @return 두 문자열의 내용이 같은지 여부
     */
    public boolean isEquals(final CharSequence characters) {
        return isEquals(characters, false);
    }

    /**
     * 길이를 먼저 비교하며, 다르면 즉시 거짓을 반환한다. 길이가 같고 비어 있지 않으면 모든 문자의 XOR 차이를
     * 누적하여 비교한다.
     * @param characters 비교할 문자 시퀀스
     * @param bothEmpty 양쪽 모두 비어 있을 경우 결과 값
     * @return 두 문자열의 내용이 같은지 여부 또는 양쪽이 비어 있을 때 {@code bothEmpty}
     */
    public boolean isEquals(final CharSequence characters, boolean bothEmpty) {

        if (characters == null) {
            return false;
        }

        if (characters.length() != chars.length) {
            return false;
        }

        return chars.length == 0 ? bothEmpty : contentEquals(this, characters, chars.length);
    }

    private static boolean contentEquals(CharSequence left, CharSequence right, int length) {
        int difference = 0;
        for (int i = 0; i < length; i++) {
            difference |= left.charAt(i) ^ right.charAt(i);
        }
        return difference == 0;
    }
}
