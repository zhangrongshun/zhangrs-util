package io.github.zhangrongshun.util.sm;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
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
        assertThrows(NullPointerException.class, () -> Sm3Utils.hash((byte[]) null));
        assertThrows(NullPointerException.class, () -> Sm3Utils.hmac(null, new byte[0]));
        assertThrows(NullPointerException.class, () -> Sm3Utils.hmac(new byte[0], null));
    }

    @Test
    void hashStringWithCharsetMatchesBytes() {
        byte[] viaString = Sm3Utils.hash("abc", StandardCharsets.UTF_8);
        byte[] viaBytes = Sm3Utils.hash("abc".getBytes(StandardCharsets.UTF_8));
        assertArrayEquals(viaBytes, viaString);
        assertEquals(32, Sm3Utils.hash("", StandardCharsets.UTF_8).length);
        assertThrows(NullPointerException.class, () -> Sm3Utils.hash(null, StandardCharsets.UTF_8));
        assertThrows(NullPointerException.class, () -> Sm3Utils.hash("x", null));
    }

    @Test
    void hashStreamMatchesBytes() throws IOException {
        byte[] data = "国密 SM3 流式摘要".getBytes(StandardCharsets.UTF_8);
        assertArrayEquals(Sm3Utils.hash(data), Sm3Utils.hash(new ByteArrayInputStream(data)));
        // 空流也产出 32 字节摘要
        assertEquals(32, Sm3Utils.hash(new ByteArrayInputStream(new byte[0])).length);
        assertThrows(NullPointerException.class, () -> Sm3Utils.hash((InputStream) null));
    }

    @Test
    void hashFileMatchesBytes() throws IOException {
        byte[] data = "文件摘要测试内容".getBytes(StandardCharsets.UTF_8);
        File file = File.createTempFile("sm3", ".bin");
        try {
            try (FileOutputStream out = new FileOutputStream(file)) {
                out.write(data);
            }
            assertArrayEquals(Sm3Utils.hash(data), Sm3Utils.hashFile(file));
        } finally {
            file.delete();
        }
        assertThrows(NullPointerException.class, () -> Sm3Utils.hashFile(null));
    }
}
