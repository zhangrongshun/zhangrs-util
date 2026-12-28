package io.github.zhangrongshun.util.id;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.function.LongSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SnowflakeIdGeneratorTest {

    /** 可手动推进的假时钟（毫秒）。 */
    private static final class MutableClock implements LongSupplier {

        long now;

        MutableClock(long start) {
            this.now = start;
        }

        @Override
        public long getAsLong() {
            return now;
        }
    }

    @Test
    void rejectsInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> new SnowflakeIdGenerator(-1));
        assertThrows(IllegalArgumentException.class, () -> new SnowflakeIdGenerator(1024));
        assertThrows(IllegalArgumentException.class, () -> new SnowflakeIdGenerator(1, -1));
        assertThrows(NullPointerException.class,
                () -> new SnowflakeIdGenerator(1, 0, null));
    }

    @Test
    void generatesExpectedBitLayout() {
        MutableClock clock = new MutableClock(1_000_000L);
        SnowflakeIdGenerator generator = new SnowflakeIdGenerator(5, 0, clock);

        long first = generator.nextId();
        assertEquals(1_000_000L, first >>> 22);          // 41 位时间戳
        assertEquals(5L, (first >>> 12) & 1023);         // 10 位机器 ID
        assertEquals(0L, first & 4095);                  // 首个 ID 序列号为 0
        assertTrue(first >= 0);                          // 符号位为 0

        long second = generator.nextId();
        assertEquals(1L, second & 4095);                 // 同一毫秒内序列号递增
    }

    @Test
    void idsAreStrictlyIncreasingAndUniqueWithinSameMillisecond() {
        MutableClock clock = new MutableClock(2_000_000L);
        SnowflakeIdGenerator generator = new SnowflakeIdGenerator(1, 0, clock);
        Set<Long> seen = new HashSet<>();
        long previous = generator.nextId();
        seen.add(previous);
        for (int i = 1; i < 4_000; i++) {
            long current = generator.nextId();
            assertTrue(current > previous, "id not increasing at " + i + ": " + previous + " -> " + current);
            seen.add(current);
            previous = current;
        }
        assertEquals(4_000, seen.size());
    }

    @Test
    void sequenceOverflowThrowsThenRecoversNextMillisecond() {
        MutableClock clock = new MutableClock(3_000_000L);
        SnowflakeIdGenerator generator = new SnowflakeIdGenerator(2, 0, clock);

        for (int i = 0; i < 4096; i++) {
            generator.nextId();
        }
        // 同一毫秒的第 4097 个 ID 被拒绝
        assertThrows(IllegalStateException.class, generator::nextId);

        // 时间推进到下一毫秒后恢复
        clock.now++;
        long id = generator.nextId();
        assertEquals(0L, id & 4095);
        assertEquals(3_000_001L, id >>> 22);
    }

    @Test
    void clockBackwardsThrows() {
        MutableClock clock = new MutableClock(4_000_000L);
        SnowflakeIdGenerator generator = new SnowflakeIdGenerator(1, 0, clock);
        generator.nextId();
        clock.now--;
        IllegalStateException thrown = assertThrows(IllegalStateException.class, generator::nextId);
        assertTrue(thrown.getMessage().contains("backwards"), thrown.getMessage());
        // 时钟追回并超过后恢复
        clock.now += 10;
        generator.nextId();
    }

    @Test
    void timestampBeyond41BitsThrows() {
        MutableClock clock = new MutableClock(0L);
        SnowflakeIdGenerator generator = new SnowflakeIdGenerator(1, 0, clock);
        // 2^42 毫秒超出 41 位
        clock.now = 1L << 42;
        assertThrows(IllegalStateException.class, generator::nextId);
        // 纪元晚于当前时间同样拒绝
        SnowflakeIdGenerator futureEpoch = new SnowflakeIdGenerator(1, 5_000L, clock);
        assertThrows(IllegalStateException.class, futureEpoch::nextId);
    }

    @Test
    void differentMachineIdsProduceDistinctIds() {
        MutableClock clock = new MutableClock(5_000_000L);
        SnowflakeIdGenerator generatorA = new SnowflakeIdGenerator(7, 0, clock);
        SnowflakeIdGenerator generatorB = new SnowflakeIdGenerator(8, 0, clock);
        long a = generatorA.nextId();
        long b = generatorB.nextId();
        assertNotEquals(a, b);
        assertEquals(7L, (a >>> 12) & 1023);
        assertEquals(8L, (b >>> 12) & 1023);
    }

    @Test
    void gettersExposeConfiguration() {
        SnowflakeIdGenerator generator = new SnowflakeIdGenerator(3, 1577836800000L);
        assertEquals(3L, generator.getMachineId());
        assertEquals(SnowflakeIdGenerator.DEFAULT_EPOCH, generator.getEpoch());
    }

    @Test
    void partsDecodeGeneratedId() {
        MutableClock clock = new MutableClock(1_000_000L);
        SnowflakeIdGenerator generator = new SnowflakeIdGenerator(5, 500L, clock);

        long first = generator.nextId();
        SnowflakeIdGenerator.SnowflakeParts parts = generator.parts(first);
        // 时间戳 = epoch + (now - epoch) = now，机器 ID 与序列号还原
        assertEquals(1_000_000L, parts.timestampMillis());
        assertEquals(5L, parts.machineId());
        assertEquals(0L, parts.sequence());

        // 同一毫秒第二枚 ID 的序列号为 1
        long second = generator.nextId();
        assertEquals(1L, generator.parts(second).sequence());
        assertEquals(5L, generator.parts(second).machineId());

        // 下一毫秒：时间戳推进、序列号归零
        clock.now = 1_000_001L;
        long third = generator.nextId();
        assertEquals(1_000_001L, generator.parts(third).timestampMillis());
        assertEquals(0L, generator.parts(third).sequence());

        // 手动拼装的 ID 也能解析（与 nextId 布局一致）
        long manual = (1_234L << 22) | (7L << 12) | 42L;
        SnowflakeIdGenerator.SnowflakeParts manualParts = generator.parts(manual);
        assertEquals(500L + 1_234L, manualParts.timestampMillis());
        assertEquals(7L, manualParts.machineId());
        assertEquals(42L, manualParts.sequence());
    }
}
