package io.github.zhangrongshun.util.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NumberUtilsTest {

    @Test
    void convertsBetweenRadixes() {
        assertEquals("ff", NumberUtils.convert("255", 10, 16));
        assertEquals("255", NumberUtils.convert("ff", 16, 10));
        assertEquals("zz", NumberUtils.convert("1295", 10, 36));
        assertEquals("1295", NumberUtils.convert("zz", 36, 10));
        assertEquals("-ff", NumberUtils.convert("-255", 10, 16));
    }

    @Test
    void handlesVeryLargeNumbers() {
        assertEquals("ffffffffffffffff", NumberUtils.convert("18446744073709551615", 10, 16));
        assertEquals("18446744073709551615", NumberUtils.convert("ffffffffffffffff", 16, 10));
    }

    @Test
    void invalidInputThrows() {
        assertThrows(NumberFormatException.class, () -> NumberUtils.convert("z", 35, 10));
        assertThrows(NumberFormatException.class, () -> NumberUtils.convert("abc", 10, 16));
    }
}
