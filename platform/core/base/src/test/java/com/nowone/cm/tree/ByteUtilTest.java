package com.nowone.cm.tree;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import com.nowone.cm.dto.CharArrayTime;
import com.nowone.cm.util.ByteUtil;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

public class ByteUtilTest {

    @Test
    public void test_splitTime() {
        // char[] data = new char[] {'a', 'b', 'c', 'd', 'e', ',', '1','2', '3'};
        // char[] data = new char[] {'a', 'b', 'c', 'd', ',', 'e', ',', '1','2', '3'};
        // char[] data = new char[] {'a', 'b', 'c', 'd', 'e', ','};
        char[] data = new char[] {'a', 'b', 'c', 'd', ',', 'e', ','};

        CharArrayTime cat = ByteUtil.splitTime(data, ',');

        System.out.println(cat);
    }

    @Test
    void charsToBytesErasesCallerArrayByDefault() {
        char[] input = {'A', '한'};

        byte[] result = ByteUtil.charsToBytes(input);

        // 변환 결과에는 원문이 남지만 호출자가 넘긴 배열 자체는 NUL로 채워진다.
        assertArrayEquals("A한".getBytes(StandardCharsets.UTF_8), result);
        assertArrayEquals(new char[] {'\0', '\0'}, input);
    }

    @Test
    void charsToBytesPreservesCallerArrayWhenRemovalIsDisabled() {
        char[] input = {'A', '한'};

        byte[] result = ByteUtil.charsToBytes(input, false);

        // 명시적으로 소거를 끄면 결과와 원본 배열을 모두 사용할 수 있다.
        assertArrayEquals("A한".getBytes(StandardCharsets.UTF_8), result);
        assertArrayEquals(new char[] {'A', '한'}, input);
    }

    @Test
    void bytesToCharsErasesCallerArrayByDefault() {
        byte[] input = "A한".getBytes(StandardCharsets.UTF_8);

        char[] result = ByteUtil.bytesToChars(input);

        // UTF-8 입력 배열 전체가 소거되어야 하며 반환된 문자는 유지된다.
        assertArrayEquals(new char[] {'A', '한'}, result);
        assertArrayEquals(new byte[input.length], input);
    }

    @Test
    void bytesToCharsPreservesCallerArrayWhenRemovalIsDisabled() {
        byte[] input = "A한".getBytes(StandardCharsets.UTF_8);
        byte[] original = input.clone();

        char[] result = ByteUtil.bytesToChars(input, false);

        // 소거를 끄면 멀티바이트 문자에 해당하는 바이트도 그대로 남는다.
        assertArrayEquals(new char[] {'A', '한'}, result);
        assertArrayEquals(original, input);
    }

    @Test
    void secureConversionsPreserveBothCallerArrays() {
        ByteUtil byteUtil = new ByteUtil();
        char[] input = {'A', '한'};

        byte[] encoded = byteUtil.charToBytesSecure(input);
        byte[] originalEncoded = encoded.clone();
        char[] decoded = byteUtil.bytesToCharSecure(encoded);

        // 두 변환 모두 새 배열을 반환하지만, UTF-8 편의 오버로드와 달리 원본을 소거하지 않는다.
        assertArrayEquals(new char[] {'A', '한'}, input);
        assertArrayEquals(originalEncoded, encoded);
        assertArrayEquals(new char[] {'A', '한'}, decoded);
    }
}
