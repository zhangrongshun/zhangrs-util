package io.github.zhangrongshun.util.math;

/**
 * 位运算工具。
 *
 * <p>统一约定 <b>位 0 为最低位（LSB）</b>，与 JDK 的 {@link Long#numberOfTrailingZeros(long)} 一致；
 * 越界的位索引或位区间抛出 {@link IndexOutOfBoundsException}。</p>
 *
 * <p>除常规的单位读写外，提供 JDK 缺失的能力：位域抽取（{@link #extract}，
 * 适合解析雪花 ID 这类位字段布局）、连续位区间置 1/清 0、区间 popcount、
 * 字节序翻转（{@link #endianSwap}）。</p>
 */
public final class BitUtils {

    private BitUtils() {
    }

    /**
     * 统计位 1 的个数。
     *
     * @param value 待统计的 long
     * @return 位 1 的个数（0~64）
     */
    public static int popCount(long value) {
        return Long.bitCount(value);
    }

    /**
     * 统计连续位区间内位 1 的个数。
     *
     * @param value   值
     * @param fromBit 起始位（含，0 为最低位）
     * @param length  区间长度（位）
     * @return 区间内位 1 的个数
     */
    public static int popCount(long value, int fromBit, int length) {
        return Long.bitCount(extract(value, fromBit, length));
    }

    /**
     * 前导 0 的个数（0 的个数为 64）。
     *
     * @param value 值
     * @return 前导 0 的个数
     */
    public static int leadingZeros(long value) {
        return Long.numberOfLeadingZeros(value);
    }

    /**
     * 末尾 0 的个数（0 的个数为 64）。
     *
     * @param value 值
     * @return 末尾 0 的个数
     */
    public static int trailingZeros(long value) {
        return Long.numberOfTrailingZeros(value);
    }

    /**
     * 判断指定位是否为 1。
     *
     * @param value 值
     * @param bit   位索引（0~63）
     * @return 该位为 1 时返回 true
     */
    public static boolean isSet(long value, int bit) {
        checkBit(bit);
        return ((value >>> bit) & 1) != 0;
    }

    /**
     * 把指定位置为 1。
     *
     * @param value 值
     * @param bit   位索引（0~63）
     * @return 置位后的值
     */
    public static long set(long value, int bit) {
        checkBit(bit);
        return value | (1L << bit);
    }

    /**
     * 把指定位清为 0。
     *
     * @param value 值
     * @param bit   位索引（0~63）
     * @return 清位后的值
     */
    public static long clear(long value, int bit) {
        checkBit(bit);
        return value & ~(1L << bit);
    }

    /**
     * 翻转指定位。
     *
     * @param value 值
     * @param bit   位索引（0~63）
     * @return 翻转后的值
     */
    public static long flip(long value, int bit) {
        checkBit(bit);
        return value ^ (1L << bit);
    }

    /**
     * 抽取连续位区间对应的无符号值。
     *
     * @param value   值
     * @param fromBit 起始位（含，0 为最低位）
     * @param length  区间长度（位），1~64
     * @return 区间内各位构成的无符号 long
     */
    public static long extract(long value, int fromBit, int length) {
        checkRange(fromBit, length);
        long mask = length == 64 ? -1L : (1L << length) - 1;
        return (value >>> fromBit) & mask;
    }

    /**
     * 把连续位区间全部置 1。
     *
     * @param value   值
     * @param fromBit 起始位（含，0 为最低位）
     * @param length  区间长度（位），1~64
     * @return 置位后的值
     */
    public static long setRange(long value, int fromBit, int length) {
        checkRange(fromBit, length);
        long mask = length == 64 ? -1L : (1L << length) - 1;
        return value | (mask << fromBit);
    }

    /**
     * 把连续位区间全部清 0。
     *
     * @param value   值
     * @param fromBit 起始位（含，0 为最低位）
     * @param length  区间长度（位），1~64
     * @return 清位后的值
     */
    public static long clearRange(long value, int fromBit, int length) {
        checkRange(fromBit, length);
        long mask = length == 64 ? -1L : (1L << length) - 1;
        return value & ~(mask << fromBit);
    }

    /**
     * 循环左移（移出最高位的位补到最低位）。位移量自动按 6 位取模。
     *
     * @param value    值
     * @param distance 位移量
     * @return 循环左移后的值
     */
    public static long rotateLeft(long value, int distance) {
        return Long.rotateLeft(value, distance);
    }

    /**
     * 循环右移（移出最低位的位补到最高位）。位移量自动按 6 位取模。
     *
     * @param value    值
     * @param distance 位移量
     * @return 循环右移后的值
     */
    public static long rotateRight(long value, int distance) {
        return Long.rotateRight(value, distance);
    }

    /**
     * 按位反转整个 64 位。
     *
     * @param value 值
     * @return 位反转后的值
     */
    public static long reverse(long value) {
        return Long.reverse(value);
    }

    /**
     * 翻转 32 位整数的大端/小端字节序。
     *
     * @param value 值
     * @return 字节序翻转后的值
     */
    public static int endianSwap(int value) {
        return Integer.reverseBytes(value);
    }

    /**
     * 翻转 64 位长整数的大端/小端字节序。
     *
     * @param value 值
     * @return 字节序翻转后的值
     */
    public static long endianSwap(long value) {
        return Long.reverseBytes(value);
    }

    private static void checkBit(int bit) {
        if (bit < 0 || bit > 63) {
            throw new IndexOutOfBoundsException("bit index out of range: " + bit);
        }
    }

    private static void checkRange(int fromBit, int length) {
        if (fromBit < 0 || length <= 0 || fromBit + length > 64) {
            throw new IndexOutOfBoundsException(
                    "bit range out of range: fromBit=" + fromBit + ", length=" + length);
        }
    }
}
