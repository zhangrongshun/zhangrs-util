package io.github.zhangrongshun.util.math;

import java.math.BigInteger;

/**
 * 进制转换工具（任意精度，基于 {@link BigInteger}）。
 */
public final class NumberUtils {

    private NumberUtils() {
    }

    /**
     * 将字符串从一种进制转换为另一种进制的表示。
     *
     * @param string    源进制字符串
     * @param radixFrom 源进制
     * @param radixTo   目标进制
     * @return 目标进制字符串
     * @throws NumberFormatException 字符串与源进制不匹配时抛出
     */
    public static String convert(String string, int radixFrom, int radixTo) {
        return new BigInteger(string, radixFrom).toString(radixTo);
    }

}
