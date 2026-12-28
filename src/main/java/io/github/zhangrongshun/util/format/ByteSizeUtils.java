package io.github.zhangrongshun.util.format;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.Objects;

/**
 * 字节大小格式化/解析工具（1024 进制，单位 B/KB/MB/GB/TB/PB/EB）。
 *
 * <p>格式化保留 1 位小数并省略末尾的 ".0"（如 "512 B"、"1.5 KB"、"2 MB"）；
 * 解析支持可选小数、可选空格、大小写不敏感，以及 "KiB/MiB" 等 IEC 后缀与
 * 单字母缩写（"K"、"M"、"G"…，如 "2G" = 2 GiB）。无单位视为字节数。</p>
 */
public final class ByteSizeUtils {

    private static final String[] UNITS = {"B", "KB", "MB", "GB", "TB", "PB", "EB"};

    private ByteSizeUtils() {
    }

    /**
     * 格式化为人类可读的大小。
     *
     * <p>小于 1 KB 的显示整数字节数（"512 B"）；其余取最大的整单位并保留 1 位小数
     * （"1.5 KB"、"2 MB"），四舍五入可能进位到上一单位（如 1048575 显示为 "1 MB"）。</p>
     *
     * @param bytes 字节数，可为负（输出加 '-' 前缀）
     * @return 形如 "512 B"、"1.5 KB" 的字符串
     */
    public static String format(long bytes) {
        String sign = bytes < 0 ? "-" : "";
        // double 运算避免 Math.abs(Long.MIN_VALUE) 溢出；EB 级别的精度损失被小数舍入掩盖
        double size = Math.abs((double) bytes);
        int unit = 0;
        while (size >= 1024 && unit < UNITS.length - 1) {
            size /= 1024;
            unit++;
        }
        if (unit == 0) {
            return sign + (long) size + " " + UNITS[0];
        }
        double rounded = Math.round(size * 10) / 10.0;
        if (rounded >= 1024 && unit < UNITS.length - 1) {
            rounded /= 1024;
            unit++;
        }
        if (rounded == Math.rint(rounded)) {
            return sign + (long) rounded + " " + UNITS[unit];
        }
        return sign + String.format(Locale.ROOT, "%.1f %s", rounded, UNITS[unit]);
    }

    /**
     * 解析字节大小字符串为字节数。
     *
     * <p>支持格式：{@code [+-]?数字[.数字]? 空格? 单位?}，单位大小写不敏感，
     * 接受 B、KB/KiB/K、MB/MiB/M、GB/GiB/G、TB/TiB/T、PB/PiB/P、EB/EiB/E；
     * 无单位按字节数处理；小数部分四舍五入（HALF_UP）；超出 long 范围抛
     * {@link NumberFormatException}。</p>
     *
     * @param text 大小字符串，如 "1024"、"1.5 KB"、"2G"
     * @return 字节数
     * @throws NullPointerException  text 为 null
     * @throws NumberFormatException  格式非法或超出 long 范围
     */
    public static long parse(String text) {
        Objects.requireNonNull(text, "text");
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            throw new NumberFormatException("empty size string");
        }
        // 拆出数值部分（含符号与小数点）
        int end = 0;
        boolean negative = false;
        if (trimmed.charAt(0) == '+' || trimmed.charAt(0) == '-') {
            negative = trimmed.charAt(0) == '-';
            end = 1;
        }
        while (end < trimmed.length()
                && (Character.isDigit(trimmed.charAt(end)) || trimmed.charAt(end) == '.')) {
            end++;
        }
        String numberPart = trimmed.substring(negative || trimmed.charAt(0) == '+' ? 1 : 0, end);
        if (numberPart.isEmpty() || numberPart.equals(".")) {
            throw new NumberFormatException("no number in: " + text);
        }
        String unitPart = trimmed.substring(end).trim();
        long multiplier = multiplierFor(unitPart);
        BigDecimal number;
        try {
            number = new BigDecimal(numberPart);
        } catch (NumberFormatException e) {
            throw new NumberFormatException("invalid number in: " + text);
        }
        if (negative) {
            number = number.negate();
        }
        BigDecimal scaled = number.multiply(BigDecimal.valueOf(multiplier))
                .setScale(0, RoundingMode.HALF_UP);
        try {
            return scaled.longValueExact();
        } catch (ArithmeticException e) {
            throw new NumberFormatException("out of long range: " + text);
        }
    }

    private static long multiplierFor(String unit) {
        if (unit.isEmpty() || unit.equalsIgnoreCase("B") || unit.equalsIgnoreCase("iB")) {
            return 1L;
        }
        String normalized = unit.toUpperCase(Locale.ROOT);
        if (normalized.endsWith("IB") && normalized.length() == 3) {
            normalized = normalized.substring(0, 1);
        } else if (normalized.length() == 2 && normalized.endsWith("B")) {
            normalized = normalized.substring(0, 1);
        }
        switch (normalized) {
            case "B":
                return 1L;
            case "K":
                return 1L << 10;
            case "M":
                return 1L << 20;
            case "G":
                return 1L << 30;
            case "T":
                return 1L << 40;
            case "P":
                return 1L << 50;
            case "E":
                return 1L << 60;
            default:
                throw new NumberFormatException("unknown unit: " + unit);
        }
    }

}
