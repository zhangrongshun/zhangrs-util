package io.github.zhangrongshun.util.sm;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class Sm3UtilsTest {

    private static String hex(byte[] bytes) {
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            builder.append(Character.forDigit((b >> 4) & 0xF, 16));
            builder.append(Character.forDigit(b & 0xF, 16));
        }
        return builder.toString();
    }

    @Test
    void knownVectorAbc() {
        // GB/T 32905-2016 标准测试向量
        assertEquals("66c7f0f462eeedd9d1f2d46bdc10e4e24167c4875cf2f7a2297da02b8f4ba8e0",
                hex(Sm3Utils.hash("abc".getBytes(StandardCharsets.UTF_8))));
    }

    @Test
    void digestLengthIs32Bytes() {
        assertEquals(32, Sm3Utils.hash(new byte[0]).length);
        assertEquals(32, Sm3Utils.hash("x".getBytes(StandardCharsets.UTF_8)).length);
    }

    @Test
    void deterministicAndInputSensitive() {
        byte[] x = Sm3Utils.hash("x".getBytes(StandardCharsets.UTF_8));
        assertArrayEquals(x, Sm3Utils.hash("x".getBytes(StandardCharsets.UTF_8)));
        assertFalse(Arrays.equals(x, Sm3Utils.hash("y".getBytes(StandardCharsets.UTF_8))));
    }

    @Test
    void hmacProperties() {
        byte[] key = "key".getBytes(StandardCharsets.UTF_8);
        byte[] data = "data".getBytes(StandardCharsets.UTF_8);
        byte[] mac = Sm3Utils.hmac(key, data);
        assertEquals(32, mac.length);
        assertArrayEquals(mac, Sm3Utils.hmac(key, data));
        assertFalse(Arrays.equals(mac, Sm3Utils.hmac("key2".getBytes(StandardCharsets.UTF_8), data)));
        assertFalse(Arrays.equals(mac, Sm3Utils.hmac(key, "data2".getBytes(StandardCharsets.UTF_8))));
        // HMAC 与裸哈希不同
        assertFalse(Arrays.equals(mac, Sm3Utils.hash(data)));
    }

    @Test
    void rejectsNull() {
        assertThrows(NullPointerException.class, () -> Sm3Utils.hash(null));
        assertThrows(NullPointerException.class, () -> Sm3Utils.hmac(null, new byte[0]));
        assertThrows(NullPointerException.class, () -> Sm3Utils.hmac(new byte[0], null));
    }
}
