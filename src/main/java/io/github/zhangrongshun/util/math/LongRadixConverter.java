package io.github.zhangrongshun.util.math;

import java.lang.reflect.Field;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * long 转各进制字符串工具。
 *
 * <p>支持 16/36/62 进制 × 大小写优先两种字母表，字母表顺序：</p>
 * <ul>
 *     <li>0-9：数字</li>
 *     <li>10-35：小写优先为 a-z，大写优先为 A-Z</li>
 *     <li>36-61（仅 62 进制）：小写优先为 A-Z，大写优先为 a-z</li>
 * </ul>
 *
 * <p>{@link #toString(long, int)} 支持定长输出：不足 length 时左侧补 '0'（负数补在负号之后）；
 * 超过 length 时保留低位数字（可能丢弃负号与高位数字，调用方需保证长度充足）。</p>
 *
 * <p>算法参考 JDK {@link Long#toString(long, int)} 的负数域取模实现（避免 {@code Long.MIN_VALUE} 溢出），
 * 并反射探测 JDK 9+ 的 compact strings（{@code String.value} 为 {@code byte[]}），选择 ISO-8859-1 零拷贝构造路径。</p>
 */
public enum LongRadixConverter {

    /** 16 进制，小写 a-f。 */
    BASE16_LOWERCASE_PRIORITY(16, CasePriority.LOWERCASE_PRIORITY),
    /** 16 进制，大写 A-F。 */
    BASE16_UPPERCASE_PRIORITY(16, CasePriority.UPPERCASE_PRIORITY),
    /** 36 进制，10-35 为小写 a-z。 */
    BASE36_LOWERCASE_PRIORITY(36, CasePriority.LOWERCASE_PRIORITY),
    /** 36 进制，10-35 为大写 A-Z。 */
    BASE36_UPPERCASE_PRIORITY(36, CasePriority.UPPERCASE_PRIORITY),
    /** 62 进制，10-35 为小写 a-z、36-61 为大写 A-Z。 */
    BASE62_LOWERCASE_PRIORITY(62, CasePriority.LOWERCASE_PRIORITY),
    /** 62 进制，10-35 为大写 A-Z、36-61 为小写 a-z。 */
    BASE62_UPPERCASE_PRIORITY(62, CasePriority.UPPERCASE_PRIORITY);

    private static final char CASE_MASK = 0x20;
    private static final int BYTE_TO_CHAR_MASK = 0xFF;
    private static final int NO_FIXED_LENGTH = -1;

    private static boolean compactStrings;

    static {
        boolean flag = false;
        try {
            Field valueField = String.class.getDeclaredField("value");
            flag = byte[].class.equals(valueField.getType());
        } catch (NoSuchFieldException ignored) {
        }
        compactStrings = flag;
    }

    /**
     * 测试专用：当前是否走 compact strings（{@code String.value} 为 {@code byte[]}，JDK 9+）路径。
     *
     * @return true 表示 {@link #toString(long, int)} 走 {@code toString1}
     */
    static boolean isCompactStrings() {
        return compactStrings;
    }

    /**
     * 测试专用：覆盖 compact strings 探测结果，用于在单一 JDK 上同时验证
     * {@code toString1}（compact，JDK 9+）与 {@code toString2}（char[]，JDK 8）两条实现路径。
     *
     * @param value 是否走 compact strings 路径
     */
    static void setCompactStringsForTest(boolean value) {
        compactStrings = value;
    }

    private final int radix;
    private final byte[] digits;
    private final CasePriority mode;
    private final int maxLength;

    LongRadixConverter(int radix, CasePriority mode) {
        if (radix < 2 || radix > 62) {
            throw new IllegalArgumentException("Invalid radix: " + radix);
        }
        this.radix = radix;
        // mode 必须先于 initDigits() 赋值：字母表按 mode 生成
        // （原实现顺序相反，UPPERCASE_PRIORITY 常量的字母表实际从未生效）
        this.mode = mode;
        this.digits = initDigits();
        this.maxLength = maxDigits(radix) + 1; // +1 给负号留位
    }

    /**
     * Long.MAX_VALUE 在指定进制下的位数。
     */
    private static int maxDigits(int radix) {
        long value = Long.MAX_VALUE;
        int digits = 0;
        while (value > 0) {
            value /= radix;
            digits++;
        }
        return digits;
    }

    private byte[] initDigits() {
        byte[] digits = new byte[radix];
        for (int i = 0; i < radix; i++) {
            digits[i] = forDigit(i);
        }
        return digits;
    }

    /**
     * 不定长转换（负数带 '-' 前缀）。
     *
     * @param i 数值
     * @return 进制字符串
     */
    public String toString(long i) {
        return toString(i, NO_FIXED_LENGTH);
    }

    /**
     * 定长转换：不足 length 时左侧补 '0'（负数补在负号之后）；超过 length 时保留低位数字
     * （可能丢弃负号与高位数字，调用方需保证长度充足）。
     *
     * @param l      数值
     * @param length 期望长度；负数表示不定长
     * @return 进制字符串
     */
    public String toString(long l, int length) {
        if (compactStrings) {
            return toString1(l, length);
        }
        return toString2(l, length);
    }

    private String toString2(long l, int length) {
        char[] buf = new char[maxLength];
        int charPos = maxLength - 1;
        boolean negative = (l < 0);
        if (!negative) {
            l = -l;
        }
        while (l <= -radix) {
            buf[charPos--] = (char) (digits[(int) (-(l % radix))] & BYTE_TO_CHAR_MASK);
            l = l / radix;
        }
        buf[charPos] = (char) (digits[(int) (-l)] & BYTE_TO_CHAR_MASK);
        if (negative) {
            buf[--charPos] = '-';
        }
        int srcLength = maxLength - charPos;
        if (length < 0 || srcLength == length) {
            return new String(buf, charPos, srcLength);
        }
        if (srcLength > length) {
            return new String(buf, maxLength - length, length);
        }
        int repeat = length - srcLength;
        char[] newBuf = new char[length];
        int offset = negative ? 1 : 0;
        if (negative) {
            newBuf[0] = '-';
        }
        int toIndex = repeat + offset;
        Arrays.fill(newBuf, offset, toIndex, (char) digits[0]);
        System.arraycopy(buf, (buf.length - srcLength + offset), newBuf, toIndex, (srcLength - offset));
        return new String(newBuf);
    }

    private String toString1(long l, int length) {
        byte[] buf = new byte[maxLength];
        int charPos = maxLength - 1;
        boolean negative = (l < 0);
        if (!negative) {
            l = -l;
        }
        while (l <= -radix) {
            buf[charPos--] = digits[(int) (-(l % radix))];
            l = l / radix;
        }
        buf[charPos] = digits[(int) (-l)];
        if (negative) {
            buf[--charPos] = '-';
        }
        int srcLength = maxLength - charPos;
        Charset iso88591 = StandardCharsets.ISO_8859_1;
        if (length < 0 || srcLength == length) {
            return new String(buf, charPos, srcLength, iso88591);
        }
        if (srcLength > length) {
            return new String(buf, maxLength - length, length, iso88591);
        }
        int repeat = length - srcLength;
        byte[] newBuf = new byte[length];
        int offset = negative ? 1 : 0;
        if (negative) {
            newBuf[0] = '-';
        }
        int toIndex = repeat + offset;
        Arrays.fill(newBuf, offset, toIndex, digits[0]);
        System.arraycopy(buf, (buf.length - srcLength + offset), newBuf, toIndex, (srcLength - offset));
        return new String(newBuf, iso88591);
    }

    private byte forDigit(int digit) {
        if (digit < 10) {
            return (byte) (digit + '0');
        }
        char firstLetter = mode == CasePriority.UPPERCASE_PRIORITY ? 'A' : 'a';
        if (digit < 36) {
            return (byte) (digit - 10 + firstLetter);
        }
        return (byte) (digit - 36 + (firstLetter ^ CASE_MASK));
    }

    /**
     * 字母表大小写优先级（10-35 与 36-61 两段字母的先后顺序）。
     */
    enum CasePriority {

        /** 先小写 a-z，后大写 A-Z。 */
        LOWERCASE_PRIORITY,

        /** 先大写 A-Z，后小写 a-z。 */
        UPPERCASE_PRIORITY
    }

}
