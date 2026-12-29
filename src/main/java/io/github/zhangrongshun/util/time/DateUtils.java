package io.github.zhangrongshun.util.time;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.Objects;

/**
 * {@link Date}（java.util.Date）与 {@code java.time} 互转、格式化/解析工具（纯 JDK）。
 *
 * <p>转换基于系统默认时区；格式化/解析用 {@link SimpleDateFormat}（每次调用新建实例，线程安全），
 * 解析严格（{@code lenient=false}），非法文本抛 {@link IllegalArgumentException}。</p>
 */
public final class DateUtils {

    /** 日期格式 {@code yyyy-MM-dd}。 */
    public static final String PATTERN_DATE = "yyyy-MM-dd";

    /** 日期时间格式 {@code yyyy-MM-dd HH:mm:ss}。 */
    public static final String PATTERN_DATETIME = "yyyy-MM-dd HH:mm:ss";

    private DateUtils() {
    }

    /** {@link LocalDate} → {@link Date}（当天 00:00，系统时区）。 */
    public static Date toDate(LocalDate date) {
        Objects.requireNonNull(date, "date");
        return Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    /** {@link LocalDateTime} → {@link Date}（系统时区）。 */
    public static Date toDate(LocalDateTime dateTime) {
        Objects.requireNonNull(dateTime, "dateTime");
        return Date.from(dateTime.atZone(ZoneId.systemDefault()).toInstant());
    }

    /** {@link Instant} → {@link Date}。 */
    public static Date toDate(Instant instant) {
        Objects.requireNonNull(instant, "instant");
        return Date.from(instant);
    }

    /** {@link Date} → {@link LocalDateTime}（系统时区）。 */
    public static LocalDateTime toLocalDateTime(Date date) {
        Objects.requireNonNull(date, "date");
        return LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault());
    }

    /** {@link Date} → {@link LocalDate}（系统时区）。 */
    public static LocalDate toLocalDate(Date date) {
        Objects.requireNonNull(date, "date");
        return toLocalDateTime(date).toLocalDate();
    }

    /** {@link Date} → {@link Instant}。 */
    public static Instant toInstant(Date date) {
        Objects.requireNonNull(date, "date");
        return date.toInstant();
    }

    /**
     * 按模式格式化日期。
     *
     * @param date    日期，非空
     * @param pattern 模式（SimpleDateFormat 语法），非空
     * @return 格式化字符串
     */
    public static String format(Date date, String pattern) {
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(pattern, "pattern");
        return new SimpleDateFormat(pattern).format(date);
    }

    /**
     * 按模式解析日期（严格，非法文本抛异常）。
     *
     * @param text    日期文本，非空
     * @param pattern 模式（SimpleDateFormat 语法），非空
     * @return 日期
     * @throws IllegalArgumentException 文本非法或与模式不匹配时抛出
     */
    public static Date parse(String text, String pattern) {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(pattern, "pattern");
        SimpleDateFormat sdf = new SimpleDateFormat(pattern);
        sdf.setLenient(false);
        try {
            return sdf.parse(text);
        } catch (ParseException e) {
            throw new IllegalArgumentException("cannot parse '" + text + "' with pattern '" + pattern + "'", e);
        }
    }

    /** 按 {@link #PATTERN_DATE} 格式化。 */
    public static String formatDate(Date date) {
        return format(date, PATTERN_DATE);
    }

    /** 按 {@link #PATTERN_DATETIME} 格式化。 */
    public static String formatDateTime(Date date) {
        return format(date, PATTERN_DATETIME);
    }

    /** 按 {@link #PATTERN_DATE} 解析（严格）。 */
    public static Date parseDate(String text) {
        return parse(text, PATTERN_DATE);
    }

    /** 按 {@link #PATTERN_DATETIME} 解析（严格）。 */
    public static Date parseDateTime(String text) {
        return parse(text, PATTERN_DATETIME);
    }
}
