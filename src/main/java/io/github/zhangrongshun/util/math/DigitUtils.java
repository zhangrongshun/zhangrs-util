package io.github.zhangrongshun.util.math;

/**
 * long 与各进制（2-62）字符串互转工具。
 *
 * <p>字母表与 {@link LongRadixConverter} 小写优先模式一致：0-9、a-z（10-35）、A-Z（36-61）。
 * radix ≤ 36 时与 JDK {@link Long#toString(long, int)} / {@link Long#parseLong(String, int)} 完全兼容；
 * radix &gt; 36 时 a-z、A-Z 均有效（A-Z 表示 36-61，与 36 进制以下的大写语义不同）。</p>
 */
public final class DigitUtils {

    private DigitUtils() {
    }

    private static final int MIN_RADIX = 2;
    private static final int MAX_RADIX = 62;
    private static final int JDK_MAX_RADIX = 36;

    /**
     * long 转指定进制字符串（负数带 '-' 前缀）。
     *
     * @param l     数值
     * @param radix 进制，2~62
     * @return 进制字符串
     * @throws IllegalArgumentException radix 不在 [2, 62] 范围内
     */
    public static String toString(long l, int radix) {
        if (radix < MIN_RADIX || radix > MAX_RADIX) {
            throw new IllegalArgumentException("Invalid radix: " + radix);
        }
        if (radix <= JDK_MAX_RADIX) {
            return Long.toString(l, radix);
        }
        int maxLength = 65;
        char[] buf = new char[maxLength];
        int charPos = maxLength - 1;
        boolean negative = (l < 0);
        if (!negative) {
            l = -l;
        }
        while (l <= -radix) {
            buf[charPos--] = toChar((int) (-(l % radix)), radix);
            l = l / radix;
        }
        buf[charPos] = toChar((int) (-l), radix);
        if (negative) {
            buf[--charPos] = '-';
        }
        return new String(buf, charPos, maxLength - charPos);
    }

    /**
     * 指定进制字符串转 long，与 {@link #toString(long, int)} 互逆。
     *
     * @param s     进制字符串
     * @param radix 进制，2~62
     * @return 解析出的 long 值
     * @throws NumberFormatException 字符串为 null/空、含非法字符或超出 long 范围时抛出
     */
    public static long parseLong(String s, int radix) {
        if (radix < MIN_RADIX || radix > MAX_RADIX) {
            throw new IllegalArgumentException("Invalid radix: " + radix);
        }
        if (radix <= JDK_MAX_RADIX) {
            return Long.parseLong(s, radix);
        }
        if (s == null || s.isEmpty()) {
            throw new NumberFormatException("Cannot parse: " + s);
        }
        boolean negative = false;
        int i = 0;
        char first = s.charAt(0);
        if (first == '-' || first == '+') {
            negative = (first == '-');
            i = 1;
            if (i == s.length()) {
                throw new NumberFormatException("Cannot parse: " + s);
            }
        }
        long limit = negative ? Long.MIN_VALUE : -Long.MAX_VALUE;
        long multMin = limit / radix;
        long result = 0;
        for (; i < s.length(); i++) {
            int digit = digit(s.charAt(i), radix);
            if (digit < 0 || result < multMin) {
                throw new NumberFormatException("Cannot parse: " + s);
            }
            result *= radix;
            if (result < limit + digit) {
                throw new NumberFormatException("Cannot parse: " + s);
            }
            result -= digit;
        }
        return negative ? result : -result;
    }

    /**
     * 字符转数字：'0'-'9' → 0-9，'a'-'z' → 10-35，'A'-'Z' → 36-61；不在字母表内返回 -1。
     */
    private static int digit(char c, int radix) {
        int v;
        if (c >= '0' && c <= '9') {
            v = c - '0';
        } else if (c >= 'a' && c <= 'z') {
            v = c - 'a' + 10;
        } else if (c >= 'A' && c <= 'Z') {
            v = c - 'A' + 36;
        } else {
            return -1;
        }
        return v < radix ? v : -1;
    }

    private static char toChar(int digit, int radix) {
        if (radix < MIN_RADIX || radix > MAX_RADIX) {
            throw new IllegalArgumentException("Invalid radix: " + radix);
        }
        if (digit >= radix || digit < 0) {
            throw new IllegalArgumentException("Invalid digit: " + digit);
        }
        if (digit < 10) {
            return (char) ('0' + digit);
        } else if (digit < 36) {
            return (char) ('a' - 10 + digit);
        } else {
            return (char) ('A' - 36 + digit);
        }
    }

}
