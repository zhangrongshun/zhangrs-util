package io.github.zhangrongshun.util.codec;

import io.github.zhangrongshun.util.codec.exception.BaseNDecoderException;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BaseNCoderTest {

    private static final byte[][] SAMPLES = {
            {}, {0}, {1}, {0, 1}, {(byte) 0xFF}, {(byte) 0xFF, 0x01},
            {0x7F, (byte) 0x80, 0x00, (byte) 0xFF},
            "hello, world".getBytes()
    };

    /**
     * 数值编码语义：前导零字节不保留，全零数组解码为空数组。
     */
    private static byte[] expectedRoundTrip(byte[] bytes) {
        int first = 0;
        while (first < bytes.length && bytes[first] == 0) {
            first++;
        }
        if (first == bytes.length) {
            return new byte[0];
        }
        return Arrays.copyOfRange(bytes, first, bytes.length);
    }

    @Test
    void roundTripBase16AndBase36() throws BaseNDecoderException {
        Random random = new Random(42);
        for (int i = 0; i < 200; i++) {
            byte[] bytes = new byte[random.nextInt(64)];
            random.nextBytes(bytes);
            assertArrayEquals(expectedRoundTrip(bytes), BaseNCoder.decodeBase16(BaseNCoder.encodeBase16(bytes)));
            assertArrayEquals(expectedRoundTrip(bytes), BaseNCoder.decodeBase36(BaseNCoder.encodeBase36(bytes)));
        }
        for (byte[] bytes : SAMPLES) {
            assertArrayEquals(expectedRoundTrip(bytes), BaseNCoder.decodeBase16(BaseNCoder.encodeBase16(bytes)));
            assertArrayEquals(expectedRoundTrip(bytes), BaseNCoder.decodeBase36(BaseNCoder.encodeBase36(bytes)));
        }
    }

    @Test
    void highBitBytesAreUnsigned() throws BaseNDecoderException {
        // 修复前 new BigInteger(bytes) 把 0xFF 当作 -1，输出 "-f"
        assertEquals("ff", BaseNCoder.encodeBase16(new byte[]{(byte) 0xFF}));
        assertArrayEquals(new byte[]{(byte) 0xFF}, BaseNCoder.decodeBase16("ff"));
        assertArrayEquals(new byte[]{(byte) 0xFF, 0x01}, BaseNCoder.decodeBase16("ff01"));
    }

    @Test
    void emptyEncodesAsZero() throws BaseNDecoderException {
        assertEquals("0", BaseNCoder.encodeBase16(new byte[0]));
        assertArrayEquals(new byte[0], BaseNCoder.decodeBase16("0"));
    }

    @Test
    void nullSafe() throws BaseNDecoderException {
        assertNull(BaseNCoder.encodeBase16(null));
        assertNull(BaseNCoder.encodeBase36(null));
        assertNull(BaseNCoder.decodeBase16(null));
        assertNull(BaseNCoder.decodeBase36(null));
    }

    @Test
    void rejectsInvalidInput() {
        assertThrows(BaseNDecoderException.class, () -> BaseNCoder.decodeBase16("-f"));
        assertThrows(BaseNDecoderException.class, () -> BaseNCoder.decodeBase16("zz"));
        assertThrows(BaseNDecoderException.class, () -> BaseNCoder.decodeBase36("-1"));
        assertThrows(BaseNDecoderException.class, () -> BaseNCoder.decodeBase36("0#0"));
        assertThrows(BaseNDecoderException.class, () -> BaseNCoder.decodeBase36(""));
    }
}
