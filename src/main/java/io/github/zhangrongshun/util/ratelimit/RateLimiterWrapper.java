package io.github.zhangrongshun.util.ratelimit;

import com.google.common.util.concurrent.RateLimiter;

import java.time.Duration;

/**
 * Guava {@link RateLimiter} 的 Builder 包装，支持运行期动态调整速率。
 *
 * <p>注意：Guava 的 RateLimiter 为 @Beta API，升级 Guava 版本时需关注兼容性。</p>
 */
@SuppressWarnings("UnstableApiUsage")
public class RateLimiterWrapper {

    private final RateLimiter rateLimiter;
    private volatile double permitsPerSecond;

    private RateLimiterWrapper(Builder builder) {
        this.permitsPerSecond = builder.permitsPerSecond;
        if (builder.warmupPeriod != null) {
            this.rateLimiter = RateLimiter.create(builder.permitsPerSecond, builder.warmupPeriod);
        } else {
            this.rateLimiter = RateLimiter.create(builder.permitsPerSecond);
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    /**
     * 动态调整速率；速率未变化时不重复调用底层 setRate。
     * 多线程并发更新时串行执行，最终值为最后完成更新的线程所设置的速率。
     *
     * @throws IllegalArgumentException 速率非正数时抛出
     */
    public synchronized void updateRate(double permitsPerSecond) {
        if (permitsPerSecond <= 0) {
            throw new IllegalArgumentException("permitsPerSecond must be positive");
        }
        if (this.permitsPerSecond != permitsPerSecond) {
            this.permitsPerSecond = permitsPerSecond;
            rateLimiter.setRate(permitsPerSecond);
        }
    }

    /**
     * 当前速率（许可数/秒）。
     */
    public double getPermitsPerSecond() {
        return permitsPerSecond;
    }

    /**
     * 阻塞获取 1 个许可。
     */
    public void acquire() {
        rateLimiter.acquire();
    }

    /**
     * 阻塞获取指定数量许可。
     */
    public void acquire(int permits) {
        rateLimiter.acquire(permits);
    }

    /**
     * 立即尝试获取 1 个许可。
     */
    public boolean tryAcquire() {
        return rateLimiter.tryAcquire();
    }

    /**
     * 立即尝试获取指定数量许可。
     */
    public boolean tryAcquire(int permits) {
        return rateLimiter.tryAcquire(permits);
    }

    /**
     * 在超时时间内尝试获取 1 个许可。
     */
    public boolean tryAcquire(Duration timeout) {
        return rateLimiter.tryAcquire(timeout);
    }

    /**
     * 在超时时间内尝试获取指定数量许可。
     */
    public boolean tryAcquire(int permits, Duration timeout) {
        return rateLimiter.tryAcquire(permits, timeout);
    }

    /**
     * 状态描述。
     */
    public String getStatus() {
        return String.format("Rate: %.2f permits/second", getPermitsPerSecond());
    }

    /**
     * 构造器。
     */
    public static class Builder {

        private double permitsPerSecond;
        private Duration warmupPeriod;

        private Builder() {
        }

        /**
         * 目标速率（许可数/秒），必须为正。
         */
        public Builder permitsPerSecond(double permitsPerSecond) {
            if (permitsPerSecond <= 0) {
                throw new IllegalArgumentException("permitsPerSecond must be positive");
            }
            this.permitsPerSecond = permitsPerSecond;
            return this;
        }

        /**
         * 预热时长（预热模式下速率从 0 线性上升到目标值）。
         */
        public Builder warmupPeriod(Duration warmupPeriod) {
            this.warmupPeriod = warmupPeriod;
            return this;
        }

        public RateLimiterWrapper build() {
            if (permitsPerSecond <= 0) {
                throw new IllegalArgumentException("permitsPerSecond must be set and positive");
            }
            return new RateLimiterWrapper(this);
        }
    }

}
