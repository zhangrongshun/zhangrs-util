package io.github.zhangrongshun.util.math;

import java.math.BigInteger;
import java.util.Objects;

/**
 * 进制转换工具（任意精度，基于 {@link BigInteger}）。
 *
 * <p>支持 2~36 进制（与 {@link Character#MAX_RADIX} 一致，超出 BigInteger 能力）；非法进制抛出
 * {@link IllegalArgumentException}。</p>
 */
public final class NumberUtils {

    private NumberUtils() {
    }

    /**
     * 将字符串从一种进制转换为另一种进制的表示。
     *
     * @param string    源进制字符串
     * @param radixFrom 源进制（2~36）
     * @param radixTo   目标进制（2~36）
     * @return 目标进制字符串
     * @throws IllegalArgumentException 进制不在 2~36 之间时抛出
     * @throws NumberFormatException    字符串与源进制不匹配时抛出
     */
    public static String convert(String string, int radixFrom, int radixTo) {
        checkRadix(radixFrom);
        checkRadix(radixTo);
        return new BigInteger(string, radixFrom).toString(radixTo);
    }

    /**
     * 解析任意进制字符串为大整数。
     *
     * @param string 进制字符串
     * @param radix  进制（2~36）
     * @return 大整数
     * @throws IllegalArgumentException 进制不在 2~36 之间时抛出
     * @throws NumberFormatException    字符串非法时抛出
     */
    public static BigInteger toBigInteger(String string, int radix) {
        checkRadix(radix);
        Objects.requireNonNull(string, "string");
        return new BigInteger(string, radix);
    }

    /**
     * 大整数转进制字符串。
     *
     * @param value 大整数
     * @param radix 进制（2~36）
     * @return 进制字符串
     * @throws IllegalArgumentException 进制不在 2~36 之间或 value 为 null 时抛出
     */
    public static String toString(BigInteger value, int radix) {
        checkRadix(radix);
        Objects.requireNonNull(value, "value");
        return value.toString(radix);
    }

    private static void checkRadix(int radix) {
        if (radix < Character.MIN_RADIX || radix > Character.MAX_RADIX) {
            throw new IllegalArgumentException(
                    "radix must be in [" + Character.MIN_RADIX + ", " + Character.MAX_RADIX + "]: " + radix);
        }
    }

}
