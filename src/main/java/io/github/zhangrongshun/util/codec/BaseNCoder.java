package io.github.zhangrongshun.util.codec;

import io.github.zhangrongshun.util.codec.exception.BaseNDecoderException;

import java.math.BigInteger;
import java.util.Arrays;

/**
 * 基于 {@link BigInteger} 的数值进制编码器。
 *
 * <p>与 Base16/Base32/Base64 等「位对齐」编码不同，此编码把整个字节数组当作一个无符号大整数的数值表示：
 * 前导零字节会被丢弃，解码结果不会还原前导 0x00；高位字节不受符号位影响，可完整往返。</p>
 *
 * <p>支持 16/36/62 进制：16/36 直接委托 {@link BigInteger}；62 进制因超出
 * {@link Character#MAX_RADIX} 用独立的辗转除法实现，字母表与 {@code DigitUtils} 一致
 * （0-9、a-z、A-Z）。</p>
 */
public class BaseNCoder {

    private static final BaseNCoder BASE16 = new BaseNCoder(16);
    private static final BaseNCoder BASE36 = new BaseNCoder(36);
    private static final BaseNCoder BASE62 = new BaseNCoder(62);

    private static final char[] BASE62_DIGITS =
            "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ".toCharArray();

    private final int radix;

    private BaseNCoder(int radix) {
        this.radix = radix;
    }

    private String encode(byte[] bytes) {
        if (bytes == null) {
            return null;
        }
        BigInteger value = new BigInteger(1, bytes);
        if (radix <= Character.MAX_RADIX) {
            return value.toString(radix);
        }
        return toStringInBase62(value);
    }

    private byte[] decode(String s) throws BaseNDecoderException {
        if (s == null) {
            return null;
        }
        try {
            BigInteger value = radix <= Character.MAX_RADIX
                    ? new BigInteger(s, radix)
                    : parseBase62(s);
            if (value.signum() < 0) {
                throw new NumberFormatException("negative value: " + s);
            }
            if (value.signum() == 0) {
                return new byte[0];
            }
            byte[] array = value.toByteArray();
            if (array[0] == 0) {
                // BigInteger.toByteArray 会为正数多补一个符号位字节，去掉
                return Arrays.copyOfRange(array, 1, array.length);
            }
            return array;
        } catch (NumberFormatException e) {
            throw new BaseNDecoderException("Illegal string: " + s, e);
        }
    }

    /**
     * 16 进制字符串解码为字节数组；入参为 null 返回 null。
     *
     * @param base16Data 16 进制字符串
     * @return 解码字节数组
     * @throws BaseNDecoderException 字符串非法（含负号）时抛出
     */
    public static byte[] decodeBase16(final String base16Data) throws BaseNDecoderException {
        return BASE16.decode(base16Data);
    }

    /**
     * 字节数组编码为 16 进制数值字符串；入参为 null 返回 null。
     *
     * @param binaryData 字节数组
     * @return 16 进制字符串（前导零字节被丢弃）
     */
    public static String encodeBase16(final byte[] binaryData) {
        return BASE16.encode(binaryData);
    }

    /**
     * 36 进制字符串解码为字节数组；入参为 null 返回 null。
     *
     * @param base36Data 36 进制字符串
     * @return 解码字节数组
     * @throws BaseNDecoderException 字符串非法（含负号）时抛出
     */
    public static byte[] decodeBase36(final String base36Data) throws BaseNDecoderException {
        return BASE36.decode(base36Data);
    }

    /**
     * 字节数组编码为 36 进制数值字符串；入参为 null 返回 null。
     *
     * @param binaryData 字节数组
     * @return 36 进制字符串（前导零字节被丢弃）
     */
    public static String encodeBase36(final byte[] binaryData) {
        return BASE36.encode(binaryData);
    }

    /**
     * 62 进制字符串解码为字节数组；入参为 null 返回 null。
     *
     * @param base62Data 62 进制字符串（0-9 a-z A-Z）
     * @return 解码字节数组
     * @throws BaseNDecoderException 字符串非法时抛出
     */
    public static byte[] decodeBase62(final String base62Data) throws BaseNDecoderException {
        return BASE62.decode(base62Data);
    }

    /**
     * 字节数组编码为 62 进制数值字符串；入参为 null 返回 null。
     *
     * @param binaryData 字节数组
     * @return 62 进制字符串（前导零字节被丢弃）
     */
    public static String encodeBase62(final byte[] binaryData) {
        return BASE62.encode(binaryData);
    }

    /**
     * 大整数的 62 进制表示（BigInteger.toString 只支持到 36 进制）。
     */
    static String toStringInBase62(BigInteger value) {
        if (value.signum() == 0) {
            return "0";
        }
        BigInteger remaining = value;
        BigInteger base = BigInteger.valueOf(62);
        StringBuilder builder = new StringBuilder();
        while (remaining.signum() > 0) {
            BigInteger[] divideAndRemainder = remaining.divideAndRemainder(base);
            builder.append(BASE62_DIGITS[divideAndRemainder[1].intValue()]);
            remaining = divideAndRemainder[0];
        }
        return builder.reverse().toString();
    }

    /**
     * 解析 62 进制字符串（0-9 a-z A-Z），非法字符抛 NumberFormatException。
     */
    static BigInteger parseBase62(String s) {
        if (s.isEmpty()) {
            throw new NumberFormatException("empty string");
        }
        BigInteger result = BigInteger.ZERO;
        BigInteger base = BigInteger.valueOf(62);
        for (int i = 0; i < s.length(); i++) {
            int digit = base62Digit(s.charAt(i));
            if (digit < 0) {
                throw new NumberFormatException("invalid digit '" + s.charAt(i) + "' at index " + i);
            }
            result = result.multiply(base).add(BigInteger.valueOf(digit));
        }
        return result;
    }

    private static int base62Digit(char c) {
        if (c >= '0' && c <= '9') {
            return c - '0';
        }
        if (c >= 'a' && c <= 'z') {
            return c - 'a' + 10;
        }
        if (c >= 'A' && c <= 'Z') {
            return c - 'A' + 36;
        }
        return -1;
    }

}
