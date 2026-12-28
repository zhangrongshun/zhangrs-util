package io.github.zhangrongshun.util.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BitUtilsTest {

    @Test
    void popCountCountsSetBits() {
        assertEquals(3, BitUtils.popCount(0b1011));
        assertEquals(64, BitUtils.popCount(-1L));
        assertEquals(63, BitUtils.popCount(Long.MAX_VALUE));
        assertEquals(0, BitUtils.popCount(0L));
    }

    @Test
    void leadingAndTrailingZeros() {
        assertEquals(64, BitUtils.leadingZeros(0L));
        assertEquals(64, BitUtils.trailingZeros(0L));
        assertEquals(0, BitUtils.leadingZeros(Long.MIN_VALUE));
        assertEquals(3, BitUtils.trailingZeros(8L));
        assertEquals(63, BitUtils.leadingZeros(1L));
    }

    @Test
    void bitReadWriteAndFlip() {
        assertFalse(BitUtils.isSet(0L, 3));
        assertTrue(BitUtils.isSet(0b1000, 3));

        assertEquals(0b1000L, BitUtils.set(0L, 3));
        assertEquals(0b1000L, BitUtils.set(0b1000L, 3)); // 幂等
        assertEquals(0L, BitUtils.clear(0b1000L, 3));
        assertEquals(0L, BitUtils.clear(0L, 3)); // 幂等：清 0 位仍为 0

        assertEquals(0b1000L, BitUtils.flip(0L, 3));
        assertEquals(0L, BitUtils.flip(0b1000L, 3));
    }

    @Test
    void extractPullsBitFieldAsUnsignedValue() {
        long value = 0b1111_1100_0011L;
        assertEquals(0b1100, BitUtils.extract(value, 4, 4));
        assertEquals(0b0011, BitUtils.extract(value, 0, 4));
        assertEquals(0b1111, BitUtils.extract(value, 8, 4));
        // 位 0 为最低位：0b1000 即 0b1000 的 bit3
        assertEquals(0b1, BitUtils.extract(0b1000L, 3, 1));
    }

    @Test
    void extractSupportsFullWidthAndEdgeBits() {
        assertEquals(Long.MIN_VALUE, BitUtils.extract(Long.MIN_VALUE, 0, 64));
        assertEquals(-1L, BitUtils.extract(-1L, 0, 64));
        assertEquals(1L, BitUtils.extract(Long.MIN_VALUE, 63, 1));
    }

    @Test
    void rangeSetAndClear() {
        assertEquals(0b1111_0000L, BitUtils.setRange(0L, 4, 4));
        assertEquals(0L, BitUtils.clearRange(0b1111_0000L, 4, 4));
        assertEquals(0b0111L, BitUtils.setRange(0b0111L, 0, 3)); // 幂等
        assertEquals(-1L, BitUtils.setRange(0L, 0, 64));
        assertEquals(0L, BitUtils.clearRange(-1L, 0, 64));
    }

    @Test
    void rangePopCount() {
        assertEquals(2, BitUtils.popCount(0b1111_1100_0011L, 4, 4)); // 0b1100
        assertEquals(4, BitUtils.popCount(0b1111_1100_0011L, 8, 4)); // 0b1111
        assertEquals(2, BitUtils.popCount(0b1111_1100_0011L, 0, 4)); // 0b0011
        assertEquals(64, BitUtils.popCount(-1L, 0, 64));
    }

    @Test
    void rotateWrapsAround() {
        assertEquals(2L, BitUtils.rotateLeft(1L, 1));
        assertEquals(0b10000L, BitUtils.rotateLeft(0b100L, 2));
        assertEquals(Long.MIN_VALUE, BitUtils.rotateRight(1L, 1));
        assertEquals(1L, BitUtils.rotateRight(Long.MIN_VALUE, 63));
        assertEquals(-1L, BitUtils.rotateLeft(-1L, 37)); // 全 1 循环不变
        assertEquals(-1L, BitUtils.rotateRight(-1L, 1));
        // 位移量按 6 位取模：64 ≡ 0
        assertEquals(0b101L, BitUtils.rotateLeft(0b101L, 64));
    }

    @Test
    void reverseIsSelfInverse() {
        assertEquals(Long.MIN_VALUE, BitUtils.reverse(1L));
        assertEquals(1L, BitUtils.reverse(Long.MIN_VALUE));
        long random = 0x5AF7_CE42_18BD_3690L;
        assertEquals(random, BitUtils.reverse(BitUtils.reverse(random)));
        assertEquals(0L, BitUtils.reverse(0L));
    }

    @Test
    void endianSwapIsSelfInverse() {
        assertEquals(0x0403_0201, BitUtils.endianSwap(0x0102_0304));
        // long 版反转全部 8 字节：0x0000000004030201 → 0x0102030400000000
        assertEquals(0x0102_0304_0000_0000L, BitUtils.endianSwap(0x0403_0201L));
        assertEquals(0x1100_0000_0000_0000L, BitUtils.endianSwap(0x11L));
        assertEquals(0L, BitUtils.endianSwap(0L));
        // 幂等：翻转两次还原
        int original = 0xDEAD_BEEF;
        assertEquals(original, BitUtils.endianSwap(BitUtils.endianSwap(original)));
        long originalLong = 0x0123_4567_89AB_CDEFL;
        assertEquals(originalLong, BitUtils.endianSwap(BitUtils.endianSwap(originalLong)));
    }

    @Test
    void bitFieldRoundTripLikeSnowflakeLayout() {
        // 位字段布局：[41 位时间戳 | 10 位机器 ID | 12 位序列号]
        long id = (3L << 22) | (2L << 12) | 1L;
        assertEquals(1L, BitUtils.extract(id, 0, 12));
        assertEquals(2L, BitUtils.extract(id, 12, 10));
        assertEquals(3L, BitUtils.extract(id, 22, 41));
    }

    @Test
    void bitIndexValidation() {
        assertThrows(IndexOutOfBoundsException.class, () -> BitUtils.isSet(0L, -1));
        assertThrows(IndexOutOfBoundsException.class, () -> BitUtils.set(0L, 64));
        assertThrows(IndexOutOfBoundsException.class, () -> BitUtils.clear(0L, 100));
        assertThrows(IndexOutOfBoundsException.class, () -> BitUtils.flip(0L, -5));
    }

    @Test
    void rangeValidation() {
        assertThrows(IndexOutOfBoundsException.class, () -> BitUtils.extract(0L, -1, 1));
        assertThrows(IndexOutOfBoundsException.class, () -> BitUtils.extract(0L, 0, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> BitUtils.extract(0L, 64, 1));
        assertThrows(IndexOutOfBoundsException.class, () -> BitUtils.extract(0L, 1, 64));
        assertThrows(IndexOutOfBoundsException.class, () -> BitUtils.setRange(0L, 63, 2));
        assertThrows(IndexOutOfBoundsException.class, () -> BitUtils.clearRange(0L, -2, 4));
        assertThrows(IndexOutOfBoundsException.class, () -> BitUtils.popCount(0L, -1, 2));
    }
}
