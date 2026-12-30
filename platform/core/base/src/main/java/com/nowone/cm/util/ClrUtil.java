/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.util;

import com.nowone.cm.exception.CmException;
import com.nowone.cm.secure.SecureString;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.security.Key;
import java.security.interfaces.DSAPrivateKey;
import java.security.interfaces.DSAPublicKey;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.AlgorithmParameterSpec;
import java.security.spec.KeySpec;
import java.util.Arrays;
import javax.security.auth.DestroyFailedException;
import javax.security.auth.Destroyable;

/**
 * 호출자가 소유한 변경 가능한 메모리를 0으로 덮어쓰는 유틸리티.
 *
 * <p>배열과 쓰기 가능한 버퍼는 직접 덮어쓰고, 키 객체는 객체가 제공하는 {@link Destroyable#destroy()} 계약만 사용한다. String,
 * BigInteger 및 일반 키 구현처럼 외부에서 내부 저장소를 변경할 수 없는 객체는 JDK 내부 필드에 reflection으로 접근하지 않으며 명시적으로
 * {@link UnsupportedOperationException}을 발생시킨다.
 *
 * <p>메모리 덮어쓰기는 복사본, JVM 최적화 또는 운영체제 수준 메모리까지 제거하는 것을 보장하지 않는다. 민감 정보는 처음부터
 * {@code byte[]}, {@code char[]}, 직접 버퍼 또는 {@link SecureString}처럼 명시적으로 지울 수 있는 형태로 관리해야 한다.
 */
public final class ClrUtil {

    private ClrUtil() {
        throw new AssertionError("No ClrUtil instances");
    }

    public static void clear(SecureString value) {
        if (value != null) {
            value.clear();
        }
    }

    public static void clear(char[] value) {
        if (value != null) {
            Arrays.fill(value, '\0');
        }
    }

    public static void clear(int[] value) {
        if (value != null) {
            Arrays.fill(value, 0);
        }
    }

    public static void clear(byte[] value) {
        if (value != null) {
            Arrays.fill(value, (byte) 0);
        }
    }

    /**
     * 키 구현이 제공하는 표준 폐기 계약을 실행한다.
     *
     * @throws UnsupportedOperationException 키가 실제 폐기 기능을 제공하지 않는 경우
     * @throws CmException 키 폐기에 실패한 경우
     */
    public static void clear(Key key) {
        destroy(key, "Key");
    }

    /**
     * KeySpec 구현이 제공하는 표준 폐기 계약을 실행한다.
     *
     * @throws UnsupportedOperationException KeySpec이 실제 폐기 기능을 제공하지 않는 경우
     * @throws CmException 폐기에 실패한 경우
     */
    public static void clear(KeySpec keySpec) {
        destroy(keySpec, "KeySpec");
    }

    /**
     * 파라미터 구현이 제공하는 표준 폐기 계약을 실행한다.
     *
     * @throws UnsupportedOperationException 파라미터 객체가 실제 폐기 기능을 제공하지 않는 경우
     * @throws CmException 폐기에 실패한 경우
     */
    public static void clear(AlgorithmParameterSpec spec) {
        destroy(spec, "AlgorithmParameterSpec");
    }

    public static void clear(RSAPrivateCrtKey key) {
        clear((Key) key);
    }

    public static void clear(RSAPrivateKey key) {
        clear((Key) key);
    }

    public static void clear(RSAPublicKey key) {
        clear((Key) key);
    }

    public static void clear(DSAPrivateKey key) {
        clear((Key) key);
    }

    public static void clear(DSAPublicKey key) {
        clear((Key) key);
    }

    /**
     * 버퍼의 0부터 capacity까지를 덮어쓰되 원본 position과 limit은 유지한다.
     *
     * <p>slice 버퍼에서는 해당 slice 영역만 지우며 direct buffer도 지원한다. 읽기 전용 버퍼는
     * {@link java.nio.ReadOnlyBufferException}을 발생시킨다.
     */
    public static void clear(ByteBuffer buffer) {
        if (buffer == null) {
            return;
        }

        ByteBuffer writable = buffer.duplicate();
        writable.clear();
        while (writable.hasRemaining()) {
            writable.put((byte) 0);
        }
    }

    /**
     * 버퍼의 0부터 capacity까지를 덮어쓰되 원본 position과 limit은 유지한다.
     *
     * <p>slice 버퍼에서는 해당 slice 영역만 지우며 direct buffer도 지원한다. 읽기 전용 버퍼는
     * {@link java.nio.ReadOnlyBufferException}을 발생시킨다.
     */
    public static void clear(CharBuffer buffer) {
        if (buffer == null) {
            return;
        }

        CharBuffer writable = buffer.duplicate();
        writable.clear();
        while (writable.hasRemaining()) {
            writable.put('\0');
        }
    }

    /**
     * 변경 가능한 문자 시퀀스를 덮어쓰고 길이를 0으로 만든다.
     *
     * @throws UnsupportedOperationException String 또는 지원하지 않는 불변 구현인 경우
     */
    public static void clear(CharSequence value) {
        if (value == null) {
            return;
        }
        if (value instanceof CharBuffer buffer) {
            clear(buffer);
            return;
        }
        if (value instanceof StringBuilder builder) {
            overwrite(builder);
            builder.setLength(0);
            return;
        }
        if (value instanceof StringBuffer buffer) {
            synchronized (buffer) {
                overwrite(buffer);
                buffer.setLength(0);
            }
            return;
        }
        throw cannotClear(value.getClass().getName());
    }

    private static void destroy(Object value, String typeName) {
        if (value == null) {
            return;
        }
        if (!(value instanceof Destroyable destroyable)) {
            throw cannotClear(typeName);
        }
        if (destroyable.isDestroyed()) {
            return;
        }

        try {
            destroyable.destroy();
        } catch (DestroyFailedException e) {
            throw new CmException(e);
        }

        if (!destroyable.isDestroyed()) {
            throw new CmException(
                    new IllegalStateException(typeName + " destroy() completed without marking the object destroyed"));
        }
    }

    private static void overwrite(StringBuilder value) {
        for (int i = 0; i < value.length(); i++) {
            value.setCharAt(i, '\0');
        }
    }

    private static void overwrite(StringBuffer value) {
        for (int i = 0; i < value.length(); i++) {
            value.setCharAt(i, '\0');
        }
    }

    private static UnsupportedOperationException cannotClear(String typeName) {
        return new UnsupportedOperationException(typeName + " does not expose mutable storage that can be cleared");
    }
}
