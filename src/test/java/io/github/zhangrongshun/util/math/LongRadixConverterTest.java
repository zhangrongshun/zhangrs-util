package io.github.zhangrongshun.util.math;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LongRadixConverterTest {

    private static final long[] EDGE_VALUES = {
            0L, 1L, -1L, 10L, 35L, 36L, 61L, 62L,
            Long.MAX_VALUE, Long.MIN_VALUE, Long.MAX_VALUE - 1, Long.MIN_VALUE + 1, -Long.MAX_VALUE
    };

    @Test
    void lowercaseVariantsMatchJdkForRadix16And36() {
        for (long v : EDGE_VALUES) {
            assertEquals(Long.toString(v, 16), LongRadixConverter.BASE16_LOWERCASE_PRIORITY.toString(v), "value=" + v);
            assertEquals(Long.toString(v, 36), LongRadixConverter.BASE36_LOWERCASE_PRIORITY.toString(v), "value=" + v);
        }
        Random random = new Random(42);
        for (int i = 0; i < 1_000; i++) {
            long v = random.nextLong();
            assertEquals(Long.toString(v, 16), LongRadixConverter.BASE16_LOWERCASE_PRIORITY.toString(v));
            assertEquals(Long.toString(v, 36), LongRadixConverter.BASE36_LOWERCASE_PRIORITY.toString(v));
        }
    }

    @Test
    void uppercaseVariantsAreUpperCased() {
        for (long v : EDGE_VALUES) {
            assertEquals(Long.toString(v, 16).toUpperCase(), LongRadixConverter.BASE16_UPPERCASE_PRIORITY.toString(v), "value=" + v);
            assertEquals(Long.toString(v, 36).toUpperCase(), LongRadixConverter.BASE36_UPPERCASE_PRIORITY.toString(v), "value=" + v);
        }
    }

    @Test
    void casePriorityAlphabets() {
        // 小写优先：10 → 'a'，36 → 'A'；大写优先：10 → 'A'，36 → 'a'
        assertEquals("a", LongRadixConverter.BASE62_LOWERCASE_PRIORITY.toString(10));
        assertEquals("A", LongRadixConverter.BASE62_UPPERCASE_PRIORITY.toString(10));
        assertEquals("A", LongRadixConverter.BASE62_LOWERCASE_PRIORITY.toString(36));
        assertEquals("a", LongRadixConverter.BASE62_UPPERCASE_PRIORITY.toString(36));
        assertEquals("aZl8N0y58M7", LongRadixConverter.BASE62_LOWERCASE_PRIORITY.toString(Long.MAX_VALUE));
    }

    @Test
    void fixedLengthPadsWithZero() {
        assertEquals("2S", LongRadixConverter.BASE36_UPPERCASE_PRIORITY.toString(100, -1));
        assertEquals("0000002S", LongRadixConverter.BASE36_UPPERCASE_PRIORITY.toString(100, 8));
        assertEquals("00000", LongRadixConverter.BASE36_UPPERCASE_PRIORITY.toString(0, 5));
        // 修复：负数定长补零应把 '0' 补在负号之后
        assertEquals("-01", LongRadixConverter.BASE36_LOWERCASE_PRIORITY.toString(-1, 3));
        assertEquals("-0000001", LongRadixConverter.BASE36_LOWERCASE_PRIORITY.toString(-1, 8));
        assertEquals("-000003f", LongRadixConverter.BASE36_LOWERCASE_PRIORITY.toString(-123, 8));
        assertEquals("0000003f", LongRadixConverter.BASE36_LOWERCASE_PRIORITY.toString(123, 8));
    }

    @Test
    void fixedLengthKeepsLowOrderDigitsWhenTruncated() {
        // 文档化的行为：超长时保留低位数字
        assertEquals("S", LongRadixConverter.BASE36_UPPERCASE_PRIORITY.toString(100, 1));
        assertEquals("f", LongRadixConverter.BASE36_LOWERCASE_PRIORITY.toString(123, 1));
    }

    @Test
    void minAndMaxValuesNeverOverflow() {
        for (LongRadixConverter converter : LongRadixConverter.values()) {
            String min = converter.toString(Long.MIN_VALUE);
            String max = converter.toString(Long.MAX_VALUE);
            assertTrue(min.startsWith("-"), min);
            assertNotEquals("", max);
            // 定长恰好等于自然长度时结果一致
            assertEquals(converter.toString(Long.MIN_VALUE), converter.toString(Long.MIN_VALUE, min.length()));
        }
    }

    @Test
    void agreesWithDigitUtilsForRadix62() {
        Random random = new Random(99);
        for (int i = 0; i < 1_000; i++) {
            long v = random.nextLong();
            assertEquals(DigitUtils.toString(v, 62), LongRadixConverter.BASE62_LOWERCASE_PRIORITY.toString(v), "value=" + v);
        }
    }

    @Test
    void fixedLengthEqualsNaturalWhenExact() {
        // 定长恰好等于自然长度时结果必须与不定长一致（含负数）
        for (LongRadixConverter converter : LongRadixConverter.values()) {
            for (long v : EDGE_VALUES) {
                String natural = converter.toString(v);
                assertEquals(natural, converter.toString(v, natural.length()),
                        converter + " value=" + v + " natural=" + natural);
            }
        }
    }

    @Test
    void fixedLengthPadsAcrossAllConverters() {
        for (LongRadixConverter converter : LongRadixConverter.values()) {
            for (long v : EDGE_VALUES) {
                String natural = converter.toString(v);
                int length = natural.length() + 5;
                String padded = converter.toString(v, length);
                assertEquals(length, padded.length(), converter + " value=" + v);
                if (v < 0) {
                    // 负数：'0' 补在负号之后，尾部为数字部分
                    assertEquals('-', padded.charAt(0), converter + " padded=" + padded);
                    assertTrue(padded.endsWith(natural.substring(1)),
                            converter + " padded=" + padded + " natural=" + natural);
                } else {
                    // 非负：尾部与自然表示一致
                    assertTrue(padded.endsWith(natural),
                            converter + " padded=" + padded + " natural=" + natural);
                }
            }
        }
    }

    @Test
    void fixedLengthNegativeTruncationDropsSignAsDocumented() {
        // 文档化行为：超长时保留低位数字，可能丢弃负号与高位数字
        assertEquals("S", LongRadixConverter.BASE36_UPPERCASE_PRIORITY.toString(-100, 1));
        assertEquals("2S", LongRadixConverter.BASE36_UPPERCASE_PRIORITY.toString(-100, 2));
        assertEquals("7", LongRadixConverter.BASE62_LOWERCASE_PRIORITY.toString(Long.MAX_VALUE, 1));
    }

    @Test
    void base62FixedLengthPadding() {
        // 62 进制：自然长度 + 补零 + 定长
        assertEquals("001c", LongRadixConverter.BASE62_UPPERCASE_PRIORITY.toString(100, 4));
        assertEquals("000a", LongRadixConverter.BASE62_LOWERCASE_PRIORITY.toString(10, 4));
        // 负数定长补零在负号之后
        assertEquals("-000a", LongRadixConverter.BASE62_LOWERCASE_PRIORITY.toString(-10, 5));
    }

    /**
     * 强制切换 compact strings 探测结果，验证 {@code toString1}（JDK 9+，byte[]）与
     * {@code toString2}（JDK 8，char[]）两条实现路径输出完全一致。
     * 在单一 JDK 上即可同时覆盖两条路径。
     */
    @Test
    void bothImplementationsProduceIdenticalOutput() {
        boolean original = LongRadixConverter.isCompactStrings();
        try {
            Map<String, String> compactPath = collect(true);    // toString1
            Map<String, String> nonCompactPath = collect(false); // toString2
            assertEquals(nonCompactPath, compactPath);
            assertTrue(compactPath.size() > 1000, "样本量不足: " + compactPath.size());
        } finally {
            LongRadixConverter.setCompactStringsForTest(original);
        }
    }

    private static Map<String, String> collect(boolean compact) {
        LongRadixConverter.setCompactStringsForTest(compact);
        Map<String, String> map = new LinkedHashMap<>();
        Random random = new Random(123);
        for (LongRadixConverter converter : LongRadixConverter.values()) {
            for (long v : EDGE_VALUES) {
                map.put(converter + "/" + v, converter.toString(v));
                map.put(converter + "/" + v + "/6", converter.toString(v, 6));
                map.put(converter + "/" + v + "/1", converter.toString(v, 1));
            }
            for (int i = 0; i < 500; i++) {
                long v = random.nextLong();
                map.put(converter + "/" + v, converter.toString(v));
            }
        }
        return map;
    }
}
