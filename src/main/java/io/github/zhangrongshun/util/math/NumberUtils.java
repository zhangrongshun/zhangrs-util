package io.github.zhangrongshun.util.math;

import java.math.BigInteger;

/**
 * 进制转换工具（任意精度，基于 {@link BigInteger}）。
 */
public class NumberUtils {

    /**
     * 将字符串从一种进制转换为另一种进制的表示。
     *
     * @throws NumberFormatException 字符串与源进制不匹配时抛出
     */
    public static String convert(String string, int radixFrom, int radixTo) {
        return new BigInteger(string, radixFrom).toString(radixTo);
    }

}
