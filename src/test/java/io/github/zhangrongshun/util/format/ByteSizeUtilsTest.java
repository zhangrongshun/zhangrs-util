package io.github.zhangrongshun.util.format;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ByteSizeUtilsTest {

    @Test
    void formatsBytes() {
        assertEquals("0 B", ByteSizeUtils.format(0));
        assertEquals("512 B", ByteSizeUtils.format(512));
        assertEquals("1023 B", ByteSizeUtils.format(1023));
    }

    @Test
    void formatsWithUnits() {
        assertEquals("1 KB", ByteSizeUtils.format(1024));
        assertEquals("1.5 KB", ByteSizeUtils.format(1536));
        assertEquals("2 MB", ByteSizeUtils.format(2 * 1024 * 1024));
        assertEquals("1.5 MB", ByteSizeUtils.format(3 * 1024 * 1024 / 2));
        assertEquals("1 GB", ByteSizeUtils.format(1L << 30));
        assertEquals("1 TB", ByteSizeUtils.format(1L << 40));
        assertEquals("1 PB", ByteSizeUtils.format(1L << 50));
        // Long.MAX_VALUE = 8 EB（约）
        assertEquals("8 EB", ByteSizeUtils.format(Long.MAX_VALUE));
    }

    @Test
    void roundingMayCarryToNextUnit() {
        // 1048575 字节 ≈ 1023.999 KB，四舍五入进位到 1 MB
        assertEquals("1 MB", ByteSizeUtils.format(1024 * 1024 - 1));
    }

    @Test
    void formatsNegativeValues() {
        assertEquals("-512 B", ByteSizeUtils.format(-512));
        assertEquals("-1.5 KB", ByteSizeUtils.format(-1536));
        // Long.MIN_VALUE 的绝对值不会溢出
        assertEquals("-8 EB", ByteSizeUtils.format(Long.MIN_VALUE));
    }

    @Test
    void parsesPlainBytes() {
        assertEquals(0, ByteSizeUtils.parse("0"));
        assertEquals(10, ByteSizeUtils.parse("10"));
        assertEquals(-10, ByteSizeUtils.parse("-10"));
        assertEquals(100, ByteSizeUtils.parse("100.4"));  // HALF_UP: 100.4 → 100
        assertEquals(100, ByteSizeUtils.parse("100.4 "));  // 尾随空格被忽略
        assertEquals(101, ByteSizeUtils.parse("100.5"));   // HALF_UP: 100.5 → 101
    }

    @Test
    void parsesAllUnits() {
        assertEquals(1024, ByteSizeUtils.parse("1KB"));
        assertEquals(1024, ByteSizeUtils.parse("1 KB"));
        assertEquals(1024, ByteSizeUtils.parse("1kb"));
        assertEquals(1024, ByteSizeUtils.parse("1KiB"));
        assertEquals(1024, ByteSizeUtils.parse("1K"));
        assertEquals(1536, ByteSizeUtils.parse("1.5KB"));
        assertEquals(1536, ByteSizeUtils.parse("+1.5 KB"));
        assertEquals(2L << 20, ByteSizeUtils.parse("2M"));
        assertEquals(2L << 20, ByteSizeUtils.parse("2MiB"));
        assertEquals(3L << 30, ByteSizeUtils.parse("3G"));
        assertEquals(1L << 40, ByteSizeUtils.parse("1TB"));
        assertEquals(1L << 50, ByteSizeUtils.parse("1PB"));
        assertEquals(1L << 60, ByteSizeUtils.parse("1EB"));
        assertEquals(-1536, ByteSizeUtils.parse("-1.5 KB"));
        // 小数四舍五入
        assertEquals(102, ByteSizeUtils.parse("0.1KB"));
    }

    @Test
    void formatThenParseRoundTripsForExactValues() {
        long[] values = {0, 1, 512, 1023, 1024, 1536, 2048, 1L << 20, 3L << 20, 1L << 30,
                1L << 40, 1L << 50, 1L << 60, -1536, -1L << 20};
        for (long value : values) {
            assertEquals(value, ByteSizeUtils.parse(ByteSizeUtils.format(value)), "value=" + value);
        }
    }

    @Test
    void rejectsInvalidInput() {
        assertThrows(NullPointerException.class, () -> ByteSizeUtils.parse(null));
        assertThrows(NumberFormatException.class, () -> ByteSizeUtils.parse(""));
        assertThrows(NumberFormatException.class, () -> ByteSizeUtils.parse("  "));
        assertThrows(NumberFormatException.class, () -> ByteSizeUtils.parse("abc"));
        assertThrows(NumberFormatException.class, () -> ByteSizeUtils.parse("1.5XB"));
        assertThrows(NumberFormatException.class, () -> ByteSizeUtils.parse("KB"));
        assertThrows(NumberFormatException.class, () -> ByteSizeUtils.parse("1.2.3 KB"));
        // 超出 long 范围
        assertThrows(NumberFormatException.class, () -> ByteSizeUtils.parse("999999999 EB"));
    }
}
