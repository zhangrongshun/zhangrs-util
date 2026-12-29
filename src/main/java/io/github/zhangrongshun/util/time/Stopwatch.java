package io.github.zhangrongshun.util.time;

import java.util.Objects;
import java.util.function.LongSupplier;

/**
 * 秒表/计时器（纯 JDK，基于纳秒时钟）。
 *
 * <p>支持开始/停止/重置、累计计时与当前耗时（运行中实时、停止后冻结）。可注入纳秒时钟
 * 便于测试或使用自定义时间源（默认 {@link System#nanoTime()}）。</p>
 *
 * <pre>
 * Stopwatch sw = Stopwatch.createStarted();
 * doWork();
 * sw.stop();
 * long ms = sw.elapsedMillis();
 * </pre>
 */
public final class Stopwatch {

    private final LongSupplier nanoTime;
    private long elapsedNanos;
    private long startNanos;
    private boolean running;

    private Stopwatch(LongSupplier nanoTime) {
        this.nanoTime = Objects.requireNonNull(nanoTime, "nanoTime");
    }

    /** 创建并立即启动的秒表。 */
    public static Stopwatch createStarted() {
        return createUnstarted().start();
    }

    /** 创建未启动的秒表。 */
    public static Stopwatch createUnstarted() {
        return new Stopwatch(System::nanoTime);
    }

    /** 指定纳秒时钟创建未启动秒表（测试/自定义时间源）。 */
    static Stopwatch createUnstarted(LongSupplier nanoTime) {
        return new Stopwatch(nanoTime);
    }

    /** 启动（重复启动抛异常）。 */
    public Stopwatch start() {
        if (running) {
            throw new IllegalStateException("stopwatch already running");
        }
        running = true;
        startNanos = nanoTime.getAsLong();
        return this;
    }

    /** 停止并累计耗时（未运行抛异常）。 */
    public Stopwatch stop() {
        if (!running) {
            throw new IllegalStateException("stopwatch is not running");
        }
        elapsedNanos += nanoTime.getAsLong() - startNanos;
        running = false;
        return this;
    }

    /** 重置为零并停止。 */
    public Stopwatch reset() {
        elapsedNanos = 0;
        running = false;
        return this;
    }

    /** 当前累计耗时（纳秒；运行中实时增长，停止后冻结）。 */
    public long elapsedNanos() {
        return running ? elapsedNanos + (nanoTime.getAsLong() - startNanos) : elapsedNanos;
    }

    /** 当前累计耗时（毫秒）。 */
    public long elapsedMillis() {
        return elapsedNanos() / 1_000_000L;
    }

    /** 是否运行中。 */
    public boolean isRunning() {
        return running;
    }
}
