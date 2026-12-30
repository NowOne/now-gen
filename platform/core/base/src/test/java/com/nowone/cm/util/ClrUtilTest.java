package com.nowone.cm.util;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.exception.CmException;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.ReadOnlyBufferException;
import java.security.Key;
import javax.security.auth.DestroyFailedException;
import javax.security.auth.Destroyable;
import org.junit.jupiter.api.Test;

class ClrUtilTest {

    @Test
    void clearsPrimitiveArrays() {
        byte[] bytes = {1, 2, 3};
        char[] chars = {'a', 'b'};
        int[] ints = {1, 2};

        ClrUtil.clear(bytes);
        ClrUtil.clear(chars);
        ClrUtil.clear(ints);

        assertArrayEquals(new byte[3], bytes);
        assertArrayEquals(new char[2], chars);
        assertArrayEquals(new int[2], ints);
    }

    @Test
    void clearsOnlyTheVisibleByteBufferRegionAndPreservesState() {
        byte[] backing = {9, 1, 2, 3, 9};
        ByteBuffer buffer = ByteBuffer.wrap(backing, 1, 3).slice();
        buffer.position(1);
        buffer.limit(2);

        ClrUtil.clear(buffer);

        assertArrayEquals(new byte[] {9, 0, 0, 0, 9}, backing);
        assertEquals(1, buffer.position());
        assertEquals(2, buffer.limit());
    }

    @Test
    void clearsDirectBuffers() {
        ByteBuffer buffer = ByteBuffer.allocateDirect(3);
        buffer.put(new byte[] {1, 2, 3}).flip();

        ClrUtil.clear(buffer);

        assertEquals(0, buffer.get(0));
        assertEquals(0, buffer.get(1));
        assertEquals(0, buffer.get(2));
    }

    @Test
    void clearsOnlyTheVisibleCharBufferRegion() {
        char[] backing = {'x', 'a', 'b', 'x'};
        CharBuffer buffer = CharBuffer.wrap(backing, 1, 2).slice();

        ClrUtil.clear(buffer);

        assertArrayEquals(new char[] {'x', '\0', '\0', 'x'}, backing);
    }

    @Test
    void rejectsReadOnlyBuffersInsteadOfReportingFalseSuccess() {
        ByteBuffer buffer = ByteBuffer.wrap(new byte[] {1}).asReadOnlyBuffer();

        assertThrows(ReadOnlyBufferException.class, () -> ClrUtil.clear(buffer));
    }

    @Test
    void destroysKeysThatProvideARealDestroyOperation() {
        DestroyableKey key = new DestroyableKey(false);

        ClrUtil.clear((Key) key);

        assertTrue(key.isDestroyed());
    }

    @Test
    void preservesDestroyFailureAsAnException() {
        DestroyableKey key = new DestroyableKey(true);

        assertThrows(CmException.class, () -> ClrUtil.clear((Key) key));
    }

    @Test
    void clearsMutableCharacterSequences() {
        StringBuilder value = new StringBuilder("secret");

        ClrUtil.clear((CharSequence) value);

        assertEquals(0, value.length());
    }

    private static final class DestroyableKey implements Key, Destroyable {
        private static final long serialVersionUID = 1L;
        private boolean destroyed;
        private final boolean fail;

        private DestroyableKey(boolean fail) {
            this.fail = fail;
        }

        @Override
        public String getAlgorithm() {
            return "test";
        }

        @Override
        public String getFormat() {
            return "RAW";
        }

        @Override
        public byte[] getEncoded() {
            return new byte[] {1};
        }

        @Override
        public void destroy() throws DestroyFailedException {
            if (fail) {
                throw new DestroyFailedException("expected");
            }
            destroyed = true;
        }

        @Override
        public boolean isDestroyed() {
            return destroyed;
        }
    }
}
