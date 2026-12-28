package io.github.zhangrongshun.util.codec;

import java.math.BigInteger;
import java.util.Arrays;

/**
 * Base58 编解码（Bitcoin 标准字母表）。
 *
 * <p>与 {@link BaseNCoder} 的"数值语义"（丢弃前导零）互补：本编码器**保留前导零字节**，
 * 每个前导 {@code 0x00} 输出一个 {@code '1'}，解码时前导 {@code '1'} 还原为前导 {@code 0x00} 字节
 * （与比特币地址的编码习惯一致，适用于哈希/字节串的紧凑表示）。</p>
 *
 * <p>字母表去掉易混淆的 {@code 0 O I l}，非法字符（含非 ASCII）抛出 {@link IllegalArgumentException}。
 * 与 {@link HexUtils} 一样属于"位对齐"编解码，而非 {@link BaseNCoder} 的数值表示。</p>
 */
public final class Base58Coder {

    /** Bitcoin 标准字母表：去掉了易混淆的 0、O、I、l。 */
    public static final String ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";

    private static final char[] ALPHABET_CHARS = ALPHABET.toCharArray();
    private static final int[] REVERSE = new int[128];

    static {
        Arrays.fill(REVERSE, -1);
        for (int i = 0; i < ALPHABET_CHARS.length; i++) {
            REVERSE[ALPHABET_CHARS[i]] = i;
        }
    }

    private Base58Coder() {
    }

    /**
     * 编码字节数组为 Base58 字符串（保留前导零字节）。
     *
     * @param data 字节数组；null 返回 null
     * @return Base58 字符串
     */
    public static String encode(byte[] data) {
        if (data == null) {
            return null;
        }
        int leadingZeros = 0;
        while (leadingZeros < data.length && data[leadingZeros] == 0) {
            leadingZeros++;
        }
        BigInteger value = new BigInteger(1, data);
        BigInteger base = BigInteger.valueOf(58);
        StringBuilder digits = new StringBuilder();
        while (value.signum() > 0) {
            BigInteger[] qr = value.divideAndRemainder(base);
            digits.append(ALPHABET_CHARS[qr[1].intValue()]);
            value = qr[0];
        }
        StringBuilder out = new StringBuilder(leadingZeros + digits.length());
        for (int i = 0; i < leadingZeros; i++) {
            out.append('1');
        }
        return out.append(digits.reverse()).toString();
    }

    /**
     * 解码 Base58 字符串为字节数组（前导 '1' 还原为前导 0x00 字节）。
     *
     * @param encoded Base58 字符串；null 返回 null
     * @return 字节数组
     * @throws IllegalArgumentException 包含非法字符时抛出
     */
    public static byte[] decode(String encoded) {
        if (encoded == null) {
            return null;
        }
        int leadingOnes = 0;
        while (leadingOnes < encoded.length() && encoded.charAt(leadingOnes) == '1') {
            leadingOnes++;
        }
        BigInteger value = BigInteger.ZERO;
        BigInteger base = BigInteger.valueOf(58);
        for (int i = 0; i < encoded.length(); i++) {
            char c = encoded.charAt(i);
            int digit = c < REVERSE.length ? REVERSE[c] : -1;
            if (digit < 0) {
                throw new IllegalArgumentException("Invalid Base58 character '" + c + "'");
            }
            value = value.multiply(base).add(BigInteger.valueOf(digit));
        }
        byte[] bytes = value.signum() == 0 ? new byte[0] : value.toByteArray();
        // BigInteger.toByteArray 在最高位为 1 时补一个 0x00 符号字节，去掉它
        if (bytes.length > 1 && bytes[0] == 0) {
            bytes = Arrays.copyOfRange(bytes, 1, bytes.length);
        }
        byte[] out = new byte[leadingOnes + bytes.length];
        System.arraycopy(bytes, 0, out, leadingOnes, bytes.length);
        return out;
    }
}
