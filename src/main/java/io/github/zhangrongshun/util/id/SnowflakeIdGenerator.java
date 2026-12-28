package io.github.zhangrongshun.util.id;

import java.util.Objects;
import java.util.function.LongSupplier;

/**
 * 雪花算法 ID 生成器（Twitter Snowflake 变体）。
 *
 * <p>64 位布局：1 位符号位（恒 0）+ 41 位毫秒时间戳（相对 epoch）+ 10 位机器 ID + 12 位序列号：</p>
 * <ul>
 *     <li>41 位时间戳自 epoch（默认 2020-01-01T00:00:00Z）起可用约 69 年，超出抛 {@link IllegalStateException}；</li>
 *     <li>10 位机器 ID 取值 0~1023，不同实例必须配置不同值；</li>
 *     <li>12 位序列号支持单机每毫秒 4096 个 ID，同一毫秒内超出时抛 {@link IllegalStateException}
 *         （不隐式等待下一毫秒，避免在时钟注入场景下自旋）；</li>
 *     <li>检测到时钟回拨时抛 {@link IllegalStateException}。</li>
 * </ul>
 *
 * <p>线程安全（{@link #nextId()} 同步）；时间源可注入（{@link LongSupplier}），便于测试。
 * 同一毫秒内生成的 ID 严格递增。</p>
 */
public class SnowflakeIdGenerator {

    /** 默认纪元：2020-01-01T00:00:00Z（毫秒）。 */
    public static final long DEFAULT_EPOCH = 1577836800000L;

    private static final int MACHINE_ID_BITS = 10;
    private static final int SEQUENCE_BITS = 12;
    static final long MAX_MACHINE_ID = (1L << MACHINE_ID_BITS) - 1;
    static final long MAX_SEQUENCE = (1L << SEQUENCE_BITS) - 1;
    private static final int TIMESTAMP_SHIFT = MACHINE_ID_BITS + SEQUENCE_BITS;
    private static final int MACHINE_ID_SHIFT = SEQUENCE_BITS;

    private final long epoch;
    private final long machineId;
    private final LongSupplier clock;

    private long lastTimestamp = -1L;
    private long sequence;

    /**
     * 使用默认纪元（2020-01-01T00:00:00Z）与系统时钟。
     *
     * @param machineId 机器 ID，0~1023
     */
    public SnowflakeIdGenerator(long machineId) {
        this(machineId, DEFAULT_EPOCH);
    }

    /**
     * 使用自定义纪元与系统时钟构造。
     *
     * @param machineId 机器 ID，0~1023
     * @param epoch      纪元（毫秒，通常为常量如 2020-01-01T00:00:00Z），必须为非负且不晚于当前时间
     */
    public SnowflakeIdGenerator(long machineId, long epoch) {
        this(machineId, epoch, System::currentTimeMillis);
    }

    SnowflakeIdGenerator(long machineId, long epoch, LongSupplier clock) {
        if (machineId < 0 || machineId > MAX_MACHINE_ID) {
            throw new IllegalArgumentException("machineId must be in [0, " + MAX_MACHINE_ID + "]: " + machineId);
        }
        if (epoch < 0) {
            throw new IllegalArgumentException("epoch must be >= 0: " + epoch);
        }
        this.machineId = machineId;
        this.epoch = epoch;
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * 生成下一个 ID。
     *
     * @return 64 位雪花 ID
     * @throws IllegalStateException 同一毫秒内序列号溢出、时钟回拨或时间戳超出 41 位时抛出
     */
    public synchronized long nextId() {
        long now = clock.getAsLong();
        if (now < lastTimestamp) {
            throw new IllegalStateException("Clock moved backwards by " + (lastTimestamp - now)
                    + "ms; last timestamp=" + lastTimestamp + ", now=" + now);
        }
        long delta = now - epoch;
        if (delta < 0 || (delta >>> 41) != 0) {
            throw new IllegalStateException("Timestamp out of 41-bit range since epoch: delta=" + delta);
        }
        if (now == lastTimestamp) {
            if (sequence == MAX_SEQUENCE) {
                throw new IllegalStateException("Sequence overflow within one millisecond: "
                        + MAX_SEQUENCE + " ids already generated at " + now);
            }
            sequence++;
        } else {
            sequence = 0;
        }
        lastTimestamp = now;
        return (delta << TIMESTAMP_SHIFT) | (machineId << MACHINE_ID_SHIFT) | sequence;
    }

    /**
     * 机器 ID。
     *
     * @return 机器 ID
     */
    public long getMachineId() {
        return machineId;
    }

    /**
     * 纪元（毫秒）。
     *
     * @return 纪元毫秒数
     */
    public long getEpoch() {
        return epoch;
    }

}
