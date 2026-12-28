package io.github.zhangrongshun.util.codec;

/**
 * 十六进制编解码工具（字节 ↔ 十六进制字符串）。
 *
 * <p>与 {@link BaseNCoder#encodeBase16}（数值语义、丢弃前导零）不同，本类遵循常规的
 * 「位对齐」十六进制语义，<b>保留前导零字节</b>：{@code {0x00, 0x0F}} 编码为 {@code "000f"}
 * （而非 BaseNCoder 的 {@code "f"}），解码可完整往返，适用于散列摘要、密钥等定长字节场景。</p>
 *
 * <p>编码支持小写/大写两种字母表；解码大小写不敏感，并要求长度为偶数。</p>
 */
public final class HexUtils {

    private static final char[] LOWER_DIGITS = "0123456789abcdef".toCharArray();
    private static final char[] UPPER_DIGITS = "0123456789ABCDEF".toCharArray();

    private HexUtils() {
    }

    /**
     * 字节数组编码为小写十六进制字符串；入参为 null 返回 null。
     *
     * @param bytes 字节数组
     * @return 小写十六进制字符串
     */
    public static String encodeLower(byte[] bytes) {
        return encode(bytes, false);
    }

    /**
     * 字节数组编码为大写十六进制字符串；入参为 null 返回 null。
     *
     * @param bytes 字节数组
     * @return 大写十六进制字符串
     */
    public static String encodeUpper(byte[] bytes) {
        return encode(bytes, true);
    }

    /**
     * 字节数组编码为小写十六进制字符串（{@link #encodeLower(byte[])} 的别名，默认小写）。
     *
     * @param bytes 字节数组
     * @return 小写十六进制字符串
     */
    public static String encode(byte[] bytes) {
        return encode(bytes, false);
    }

    /**
     * 十六进制字符串解码为字节数组；入参为 null 返回 null。
     *
     * <p>大小写不敏感；空白或非十六进制字符、奇数长度均抛 {@link IllegalArgumentException}。</p>
     *
     * @param hex 十六进制字符串（偶数长度）
     * @return 解码字节数组
     * @throws IllegalArgumentException 长度非偶数或含非法字符时抛出
     */
    public static byte[] decode(String hex) {
        if (hex == null) {
            return null;
        }
        int length = hex.length();
        if ((length & 1) != 0) {
            throw new IllegalArgumentException("Hex string must have even length: " + length);
        }
        byte[] out = new byte[length / 2];
        for (int i = 0; i < length; i += 2) {
            int high = digit(hex.charAt(i));
            int low = digit(hex.charAt(i + 1));
            if (high < 0) {
                throw new IllegalArgumentException("Invalid hex character at index " + i + ": '" + hex.charAt(i) + "'");
            }
            if (low < 0) {
                throw new IllegalArgumentException("Invalid hex character at index " + (i + 1) + ": '" + hex.charAt(i + 1) + "'");
            }
            out[i / 2] = (byte) ((high << 4) | low);
        }
        return out;
    }

    private static String encode(byte[] bytes, boolean upper) {
        if (bytes == null) {
            return null;
        }
        char[] digits = upper ? UPPER_DIGITS : LOWER_DIGITS;
        char[] out = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int b = bytes[i] & 0xFF;
            out[i * 2] = digits[b >>> 4];
            out[i * 2 + 1] = digits[b & 0x0F];
        }
        return new String(out);
    }

    private static int digit(char c) {
        if (c >= '0' && c <= '9') {
            return c - '0';
        }
        if (c >= 'a' && c <= 'f') {
            return c - 'a' + 10;
        }
        if (c >= 'A' && c <= 'F') {
            return c - 'A' + 10;
        }
        return -1;
    }

}
