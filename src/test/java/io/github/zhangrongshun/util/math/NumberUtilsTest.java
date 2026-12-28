package io.github.zhangrongshun.util.math;

import org.junit.jupiter.api.Test;

import java.math.BigInteger;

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

    @Test
    void invalidRadixThrowsIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> NumberUtils.convert("10", 1, 10));
        assertThrows(IllegalArgumentException.class, () -> NumberUtils.convert("10", 10, 0));
        assertThrows(IllegalArgumentException.class, () -> NumberUtils.convert("10", 10, 37));
        assertThrows(IllegalArgumentException.class, () -> NumberUtils.convert("10", 37, 10));
        assertThrows(IllegalArgumentException.class, () -> NumberUtils.toBigInteger("10", 0));
        assertThrows(IllegalArgumentException.class, () -> NumberUtils.toString(BigInteger.TEN, 37));
    }

    @Test
    void toBigIntegerAndToStringRoundTrip() {
        assertEquals(new BigInteger("ff", 16), NumberUtils.toBigInteger("ff", 16));
        assertEquals("ff", NumberUtils.toString(new BigInteger("255"), 16));
        // 负数与任意精度
        assertEquals(new BigInteger("-12345678901234567890"), NumberUtils.toBigInteger("-12345678901234567890", 10));
        assertEquals("-10", NumberUtils.toString(new BigInteger("-2"), 2));
        // 2 进制与 36 进制边界
        assertEquals("11111111", NumberUtils.toString(new BigInteger("255"), 2));
        assertEquals("10", NumberUtils.toString(new BigInteger("36"), 36));
    }

    @Test
    void nullInputsRejected() {
        assertThrows(NullPointerException.class, () -> NumberUtils.toBigInteger(null, 10));
        assertThrows(NullPointerException.class, () -> NumberUtils.toString(null, 10));
    }
}
