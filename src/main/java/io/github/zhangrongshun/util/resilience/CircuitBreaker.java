package io.github.zhangrongshun.util.resilience;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.function.LongSupplier;

/**
 * 简单熔断器：三态状态机 CLOSED → OPEN → HALF_OPEN，时钟可注入便于确定性测试。
 *
 * <p>语义：</p>
 * <ul>
 *   <li><b>CLOSED</b>：放行；连续失败达到阈值后进入 OPEN，并记录熔断时间戳。</li>
 *   <li><b>OPEN</b>：拒绝（{@link #allowRequest()} 返回 false）；熔断时长过后自动进入 HALF_OPEN，放行一次试探请求。</li>
 *   <li><b>HALF_OPEN</b>：放行试探；成功则复位为 CLOSED（清零连续失败），失败则重新进入 OPEN（重新计时）。</li>
 * </ul>
 *
 * <p>线程安全：状态与计数器在内部同步；{@link #execute} 对受检异常包装为
 * {@link CircuitBreakerException}，对运行时异常原样重抛。</p>
 */
public class CircuitBreaker {

    /** 熔断器状态。 */
    public enum State {
        /** 正常放行。 */
        CLOSED,
        /** 熔断拒绝。 */
        OPEN,
        /** 试探放行。 */
        HALF_OPEN
    }

    /** 熔断器处于 OPEN 状态时抛出。 */
    public static final class CircuitOpenException extends RuntimeException {
        public CircuitOpenException(String message) {
            super(message);
        }
    }

    /** 动作抛出受检异常时包装为运行时异常。 */
    public static final class CircuitBreakerException extends RuntimeException {
        public CircuitBreakerException(Throwable cause) {
            super(cause);
        }
    }

    private final int failureThreshold;
    private final long openDurationNanos;
    private final LongSupplier clock;

    private State state = State.CLOSED;
    private int consecutiveFailures;
    private long openedAtNanos;

    private CircuitBreaker(Builder builder) {
        this.failureThreshold = builder.failureThreshold;
        this.openDurationNanos = builder.openDuration.toNanos();
        this.clock = builder.clock;
    }

    /**
     * 创建构造器。
     *
     * @return 新 Builder 实例
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * 当前状态。
     *
     * @return 状态
     */
    public synchronized State getState() {
        return state;
    }

    /**
     * 是否放行当前请求；OPEN 且熔断时长已过时先转为 HALF_OPEN。
     *
     * @return true 表示放行
     */
    public boolean allowRequest() {
        synchronized (this) {
            if (state == State.OPEN
                    && clock.getAsLong() - openedAtNanos >= openDurationNanos) {
                state = State.HALF_OPEN;
                consecutiveFailures = 0;
            }
            return state != State.OPEN;
        }
    }

    /**
     * 记录一次成功：CLOSED/HALF_OPEN 下清零连续失败并复位为 CLOSED。
     */
    public synchronized void onSuccess() {
        if (state != State.OPEN) {
            consecutiveFailures = 0;
            state = State.CLOSED;
        }
    }

    /**
     * 记录一次失败：CLOSED 下累计，达到阈值进入 OPEN；HALF_OPEN 下直接回到 OPEN（重新计时）。
     *
     * @param cause 失败原因，非空
     */
    public synchronized void onFailure(Throwable cause) {
        Objects.requireNonNull(cause, "cause");
        if (state == State.HALF_OPEN) {
            state = State.OPEN;
            openedAtNanos = clock.getAsLong();
            consecutiveFailures = failureThreshold;
            return;
        }
        consecutiveFailures++;
        if (state == State.CLOSED && consecutiveFailures >= failureThreshold) {
            state = State.OPEN;
            openedAtNanos = clock.getAsLong();
        }
    }

    /**
     * 在熔断器保护下执行动作：放行时执行并记录结果，拒绝时抛 {@link CircuitOpenException}。
     *
     * @param action 待执行动作，非空
     * @param <T>    返回类型
     * @return 动作结果
     * @throws CircuitOpenException   熔断中
     * @throws CircuitBreakerException 动作抛受检异常（包装）
     */
    public <T> T execute(Callable<T> action) {
        Objects.requireNonNull(action, "action");
        if (!allowRequest()) {
            throw new CircuitOpenException("circuit is OPEN");
        }
        try {
            T result = action.call();
            onSuccess();
            return result;
        } catch (RuntimeException ex) {
            onFailure(ex);
            throw ex;
        } catch (Exception ex) {
            onFailure(ex);
            throw new CircuitBreakerException(ex);
        }
    }

    /**
     * 熔断器构造器。
     */
    public static class Builder {

        private int failureThreshold = 3;
        private Duration openDuration = Duration.ofSeconds(30);
        private LongSupplier clock = System::nanoTime;

        private Builder() {
        }

        /**
         * 连续失败阈值，达到后进入 OPEN。
         *
         * @param failureThreshold 阈值（≥1）
         * @return this
         */
        public Builder failureThreshold(int failureThreshold) {
            if (failureThreshold < 1) {
                throw new IllegalArgumentException("failureThreshold must be >= 1");
            }
            this.failureThreshold = failureThreshold;
            return this;
        }

        /**
         * 熔断保持时长，OPEN 持续该时长后自动试探。
         *
         * @param openDuration 熔断时长，非空
         * @return this
         */
        public Builder openDuration(Duration openDuration) {
            this.openDuration = Objects.requireNonNull(openDuration, "openDuration");
            return this;
        }

        /**
         * 纳秒时钟（默认 {@link System#nanoTime()}），用于熔断计时，便于测试注入。
         *
         * @param clock 时钟，非空
         * @return this
         */
        public Builder clock(LongSupplier clock) {
            this.clock = Objects.requireNonNull(clock, "clock");
            return this;
        }

        /**
         * 构造熔断器。
         *
         * @return 新 CircuitBreaker
         */
        public CircuitBreaker build() {
            return new CircuitBreaker(this);
        }
    }
}
