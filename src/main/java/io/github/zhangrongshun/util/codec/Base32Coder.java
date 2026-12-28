package io.github.zhangrongshun.util.codec;

import org.apache.commons.codec.binary.Base32;

/**
 * Base32 编解码工具，基于 commons-codec。
 *
 * <p>提供标准 RFC 4648 字母表（A-Z2-7）与 Extended Hex 变体（0-9A-V）两种。</p>
 */
public final class Base32Coder {

    /** 标准 Base32（A-Z2-7）。 */
    private static final Base32 BASE32 = new Base32(false);

    /** Base32Hex 变体（0-9A-V）。 */
    private static final Base32 BASE32_HEX = new Base32(true);

    private Base32Coder() {
    }

    /**
     * 标准字母表编码为大写。
     *
     * @param bytes 字节数组；null 返回 null
     * @return Base32 字符串
     */
    public static String encode(byte[] bytes) {
        return encode(bytes, false, false);
    }

    /**
     * 标准字母表编码，可选小写输出。
     *
     * @param bytes      字节数组；null 返回 null
     * @param toLowerCase true 输出小写
     * @return Base32 字符串
     */
    public static String encode(byte[] bytes, boolean toLowerCase) {
        return encode(bytes, false, toLowerCase);
    }

    /**
     * Extended Hex 变体字母表编码为大写。
     *
     * @param bytes 字节数组；null 返回 null
     * @return Base32Hex 字符串
     */
    public static String encodeHex(byte[] bytes) {
        return encode(bytes, true, false);
    }

    /**
     * Extended Hex 变体字母表编码，可选小写输出。
     *
     * @param bytes      字节数组；null 返回 null
     * @param toLowerCase true 输出小写
     * @return Base32Hex 字符串
     */
    public static String encodeHex(byte[] bytes, boolean toLowerCase) {
        return encode(bytes, true, toLowerCase);
    }

    /**
     * 编码为指定字母表的字符串。
     *
     * @param bytes      字节数组；null 返回 null
     * @param useHex     true 使用 Extended Hex 变体（0-9A-V），false 使用标准字母表（A-Z2-7）
     * @param toLowerCase true 输出小写
     * @return Base32 / Base32Hex 字符串
     */
    public static String encode(byte[] bytes, boolean useHex, boolean toLowerCase) {
        if (bytes == null) {
            return null;
        }
        Base32 base32 = useHex ? BASE32_HEX : BASE32;
        String s = base32.encodeAsString(bytes);
        if (toLowerCase) {
            return s.toLowerCase();
        }
        return s;
    }

    /**
     * 标准字母表解码。
     *
     * @param base32String Base32 字符串；null 返回 null
     * @return 解码字节数组
     */
    public static byte[] decode(String base32String) {
        return decode(base32String, false);
    }

    /**
     * Extended Hex 变体字母表解码。
     *
     * @param base32String Base32Hex 字符串；null 返回 null
     * @return 解码字节数组
     */
    public static byte[] decodeHex(String base32String) {
        return decode(base32String, true);
    }

    /**
     * 解码指定字母表的字符串。
     *
     * @param base32String 编码字符串；null 返回 null
     * @param useHex       true 使用 Extended Hex 变体（0-9A-V），false 使用标准字母表（A-Z2-7）
     * @return 解码字节数组
     */
    public static byte[] decode(String base32String, boolean useHex) {
        if (base32String == null) {
            return null;
        }
        Base32 base32 = useHex ? BASE32_HEX : BASE32;
        return base32.decode(base32String);
    }

}
