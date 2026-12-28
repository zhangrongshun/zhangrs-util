package io.github.zhangrongshun.util.codec;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Base58CoderTest {

    @Test
    void alphabetIsBitcoinStandard() {
        assertEquals(58, Base58Coder.ALPHABET.length());
        assertEquals("123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz", Base58Coder.ALPHABET);
    }

    @Test
    void knownVectors() {
        // 手工可验证的向量：{0x01}=1 → "2"；{0x0A}=10 → "B"（索引 10）
        assertEquals("2", Base58Coder.encode(new byte[]{1}));
        assertEquals("B", Base58Coder.encode(new byte[]{10}));
        assertEquals("12", Base58Coder.encode(new byte[]{0, 1}));
        assertEquals("1112", Base58Coder.encode(new byte[]{0, 0, 0, 1}));
        assertArrayEquals(new byte[]{0, 0, 0, 1}, Base58Coder.decode("1112"));
        assertArrayEquals(new byte[]{1}, Base58Coder.decode("2"));
    }

    @Test
    void roundTripArbitraryBytes() {
        Random random = new Random(42);
        for (int i = 0; i < 200; i++) {
            byte[] data = new byte[random.nextInt(64)];
            random.nextBytes(data);
            String encoded = Base58Coder.encode(data);
            assertArrayEquals(data, Base58Coder.decode(encoded),
                    "round-trip failed for random data #" + i);
        }
    }

    @Test
    void byteRangeRoundTrip() {
        for (int v = 0; v < 256; v++) {
            byte[] single = {(byte) v};
            String encoded = Base58Coder.encode(single);
            assertArrayEquals(single, Base58Coder.decode(encoded), "byte=0x" + Integer.toHexString(v));
        }
    }

    @Test
    void leadingZerosPreserved() {
        assertEquals("1", Base58Coder.encode(new byte[]{0}));
        assertEquals("11", Base58Coder.encode(new byte[]{0, 0}));
        assertArrayEquals(new byte[]{0, 0}, Base58Coder.decode("11"));

        byte[] data = {0, 0, 1, 2, 3};
        String encoded = Base58Coder.encode(data);
        assertTrue(encoded.startsWith("11"), encoded);
        assertArrayEquals(data, Base58Coder.decode(encoded));
    }

    @Test
    void emptyAndNull() {
        assertNull(Base58Coder.encode(null));
        assertNull(Base58Coder.decode(null));
        assertEquals("", Base58Coder.encode(new byte[0]));
        assertArrayEquals(new byte[0], Base58Coder.decode(""));
    }

    @Test
    void asciiTextRoundTrip() {
        byte[] text = "Hello, 世界!".getBytes(StandardCharsets.UTF_8);
        String encoded = Base58Coder.encode(text);
        assertArrayEquals(text, Base58Coder.decode(encoded));
    }

    @Test
    void rejectsAmbiguousAndInvalidChars() {
        // 0 O I l 为易混淆字符，不在字母表中；其它非字母表字符（含非 ASCII）同样拒绝
        for (char bad : "0OIl+/".toCharArray()) {
            assertThrows(IllegalArgumentException.class, () -> Base58Coder.decode("1" + bad));
        }
        assertThrows(IllegalArgumentException.class, () -> Base58Coder.decode("中"));
    }

    @Test
    void differsFromNumericBaseNCoder() {
        // BaseNCoder 为数值语义（丢弃前导零），Base58 保留前导零：二者对前导零的处理不同
        byte[] data = {0, 0, 0, 1};
        String base58 = Base58Coder.encode(data);
        String baseN = BaseNCoder.encodeBase16(data);
        assertTrue(base58.startsWith("11"), base58);
        assertEquals("1", baseN, "BaseNCoder 为数值语义，丢弃前导零，仅输出值 1 的表示");
    }
}
