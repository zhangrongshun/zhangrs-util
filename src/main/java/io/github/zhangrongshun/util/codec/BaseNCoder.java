package io.github.zhangrongshun.util.codec;

import io.github.zhangrongshun.util.codec.exception.BaseNDecoderException;

import java.math.BigInteger;
import java.util.Arrays;

/**
 * 基于 {@link BigInteger} 的数值进制编码器。
 *
 * <p>与 Base16/Base32/Base64 等「位对齐」编码不同，此编码把整个字节数组当作一个无符号大整数的数值表示：
 * 前导零字节会被丢弃，解码结果不会还原前导 0x00；高位字节不受符号位影响，可完整往返。</p>
 */
public class BaseNCoder {

    private static final BaseNCoder BASE16 = new BaseNCoder(16);
    private static final BaseNCoder BASE36 = new BaseNCoder(36);

    private final int radix;

    private BaseNCoder(int radix) {
        this.radix = radix;
    }

    private String encode(byte[] bytes) {
        if (bytes == null) {
            return null;
        }
        return new BigInteger(1, bytes).toString(radix);
    }

    private byte[] decode(String s) throws BaseNDecoderException {
        if (s == null) {
            return null;
        }
        try {
            BigInteger value = new BigInteger(s, radix);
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

    public static byte[] decodeBase16(final String base16Data) throws BaseNDecoderException {
        return BASE16.decode(base16Data);
    }

    public static String encodeBase16(final byte[] binaryData) {
        return BASE16.encode(binaryData);
    }

    public static byte[] decodeBase36(final String base36Data) throws BaseNDecoderException {
        return BASE36.decode(base36Data);
    }

    public static String encodeBase36(final byte[] binaryData) {
        return BASE36.encode(binaryData);
    }

}
