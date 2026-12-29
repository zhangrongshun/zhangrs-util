package io.github.zhangrongshun.util.math;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DigitUtilsTest {

    private static final long[] EDGE_VALUES = {
            0L, 1L, -1L, 10L, 35L, 36L, 61L, 62L,
            Long.MAX_VALUE, Long.MIN_VALUE, Long.MAX_VALUE - 1, Long.MIN_VALUE + 1, -Long.MAX_VALUE
    };

    @Test
    void toStringMatchesJdkForRadixUpTo36() {
        for (long v : EDGE_VALUES) {
            for (int radix = 2; radix <= 36; radix++) {
                assertEquals(Long.toString(v, radix), DigitUtils.toString(v, radix), "radix=" + radix);
            }
        }
        Random random = new Random(42);
        for (int i = 0; i < 1_000; i++) {
            long v = random.nextLong();
            for (int radix = 2; radix <= 36; radix++) {
                assertEquals(Long.toString(v, radix), DigitUtils.toString(v, radix), "radix=" + radix + " value=" + v);
            }
        }
    }

    @Test
    void roundTripForEveryRadix() {
        for (long v : EDGE_VALUES) {
            for (int radix = 2; radix <= 62; radix++) {
                String s = DigitUtils.toString(v, radix);
                assertEquals(v, DigitUtils.parseLong(s, radix), "radix=" + radix + " value=" + v + " s=" + s);
            }
        }
        Random random = new Random(7);
        for (int i = 0; i < 1_000; i++) {
            long v = random.nextLong();
            for (int radix = 37; radix <= 62; radix++) {
                assertEquals(v, DigitUtils.parseLong(DigitUtils.toString(v, radix), radix), "radix=" + radix + " value=" + v);
            }
        }
    }

    @Test
    void alphabetForRadixAbove36() {
        // 0-9 a-z A-Z：10 → 'a'，35 → 'z'，36 → 'A'，61 → 'Z'
        assertEquals("0", DigitUtils.toString(0, 62));
        assertEquals("9", DigitUtils.toString(9, 62));
        assertEquals("a", DigitUtils.toString(10, 62));
        assertEquals("z", DigitUtils.toString(35, 62));
        assertEquals("A", DigitUtils.toString(36, 62));
        assertEquals("Z", DigitUtils.toString(61, 62));
        assertEquals("10", DigitUtils.toString(62, 62));
        assertEquals("aZl8N0y58M7", DigitUtils.toString(Long.MAX_VALUE, 62));
    }

    @Test
    void parseLongAcceptsSign() {
        assertEquals(10L, DigitUtils.parseLong("+a", 62));
        assertEquals(-10L, DigitUtils.parseLong("-a", 62));
        assertEquals(255L, DigitUtils.parseLong("+ff", 16));
    }

    @Test
    void parseLongRejectsInvalidInput() {
        assertThrows(NumberFormatException.class, () -> DigitUtils.parseLong(null, 62));
        assertThrows(NumberFormatException.class, () -> DigitUtils.parseLong("", 62));
        assertThrows(NumberFormatException.class, () -> DigitUtils.parseLong("-", 62));
        assertThrows(NumberFormatException.class, () -> DigitUtils.parseLong("a1-", 62));
        assertThrows(NumberFormatException.class, () -> DigitUtils.parseLong("abc", 10));
        // radix 37 的字母表为 0-9 a-z A，'B' 越界
        assertThrows(NumberFormatException.class, () -> DigitUtils.parseLong("B", 37));
        // 溢出
        assertThrows(NumberFormatException.class,
                () -> DigitUtils.parseLong(DigitUtils.toString(Long.MAX_VALUE, 62) + "0", 62));
        assertThrows(NumberFormatException.class,
                () -> DigitUtils.parseLong(DigitUtils.toString(Long.MIN_VALUE, 62) + "0", 62));
    }

    @Test
    void rejectsInvalidRadix() {
        assertThrows(IllegalArgumentException.class, () -> DigitUtils.toString(1, 1));
        assertThrows(IllegalArgumentException.class, () -> DigitUtils.toString(1, 63));
        assertThrows(IllegalArgumentException.class, () -> DigitUtils.parseLong("1", 1));
        assertThrows(IllegalArgumentException.class, () -> DigitUtils.parseLong("1", 63));
    }
}
