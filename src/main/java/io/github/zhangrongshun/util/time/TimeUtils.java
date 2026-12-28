package io.github.zhangrongshun.util.time;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * 时间/时长工具。
 *
 * <p>提供 JDK 缺失的能力：<b>人类可读的时长</b>（{@link #humanizeDuration}，中文单位，如 "1天2小时3分"），
 * 以及 epoch 毫秒与 ISO-8601 时间字符串的互转（{@link #formatMillis} / {@link #parseInstant}）。</p>
 */
public final class TimeUtils {

    private TimeUtils() {
    }

    /**
     * epoch 毫秒转为 ISO-8601 字符串（UTC，带 'Z'，如 {@code "2026-12-28T08:00:00Z"}）。
     *
     * @param epochMillis epoch 毫秒
     * @return ISO-8601 字符串
     */
    public static String formatMillis(long epochMillis) {
        return Instant.ofEpochMilli(epochMillis).toString();
    }

    /**
     * ISO-8601 时间字符串（如 {@code "2026-12-28T08:00:00Z"}）转为 epoch 毫秒。
     *
     * @param iso8601 ISO-8601 字符串
     * @return epoch 毫秒
     * @throws java.time.format.DateTimeParseException 格式非法时抛出
     */
    public static long parseInstant(String iso8601) {
        return Instant.parse(iso8601).toEpochMilli();
    }

    /**
     * 时长转为人类可读字符串（中文单位：天/小时/分/秒/毫秒，省略零值部分）。
     *
     * <p>示例：{@code humanizeDuration(Duration.ofSeconds(3661))} 返回 {@code "1小时1分1秒"}；
     * 负数在结果前加 {@code '-'}；零时长返回 {@code "0毫秒"}。</p>
     *
     * @param duration 时长，非空
     * @return 人类可读字符串
     */
    public static String humanizeDuration(Duration duration) {
        Objects.requireNonNull(duration, "duration");
        if (duration.isNegative()) {
            return "-" + humanizeDuration(duration.negated());
        }
        long days = duration.toDays();
        Duration rest = duration.minusDays(days);
        long hours = rest.toHours();
        rest = rest.minusHours(hours);
        long minutes = rest.toMinutes();
        rest = rest.minusMinutes(minutes);
        long seconds = rest.getSeconds();
        rest = rest.minusSeconds(seconds);
        long millis = rest.toMillis();

        StringBuilder sb = new StringBuilder();
        appendPart(sb, days, "天");
        appendPart(sb, hours, "小时");
        appendPart(sb, minutes, "分");
        appendPart(sb, seconds, "秒");
        appendPart(sb, millis, "毫秒");
        return sb.length() == 0 ? "0毫秒" : sb.toString();
    }

    /**
     * 毫秒数转为人类可读字符串（等价于 {@code humanizeDuration(Duration.ofMillis(millis))}）。
     *
     * @param millis 毫秒数
     * @return 人类可读字符串
     */
    public static String humanizeMillis(long millis) {
        return humanizeDuration(Duration.ofMillis(millis));
    }

    private static void appendPart(StringBuilder sb, long value, String unit) {
        if (value != 0) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(value).append(unit);
        }
    }
}
