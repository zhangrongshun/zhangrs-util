package io.github.zhangrongshun.util.time;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TimeUtilsTest {

    @Test
    void formatMillisProducesIso8601() {
        assertEquals("1970-01-01T00:00:00Z", TimeUtils.formatMillis(0));
        assertEquals("2009-02-13T23:31:30.123Z", TimeUtils.formatMillis(1234567890123L));
        // 已知值：2024-01-01T00:00:00Z 的 epoch 毫秒
        assertEquals("2024-01-01T00:00:00Z", TimeUtils.formatMillis(1704067200000L));
    }

    @Test
    void parseInstantRoundTrips() {
        long epoch = 1234567890123L;
        assertEquals(epoch, TimeUtils.parseInstant(TimeUtils.formatMillis(epoch)));
        // 已知值：2026-12-28T08:00:00Z 的 epoch 毫秒（UTC）
        long known = TimeUtils.parseInstant("2026-12-28T08:00:00Z");
        assertEquals(TimeUtils.formatMillis(known), "2026-12-28T08:00:00Z");
        assertTrue(known > 0);
    }

    @Test
    void humanizeDurationZeroAndParts() {
        assertEquals("0毫秒", TimeUtils.humanizeDuration(Duration.ZERO));
        assertEquals("500毫秒", TimeUtils.humanizeDuration(Duration.ofMillis(500)));
        assertEquals("1秒", TimeUtils.humanizeDuration(Duration.ofSeconds(1)));
        assertEquals("1小时 1分 1秒", TimeUtils.humanizeDuration(Duration.ofSeconds(3661)));
        assertEquals("1秒 500毫秒", TimeUtils.humanizeDuration(Duration.ofMillis(1500)));
    }

    @Test
    void humanizeDurationDaysAndZeroPartsOmitted() {
        // 7203 秒 = 2 小时 0 分 3 秒 → 0 分被省略
        assertEquals("1天 2小时 3秒",
                TimeUtils.humanizeDuration(Duration.ofDays(1).plusSeconds(7203)));
        assertEquals("1000天", TimeUtils.humanizeDuration(Duration.ofDays(1000)));
        assertEquals("2分", TimeUtils.humanizeDuration(Duration.ofSeconds(120)));
    }

    @Test
    void humanizeDurationNegativeAndOverflowSafe() {
        assertEquals("-1分 30秒", TimeUtils.humanizeDuration(Duration.ofSeconds(-90)));
        // 巨大时长不溢出（用 toDays 而非 toMillis）
        assertEquals("100000天", TimeUtils.humanizeDuration(Duration.ofDays(100000)));
    }

    @Test
    void humanizeMillisDelegates() {
        assertEquals("1小时 1分 1秒", TimeUtils.humanizeMillis(3661000));
        assertEquals("500毫秒", TimeUtils.humanizeMillis(500));
    }

    @Test
    void nullDurationRejected() {
        assertThrows(NullPointerException.class, () -> TimeUtils.humanizeDuration(null));
    }
}
