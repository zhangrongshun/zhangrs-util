package io.github.zhangrongshun.util.codec;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class HexUtilsTest {

    @Test
    void encodesLowerAndUpper() {
        byte[] data = {(byte) 0x00, 0x0F, 0x10, (byte) 0xFF, (byte) 0x80};
        assertEquals("000f10ff80", HexUtils.encodeLower(data));
        assertEquals("000F10FF80", HexUtils.encodeUpper(data));
        assertEquals(HexUtils.encodeLower(data), HexUtils.encode(data));
    }

    @Test
    void preservesLeadingZeroBytesUnlikeBaseN() {
        // 关键差异点：BaseNCoder 丢弃前导零，HexUtils 保留
        byte[] data = {(byte) 0x00, 0x0F};
        assertEquals("f", BaseNCoder.encodeBase16(data));
        assertEquals("000f", HexUtils.encode(data));
        assertArrayEquals(data, HexUtils.decode(HexUtils.encode(data)));
    }

    @Test
    void roundTripOnAllByteValues() {
        byte[] all = new byte[256];
        for (int i = 0; i < 256; i++) {
            all[i] = (byte) i;
        }
        assertEquals(512, HexUtils.encode(all).length());
        assertArrayEquals(all, HexUtils.decode(HexUtils.encode(all)));
        // 全 0xFF（最高位为 1）也完整往返，验证无符号语义
        byte[] ff = new byte[]{(byte) 0xFF, (byte) 0x7F};
        assertEquals("ff7f", HexUtils.encode(ff));
        assertArrayEquals(ff, HexUtils.decode("FF7F"));
    }

    @Test
    void decodesMixedCaseAndRejectsOddLengthAndInvalidChars() {
        byte[] expected = {0x12, (byte) 0xAB};
        assertArrayEquals(expected, HexUtils.decode("12ab"));
        assertArrayEquals(expected, HexUtils.decode("12Ab"));
        assertArrayEquals(new byte[0], HexUtils.decode(""));

        assertThrows(IllegalArgumentException.class, () -> HexUtils.decode("abc"));
        assertThrows(IllegalArgumentException.class, () -> HexUtils.decode("0x12"));
        assertThrows(IllegalArgumentException.class, () -> HexUtils.decode(" 1"));
        assertThrows(IllegalArgumentException.class, () -> HexUtils.decode("g0"));
    }

    @Test
    void nullInputsReturnNull() {
        assertNull(HexUtils.encode(null));
        assertNull(HexUtils.encodeLower(null));
        assertNull(HexUtils.encodeUpper(null));
        assertNull(HexUtils.decode(null));
    }

    @Test
    void agreesWithStandardHashHexRepresentation() {
        // 与常见十六进制约定一致的往返检查
        byte[] data = "abc".getBytes(StandardCharsets.UTF_8);
        assertEquals("616263", HexUtils.encode(data));
        assertArrayEquals(data, HexUtils.decode("616263"));
    }

    @Test
    void decodeMatchesEncodeForLargePayload() {
        byte[] payload = new byte[4096];
        for (int i = 0; i < payload.length; i++) {
            payload[i] = (byte) (i * 31 + 7);
        }
        assertArrayEquals(payload, HexUtils.decode(HexUtils.encodeUpper(payload)));
        assertArrayEquals(Arrays.copyOfRange(payload, 0, 100),
                HexUtils.decode(HexUtils.encodeLower(payload).substring(0, 200)));
    }

}
