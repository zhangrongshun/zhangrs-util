package io.github.zhangrongshun.util.time;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DateUtilsTest {

    @Test
    void conversionsRoundTrip() {
        LocalDate ld = LocalDate.of(2024, 1, 15);
        assertEquals(ld, DateUtils.toLocalDate(DateUtils.toDate(ld)));

        LocalDateTime ldt = LocalDateTime.of(2024, 1, 15, 10, 30, 45);
        assertEquals(ldt, DateUtils.toLocalDateTime(DateUtils.toDate(ldt)));

        Instant instant = Instant.parse("2024-01-15T10:30:45Z");
        assertEquals(instant, DateUtils.toInstant(DateUtils.toDate(instant)));
    }

    @Test
    void formatAndParseRoundTrip() {
        LocalDateTime ldt = LocalDateTime.of(2024, 1, 15, 10, 30, 45);
        Date date = DateUtils.toDate(ldt);

        assertEquals("2024-01-15", DateUtils.formatDate(date));
        assertEquals("2024-01-15 10:30:45", DateUtils.formatDateTime(date));

        assertEquals(LocalDate.of(2024, 1, 15), DateUtils.toLocalDate(DateUtils.parseDate("2024-01-15")));
        assertEquals(ldt, DateUtils.toLocalDateTime(DateUtils.parseDateTime("2024-01-15 10:30:45")));

        // 自定义模式
        assertEquals("2024/01/15", DateUtils.format(date, "yyyy/MM/dd"));
        assertEquals(ldt, DateUtils.toLocalDateTime(DateUtils.parse("2024/01/15 10:30:45", "yyyy/MM/dd HH:mm:ss")));
    }

    @Test
    void parseIsStrict() {
        assertThrows(IllegalArgumentException.class, () -> DateUtils.parseDate("2024-13-01")); // 月 13
        assertThrows(IllegalArgumentException.class, () -> DateUtils.parseDateTime("2024-01-15 25:00:00")); // 时 25
        assertThrows(IllegalArgumentException.class, () -> DateUtils.parse("not-a-date", "yyyy-MM-dd"));
    }

    @Test
    void rejectsNull() {
        assertThrows(NullPointerException.class, () -> DateUtils.toDate((LocalDate) null));
        assertThrows(NullPointerException.class, () -> DateUtils.toDate((LocalDateTime) null));
        assertThrows(NullPointerException.class, () -> DateUtils.toDate((Instant) null));
        assertThrows(NullPointerException.class, () -> DateUtils.toLocalDate(null));
        assertThrows(NullPointerException.class, () -> DateUtils.toLocalDateTime(null));
        assertThrows(NullPointerException.class, () -> DateUtils.toInstant(null));
        assertThrows(NullPointerException.class, () -> DateUtils.format(new Date(), null));
        assertThrows(NullPointerException.class, () -> DateUtils.parse(null, "yyyy-MM-dd"));
    }
}
