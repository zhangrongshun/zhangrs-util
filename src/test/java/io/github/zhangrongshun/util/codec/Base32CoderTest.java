package io.github.zhangrongshun.util.codec;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class Base32CoderTest {

    @Test
    void knownVectorStandardAlphabet() {
        // RFC 4648 示例：修复前 BASE32 常量误用 hex 变体，会输出 "C5H66==="
        assertEquals("MFRGG===", Base32Coder.encode("abc".getBytes(StandardCharsets.UTF_8)));
        assertEquals("mfrgg===", Base32Coder.encode("abc".getBytes(StandardCharsets.UTF_8), true));
    }

    @Test
    void knownVectorHexAlphabet() {
        // 修复前 encodeHex(byte[]) 漏传 useHex=true，输出的是标准字母表
        assertEquals("C5H66===", Base32Coder.encodeHex("abc".getBytes(StandardCharsets.UTF_8)));
        assertEquals("c5h66===", Base32Coder.encodeHex("abc".getBytes(StandardCharsets.UTF_8), true));
    }

    @Test
    void roundTrip() {
        Random random = new Random(7);
        for (int i = 0; i < 200; i++) {
            byte[] bytes = new byte[random.nextInt(100) + 1];
            random.nextBytes(bytes);
            assertArrayEquals(bytes, Base32Coder.decode(Base32Coder.encode(bytes)));
            assertArrayEquals(bytes, Base32Coder.decode(Base32Coder.encode(bytes, true)));
            assertArrayEquals(bytes, Base32Coder.decodeHex(Base32Coder.encodeHex(bytes)));
            assertArrayEquals(bytes, Base32Coder.decodeHex(Base32Coder.encodeHex(bytes, true)));
        }
    }

    @Test
    void nullSafe() {
        assertNull(Base32Coder.encode(null));
        assertNull(Base32Coder.encode(null, true));
        assertNull(Base32Coder.encodeHex(null));
        assertNull(Base32Coder.decode(null));
        assertNull(Base32Coder.decodeHex(null));
    }
}
